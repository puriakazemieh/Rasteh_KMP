// Production Web optimization for Rasteh (Compose Multiplatform JS IR):
// 1. Strip source maps (removes ~12.8 MiB exposure and artifact bloat).
// 2. Split the monolithic composeApp.js into parallel-downloadable, long-term cached
//    initial chunks so vendor libraries (Compose / Kotlin / Ktor / Koin) remain cached
//    across app deploys, and feature-bazaar / feature-admin load independently over HTTP/2.
// 3. Emit webpack chunk manifest consumed by scripts/prune-web-dist.{ps1,sh} to inject
//    ordered <script> tags into dist/index.html before composeApp.js.
if (config.mode === 'production') {
    config.devtool = false;

    config.optimization = Object.assign({}, config.optimization, {
        splitChunks: {
            chunks: 'initial',
            minSize: 50000,
            maxInitialRequests: 10,
            cacheGroups: {
                vendorsKotlin: {
                    name: 'vendors-kotlin',
                    test: /[\\/](kotlin-|kotlinx-|ktor-|io-insert-koin|MultiplatformSettings|node_modules)/,
                    priority: 30,
                    enforce: true,
                    reuseExistingChunk: true,
                },
                vendorsCompose: {
                    name: 'vendors-compose',
                    test: /[\\/](compose-multiplatform|androidx-compose|androidx-lifecycle|androidx-navigation|skiko|coil|kamel|image-loader)/,
                    priority: 25,
                    enforce: true,
                    reuseExistingChunk: true,
                },
                featureBazaar: {
                    name: 'feature-bazaar',
                    test: /[\\/]rasteh-feature-bazaar\.js$/,
                    priority: 20,
                    enforce: true,
                    reuseExistingChunk: true,
                },
                featureAdmin: {
                    name: 'feature-admin',
                    test: /[\\/]rasteh-feature-admin-/,
                    priority: 18,
                    enforce: true,
                    reuseExistingChunk: true,
                },
                default: false,
                defaultVendors: false,
            },
        },
    });
}
