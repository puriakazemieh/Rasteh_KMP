// Silence Webpack 5 browser warnings for Node core modules referenced optionally by dependencies.
config.resolve = config.resolve || {};
config.resolve.fallback = Object.assign({}, config.resolve.fallback, {
    os: false,
    path: false,
});
