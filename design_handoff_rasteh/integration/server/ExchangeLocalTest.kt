package com.kazemieh.rasteh.shared.migration

import com.kazemieh.rasteh.exchange.*
import com.kazemieh.rasteh.identity.persistence.UserRepository
import com.kazemieh.rasteh.identity.persistence.entity.UserEntity
import com.kazemieh.rasteh.marketplace.domain.*
import com.kazemieh.rasteh.marketplace.order.MarketplaceOrderService
import com.kazemieh.rasteh.marketplace.persistence.*
import com.kazemieh.rasteh.marketplace.persistence.entity.*
import com.kazemieh.rasteh.wallet.application.*
import com.kazemieh.rasteh.wallet.persistence.entity.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.util.UUID
import com.kazemieh.rasteh.payment.application.ZarinPalService
import com.kazemieh.rasteh.payment.application.ZarinPalVerificationResponse
import io.mockk.every
import io.mockk.mockk
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary

@TestConfiguration
class LocalPaymentProvider {
    @Bean
    @Primary
    fun checkoutTestGateway(): ZarinPalService {
        val requests = java.util.concurrent.ConcurrentHashMap<String, Long>()
        val verified = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
        return mockk<ZarinPalService>().apply {
            every { createPaymentRequest(any(), any()) } answers {
                val id = UUID.randomUUID().toString()
                requests[id] = firstArg()
                "https://sandbox.example.invalid/pay/$id"
            }
            every { startPayUrlFor(any()) } answers { "https://sandbox.example.invalid/pay/${firstArg<String>()}" }
            every { verifyPayment(any(), any()) } answers {
                val authority = firstArg<String>()
                check(requests[authority] == secondArg<Long>())
                check(verified.add(authority))
                ZarinPalVerificationResponse(true, "sandbox-receipt")
            }
            every { getUnverifiedTransactions() } returns emptyList()
        }
    }
}

@TestConfiguration
class LocalSmsProvider {
    @Bean
    @Primary
    fun loginSms(): com.kazemieh.rasteh.shared.SmsService = mockk {
        every { sendSms(any(), any()) } returns true
        every { sendSms("09120000639", any()) } returns false
    }
}

@TestConfiguration
class LocalPayoutProvider {
    @Bean
    @Primary
    fun payoutTestGateway(): LocalPayoutGateway = LocalPayoutGateway()

    @Bean
    @Primary
    fun directTestGateway(mode: LocalPayoutGateway): ApiIrPayoutOwnership = mockk {
        every { enabled } answers { mode.directEnabled }
        every { verify("09120000678", "0010007700", "IR062960000000100324200001") } returns
            PayoutOwnershipResult(PayoutOwnershipStatus.VERIFIED, "apiir-local:probe")
    }
}

class LocalPayoutGateway : PayoutOwnershipGateway {
    @Volatile var next = PayoutOwnershipStatus.UNAVAILABLE
    @Volatile var directEnabled = false
    override fun verify(sellerId: Long, iban: String): PayoutOwnershipResult {
        check(sellerId > 0 && iban == "IR062960000000100324200001")
        return PayoutOwnershipResult(next, "probe-match", "ملت")
    }
}

@Import(LocalPaymentProvider::class, LocalSmsProvider::class, LocalPayoutProvider::class)
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = ["server.address=127.0.0.1", "spring.jpa.hibernate.ddl-auto=validate", "app.seed.enabled=false",
    "app.auth.login-otp-resend-seconds=97", "app.wallet.enabled=true", "app.payment.enabled=true", "app.checkout.courier-toman=6000",
    "logging.level.org.springframework.web.servlet.mvc.method.annotation.ExceptionHandlerExceptionResolver=DEBUG", "spring.flyway.baseline-on-migrate=false"])
class ExchangeLocalTest @Autowired constructor(
    @org.springframework.beans.factory.annotation.Value("\${local.server.port}") private val port: Int,
    private val jwt: com.kazemieh.rasteh.shared.security.jwt.JwtService,
    private val db: JdbcTemplate, private val users: UserRepository,
    private val sms: com.kazemieh.rasteh.shared.SmsService,
    private val shops: ShopRepository, private val products: ShopProductRepository,
    private val orders: MarketplaceOrderService, private val wallet: WalletService,
    private val adminWallet: AdminWalletService,
    private val settlement: Settlement,
    private val payoutGateway: LocalPayoutGateway,
    private val authService: com.kazemieh.rasteh.identity.application.AuthService,
) {
    companion object {
        @Container @JvmStatic val postgres = FlywayMigrationTest.LocalPostgresContainer()
        @DynamicPropertySource @JvmStatic
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
            registry.add("jwt.secret-key") { java.util.Base64.getEncoder().encodeToString(ByteArray(48).also(java.security.SecureRandom()::nextBytes)) }
        }
    }

    @Test
    @org.junit.jupiter.api.Timeout(value = 120, threadMode = org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD)
    fun kmpToSpring() {
        val city = db.queryForObject("insert into cities(name,is_active) values('Test',true) returning id", Long::class.java)!!
        val category = db.queryForObject("insert into rastehs(label,sort_order) values('Test',0) returning id", Long::class.java)!!
        fun fixture(role: String) = users.save(UserEntity(email = "${UUID.randomUUID()}@example.invalid",
            passwordHash = "fixture", firstName = "Fixture", role = com.kazemieh.rasteh.identity.domain.UserRole.valueOf(role)))
        val buyer = fixture("CUSTOMER")
        val seller = fixture("VENDOR")
        val manager = fixture("SUPERADMIN")
        // UserDetailsService resolves live platform grants, not the legacy role field.
        for (account in listOf(buyer, seller, manager)) {
            db.update("insert into platform_role_grants(id,user_id,role,active) values(?,?,?,true)",
                UUID.randomUUID(), account.id, if (account.id == manager.id) "SUPERADMIN" else "USER")
        }
        val shop = shops.save(ShopEntity(owner = seller, name = "shop", status = ShopStatus.APPROVED))
        val product = products.save(ShopProductEntity(shop = shop, name = "item", stock = 5, price = 100003.toBigDecimal()))
        db.update("insert into shop_memberships(id,shop_id,user_id,role,status) values(?,?,?,'OWNER','ACTIVE')",
            UUID.randomUUID(), shop.id, seller.id)
        for (account in listOf(seller, buyer)) {
            wallet.addTransaction(account.id, 150000.toBigDecimal(), TransactionType.DEPOSIT, "test", "fixture")
        }
        val catalog = db.queryForObject("""insert into products(is_active,created_at,updated_at,slug,title)
            values(true,now(),now(),?,'checkout') returning id""", Long::class.java, UUID.randomUUID().toString())!!
        fun catalogVariant() = db.queryForObject("""insert into product_variants
            (product_id,is_active,created_at,updated_at,sku,price)
            values(?,true,now(),now(),?,420000) returning id""", Long::class.java, catalog, UUID.randomUUID().toString())!!
        val variant = catalogVariant()
        val savedVariant = catalogVariant()
        db.update("insert into inventory(variant_id,on_hand,reserved,version,updated_at) values(?,3,0,0,now())", variant)
        val coupon = db.queryForObject("""insert into discounts
            (is_active,usage_count,usage_limit,value,created_at,updated_at,code,type)
            values(true,0,1,10000,now(),now(),'CHECKOUT-FIXTURE','FIXED_AMOUNT') returning id""", Long::class.java)!!
        val cart = db.queryForObject("""insert into carts (created_at,updated_at,discount_id,user_id)
            values(now(),now(),?,?) returning id""", Long::class.java, coupon, buyer.id)!!
        db.update("""insert into cart_items (created_at,updated_at,cart_id,variant_id,qty,saved_for_later)
            values(now(),now(),?,?,2,false),(now(),now(),?,?,1,true)""", cart, variant, cart, savedVariant)
        val address = db.queryForObject("""insert into addresses
            (user_id,receiver_name,receiver_phone,country,province,city,address_line1,is_default,created_at)
            values(?,'Fixture','000','IR','Test','Test','Test',true,now()) returning id""", Long::class.java, buyer.id)!!
        val (launcher, cp) = java.io.File(System.getenv("EXCHANGE_CLASSPATH")).readLines()
        val client = ProcessBuilder(launcher, "-cp", cp, "local.exchange.ExchangeProbeKt")
            .redirectError(ProcessBuilder.Redirect.INHERIT).start()
        try {
            val input = client.outputStream.bufferedWriter()
            val output = client.inputStream.bufferedReader()
            input.write("$port ${buyer.id} ${product.id} $category $city ${shop.id} ${seller.id} $variant $address ${manager.id}\n")
            for (account in listOf(buyer, seller, manager)) {
                input.write(jwt.generateAccessToken(account.id, account.email!!, account.role.name) + "\n")
            }
            input.flush()
            fun awaitClient(prefix: String): String {
                for (line in generateSequence { output.readLine() }) {
                    if (line.startsWith("PROBE_ERROR ")) error(line)
                    if (line.startsWith(prefix)) return line
                }
                error("Client exited before $prefix")
            }
            val order = awaitClient("ORDER ").substringAfter(" ").toLong()
            listOf("PREPARING", "READY", "COMPLETED").forEach { orders.updateStatus(seller.id, false, order, it) }
            check(db.update("update platform_role_grants set active=false where user_id=?", manager.id) == 1)
            input.write("COMPLETED\n")
            input.flush()
            val payoutId = awaitClient("PAYOUT ").substringAfter(" ").toLong()
            val review = adminWallet.listWithdrawalRequests(null).single { it.id == payoutId }
            check(review.settlementOrderIds == listOf(order))
            val phone = "09120000455"
            fun code() = db.queryForObject("select login_otp_code from users where phone=?", String::class.java, phone)!!
            check(awaitClient("EXPIRE_TEST_OTP") == "EXPIRE_TEST_OTP")
            input.write(code() + "\n")
            check(db.update("""update users set login_otp_expires_at=now()-interval '1 second',
                login_otp_resend_at=now()-interval '1 second' where phone=?""", phone) == 1)
            input.flush()
            check(awaitClient("READ_TEST_OTP") == "READ_TEST_OTP")
            input.write(code() + "\n")
            input.flush()
            check(awaitClient("REVIEW_VENDOR") == "REVIEW_VENDOR")
            check(db.update("update platform_role_grants set active=true where user_id=?", manager.id) == 1)
            input.write("REVIEW_READY\n")
            input.flush()
            check(awaitClient("PAYOUT_CHECKS") == "PAYOUT_CHECKS")
            fun copyForPayout(): Long {
                val copiedOrder = db.queryForObject("""insert into marketplace_orders(customer_user_id,shop_id,status,total_amount,created_at,completed_at)
                    select customer_user_id,shop_id,status,total_amount,now(),now() from marketplace_orders where id=? returning id""",
                    Long::class.java, order)!!
                db.update("""insert into financed_orders(order_id,buyer_id,seller_id,product_id,request_id,fee_bps)
                    select ?,buyer_id,seller_id,product_id,?,fee_bps from financed_orders where order_id=?""", copiedOrder, UUID.randomUUID(), order)
                db.update("""insert into credit_dues(order_id,sequence_no,amount,due_date,paid_at)
                    select ?,sequence_no,amount,due_date,paid_at from credit_dues where order_id=?""", copiedOrder, order)
                val balance = settlement.mine(seller.id).single { it.shopId == shop.id }
                return settlement.request(seller.id, shop.id, Payout("IR062960000000100324200001",
                    balance.net, balance.orders, 80000)).withdrawals.first().id
            }
            val secondPayout = copyForPayout()
            input.write("$secondPayout\n")
            input.flush()
            check(awaitClient("PAYOUT_MISMATCH") == "PAYOUT_MISMATCH")
            payoutGateway.next = PayoutOwnershipStatus.MISMATCH
            input.write("PAYOUT_READY\n")
            input.flush()
            check(awaitClient("PAYOUT_VERIFIED") == "PAYOUT_VERIFIED")
            payoutGateway.next = PayoutOwnershipStatus.VERIFIED
            db.update("update wallet_transactions set amount=amount+1 where type='WITHDRAWAL' and reference_id=?", payoutId.toString())
            input.write("PAYOUT_READY\n")
            input.flush()
            check(awaitClient("PAYOUT_RESTORE_HOLD") == "PAYOUT_RESTORE_HOLD")
            db.update("update wallet_transactions set amount=amount-1 where type='WITHDRAWAL' and reference_id=?", payoutId.toString())
            db.update("update seller_payout_ownership set checked_at=now()-interval '25 hours' where withdrawal_id=?", payoutId)
            input.write("PAYOUT_READY\n")
            input.flush()
            val pendingClaim = UUID.fromString(awaitClient("READ_VENDOR_CODE ").substringAfter(' '))
            val claimCode = db.queryForObject("""select h.code from shop_claim_challenges h join shop_claims c
                on c.id=h.claim_id where c.application_id=?""", String::class.java, pendingClaim)!!
            input.write(claimCode + "\n")
            input.flush()
            check(awaitClient("REVIEW_MANAGEMENT") == "REVIEW_MANAGEMENT")
            db.update("insert into platform_role_grants(id,user_id,role,active) values(?,?,'ADMIN',true)",
                UUID.randomUUID(), seller.id)
            val pendingShop = shops.save(ShopEntity(owner = seller, name = "pending review", status = ShopStatus.PENDING))
            db.update("""insert into personal_ads(id,owner_id,category_id,city_id,title,description,neighborhood,
                used,price,state,submitted_at)
                select gen_random_uuid(),?,?,?,concat('صف آزمایشی ', g), 'fixture', 'مرکز',
                    true,1000,'PENDING',now() - interval '1 day' from generate_series(1,210) g""",
                seller.id, category, city)
            input.write("${pendingShop.id}\n")
            input.flush()
            check(awaitClient("CUSTOMER_SERVICES") == "CUSTOMER_SERVICES")
            val publishedDiscount = db.queryForObject("""insert into discounts
                (code,type,value,max_discount_amount,min_order_amount,start_date,end_date,is_active,discoverable,
                    usage_count,usage_limit,created_at,updated_at)
                values('SERVICES15','PERCENTAGE',15,50000,400000,now()-interval '1 day',
                    now()+interval '1 day',true,true,0,10,now(),now()) returning id""", Long::class.java)!!
            val eligibleVariant = catalogVariant()
            db.update("insert into inventory(variant_id,on_hand,reserved,version,updated_at) values(?,3,0,0,now())",
                eligibleVariant)
            input.write("$eligibleVariant $publishedDiscount\n")
            input.flush()
            check(awaitClient("EXPIRE_DISCOUNT") == "EXPIRE_DISCOUNT")
            db.update("update discounts set end_date=now()-interval '1 second' where id=?", publishedDiscount)
            input.write("DISCOUNT_EXPIRED\n")
            input.flush()
            check(awaitClient("MARKET_DISCOVERY") == "MARKET_DISCOVERY")
            val marketLocation = db.queryForObject("""insert into locations(city_id,name,kind,floor_count,lat,lng)
                values(?,'بازار نمونه','PASSAGE',2,35.7,51.4) returning id""", Long::class.java, city)!!
            val marketShop = db.queryForObject("""insert into shops(owner_user_id, location_id, rasteh_id, name, type,
                status, verified, rating, reviews_count, sales_count, has_chat, accepts_offers, created_at)
                values(?,?,?,'فروشندهٔ نمونه','BUYABLE','APPROVED',true,4.5,5,0,true,false,now()) returning id""",
                Long::class.java, seller.id, marketLocation, category)!!
            val marketProduct = db.queryForObject("""insert into shop_products(shop_id,name,active,price,stock,condition,created_at)
                values(?,'کالای مسیر',true,4200,3,'NEW',now()) returning id""", Long::class.java, marketShop)!!
            val district = UUID.randomUUID()
            val cluster = UUID.randomUUID()
            val company = UUID.randomUUID()
            val canonicalShop = UUID.randomUUID()
            val canonicalProduct = UUID.randomUUID()
            db.update("insert into neighborhoods(id,city_id,name,normalized_name) values(?,?,'کیان','کیان')", district, city)
            db.update("""insert into geo_clusters(id,city_id,neighborhood_id,type,name,normalized_name,lat,lng)
                values(?,?,?,'MARKET','بازار نمونه','بازار نمونه',35.7,51.4)""", cluster, city, district)
            db.update("""insert into merchant_organizations(id,external_shop_id,owner_user_id,display_name)
                values(?,?,?,'فروشندهٔ نمونه')""", company, marketShop, seller.id)
            db.update("""insert into shop_locations_v1(id,merchant_organization_id,external_shop_id,external_location_id,
                city_id,cluster_id,name,lat,lng) values(?,?,?,?,?,?,'فروشندهٔ نمونه',35.7,51.4)""",
                canonicalShop, company, marketShop, marketLocation, city, cluster)
            db.update("insert into canonical_products(id,external_shop_product_id,title) values(?,?,'کالای مسیر')",
                canonicalProduct, marketProduct)
            db.update("""insert into shop_offers(id,shop_location_id,product_id,external_shop_product_id,price_minor_units,
                sale_mode,on_hand) values(?,?,?,?,42000,'BUYABLE',3)""", UUID.randomUUID(), canonicalShop, canonicalProduct, marketProduct)
            val specs = db.queryForObject("""insert into products(is_active,created_at,updated_at,slug,title,attributes)
                values(true,now(),now(),'market-spec-fixture','کالای مسیر',
                '[{"name":"ظرفیت","value":"۲۵۶ گیگابایت"}]'::jsonb) returning id""", Long::class.java)!!
            db.update("""insert into legacy_product_crosswalk(shop_product_id,catalog_product_id,status,approved_by_user_id,approved_at)
                values(?,?,'APPROVED',?,now())""", marketProduct, specs, manager.id)
            db.update("""insert into market_route_steps(shop_id,ordinal,title,instruction,distance_meters) values
                (?,1,'ورودی شرقی','از ورودی شرقی وارد شوید.',null),
                (?,2,'طبقهٔ اول','به طبقهٔ اول بروید.',40),
                (?,3,'واحد ۱۲','به واحد ۱۲ بروید.',null)""", marketShop, marketShop, marketShop)
            input.write("$marketLocation $marketShop $marketProduct $district\n")
            input.flush()
            check(awaitClient("DIRECT_PAYOUT") == "DIRECT_PAYOUT")
            val directPayout = copyForPayout()
            payoutGateway.directEnabled = true
            db.update("update users set phone='09120000678' where id=?", seller.id)
            input.write("$directPayout\n")
            input.flush()
            check(awaitClient("DIRECT_PAYOUT_CODE") == "DIRECT_PAYOUT_CODE")
            val directOtp = db.queryForObject("select login_otp_code from users where id=?", String::class.java, seller.id)!!
            input.write(directOtp + "\n")
            input.flush()
            check(awaitClient("DIRECT_PAYOUT_PHONE_CHANGE") == "DIRECT_PAYOUT_PHONE_CHANGE")
            db.update("update users set phone='09120000679' where id=?", seller.id)
            input.write("PHONE_CHANGED\n")
            input.flush()
            check(awaitClient("EXCHANGE_OK") == "EXCHANGE_OK")
            check(db.queryForObject("select count(*) from seller_payout_ownership where withdrawal_id=? and status='VERIFIED'",
                Long::class.java, directPayout) == 1L)
            check(db.queryForObject("select count(*) from discount_claims where discount_id=?", Long::class.java, publishedDiscount) == 1L)
            check(db.queryForObject("select count(*) from support_ticket_messages", Long::class.java) == 3L)
            check(db.queryForObject("select count(*) from wallet_transactions where reference_id like 'gift-purchase:%'",
                Long::class.java) == 3L)
            check(db.queryForObject("select count(*) from wallet_transactions where reference_id like 'gift-redeem:%'",
                Long::class.java) == 1L)
            io.mockk.verify(exactly = 1) { sms.sendSms("09120000638", match { it.contains("تولدت مبارک") }) }
            io.mockk.verify(exactly = 1) { sms.sendSms("09120000639", any()) }
            check(db.queryForObject("select count(*) from marketplace_report_decisions", Long::class.java) == 2L)
            check(db.queryForObject("select rejection_reason from shops where id=?", String::class.java, pendingShop.id) ==
                "سند محل فعالیت ناخواناست")
            io.mockk.verify(exactly = 1) { sms.sendSms("09120000622", any()) }
            io.mockk.verify(exactly = 2) { sms.sendSms(phone, any()) }
            val spent = db.queryForObject("""select t.amount from wallet_transactions t join wallets w on w.id=t.wallet_id
                where w.user_id=? and t.type='PURCHASE' and t.description='خرید محصول - کسر از کیف پول'""",
                java.math.BigDecimal::class.java, buyer.id)!!
            val quotedWallet = db.queryForObject("select wallet_paid_amount from orders where user_id=? and payment_mode='GATEWAY'",
                java.math.BigDecimal::class.java, buyer.id)!!
            check(spent.negate().movePointRight(1).compareTo(quotedWallet) == 0)
            val topUp = db.queryForObject("""select p.amount from payments p join wallet_transactions t on t.id=p.wallet_transaction_id
                where p.user_id=? and p.status='SUCCESS' and t.amount=1234 and t.type='DEPOSIT'""",
                java.math.BigDecimal::class.java, buyer.id)!!
            check(topUp.compareTo(12340.toBigDecimal()) == 0)
            check(db.queryForObject("select usage_count from discounts where id=?", Int::class.java, coupon) == 1)
            check(db.queryForList("select variant_id from cart_items where cart_id=? order by id",
                Long::class.java, cart) == listOf(savedVariant))
            val reject = com.kazemieh.rasteh.wallet.api.dto.AdminProcessWithdrawalRequest(
                com.kazemieh.rasteh.wallet.persistence.entity.WithdrawalStatus.REJECTED, "test refund",
            )
            adminWallet.processWithdrawal(secondPayout, reject)
            adminWallet.processWithdrawal(secondPayout, reject)
            val refunds = db.queryForObject(
                "select count(*) from wallet_transactions where reference_id=? and type='REFUND'",
                Long::class.java, secondPayout.toString(),
            )
            check(refunds == 1L)
            check(db.queryForObject("select count(*) from seller_payout_receipts where reference='PROBE-RECEIPT-01'",
                Long::class.java) == 1L)
            check(db.queryForObject("select count(*) from seller_payout_cases where closed_by=? and resolution is not null",
                Long::class.java, manager.id) == 2L)
            check(client.waitFor(15, java.util.concurrent.TimeUnit.SECONDS) && client.exitValue() == 0)
            db.update("update users set login_otp_resend_at=null where id=?", seller.id)
            authService.sendLoginOtp(com.kazemieh.rasteh.identity.api.dto.SendLoginOtpRequest("09120000679"))
            val issuedForOtherPhone = db.queryForObject("select login_otp_code from users where id=?", String::class.java, seller.id)!!
            db.update("update users set phone='09120000678' where id=?", seller.id)
            org.junit.jupiter.api.assertThrows<com.kazemieh.rasteh.identity.application.exception.InvalidOtpException> {
                authService.loginWithOtp(com.kazemieh.rasteh.identity.api.dto.LoginWithOtpRequest("09120000678", issuedForOtherPhone))
            }
        } finally {
            client.destroyForcibly()
        }
    }
}
