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

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = ["server.address=127.0.0.1", "spring.jpa.hibernate.ddl-auto=validate", "app.seed.enabled=false",
    "app.wallet.enabled=true", "spring.flyway.baseline-on-migrate=false"])
class ExchangeLocalTest @Autowired constructor(
    @org.springframework.beans.factory.annotation.Value("\${local.server.port}") private val port: Int,
    private val jwt: com.kazemieh.rasteh.shared.security.jwt.JwtService,
    private val db: JdbcTemplate, private val users: UserRepository,
    private val shops: ShopRepository, private val products: ShopProductRepository,
    private val orders: MarketplaceOrderService, private val wallet: WalletService,
    private val adminWallet: com.kazemieh.rasteh.wallet.application.AdminWalletService,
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
            passwordHash = "fixture", role = com.kazemieh.rasteh.identity.domain.UserRole.valueOf(role)))
        val buyer = fixture("CUSTOMER")
        val seller = fixture("VENDOR")
        val manager = fixture("SUPERADMIN")
        // UserDetailsService resolves live platform grants, not the legacy role field.
        for (account in listOf(buyer, seller, manager)) {
            db.update("insert into platform_role_grants(id,user_id,role,active) values(?,?,?,true)",
                UUID.randomUUID(), account.id, if (account.id == manager.id) "SUPERADMIN" else "USER")
        }
        val shop = shops.save(ShopEntity(owner = seller, name = "shop", status = ShopStatus.APPROVED))
        val product = products.save(ShopProductEntity(shop = shop, name = "item", stock = 2, price = 100003.toBigDecimal()))
        db.update("insert into shop_memberships(id,shop_id,user_id,role,status) values(?,?,?,'OWNER','ACTIVE')",
            UUID.randomUUID(), shop.id, seller.id)
        for (account in listOf(seller, buyer)) {
            wallet.addTransaction(account.id, 150000.toBigDecimal(), TransactionType.DEPOSIT, "test", "fixture")
        }
        val (launcher, cp) = java.io.File(System.getenv("EXCHANGE_CLASSPATH")).readLines()
        val client = ProcessBuilder(launcher, "-cp", cp, "local.exchange.ExchangeProbeKt")
            .redirectError(ProcessBuilder.Redirect.INHERIT).start()
        try {
            val input = client.outputStream.bufferedWriter()
            val output = client.inputStream.bufferedReader()
            input.write("$port ${buyer.id} ${product.id} $category $city ${shop.id} ${seller.id}\n")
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
            check(awaitClient("EXCHANGE_OK") == "EXCHANGE_OK")
            val reject = com.kazemieh.rasteh.wallet.api.dto.AdminProcessWithdrawalRequest(
                com.kazemieh.rasteh.wallet.persistence.entity.WithdrawalStatus.REJECTED, "test refund",
            )
            adminWallet.processWithdrawal(payoutId, reject)
            adminWallet.processWithdrawal(payoutId, reject)
            val refunds = db.queryForObject(
                "select count(*) from wallet_transactions where reference_id=? and type='REFUND'",
                Long::class.java, payoutId.toString(),
            )
            check(refunds == 1L)
            check(client.waitFor(15, java.util.concurrent.TimeUnit.SECONDS) && client.exitValue() == 0)
        } finally {
            client.destroyForcibly()
        }
    }
}
