// Strip production source maps from the public Web bundle to eliminate 12.7+ MiB of
// unminified map exposure and shrink deployed artifact size.
// Note on code splitting: Kotlin/JS IR currently emits a single static ES module graph
// rooted at composeApp.js referenced directly by index.html. Enabling webpack
// splitChunks/runtimeChunk without html-webpack-plugin rewriting index.html would break
// startup while not reducing first-paint bytes; true route-level splitting requires
// dynamic ES imports in a dedicated Phase 14 follow-up.
if (config.mode === 'production') {
    config.devtool = false;
}
