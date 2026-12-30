package main

import "embed"

// webAssets holds the local web panel and the bundled IBM Plex fonts.
//
//go:embed web
var webAssets embed.FS
