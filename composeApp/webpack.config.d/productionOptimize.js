// Strip production source maps from the public Web bundle to eliminate 12.7+ MiB of
// unminified map exposure and shrink deployed artifact size.
if (config.mode === 'production') {
    config.devtool = false;
}
