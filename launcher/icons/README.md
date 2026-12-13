# Icons

Place your icon files here:

## Required files:
- `icon.ico` - Windows (256x256, 128x128, 64x64, 48x48, 32x32, 16x16)
- `icon.icns` - macOS
- `32x32.png` - Linux/Generic
- `128x128.png` - Linux/Generic
- `128x128@2x.png` - HiDPI (256x256)

## Generate from SVG:

```bash
# Install ImageMagick
# Windows: choco install imagemagick
# Mac: brew install imagemagick
# Linux: sudo apt install imagemagick

# Generate all sizes
magick ../public/favicon.svg -define icon:auto-resize=256,128,64,48,32,16 icon.ico
magick ../public/favicon.svg -resize 128x128 128x128.png
magick ../public/favicon.svg -resize 32x32 32x32.png
magick ../public/favicon.svg -resize 256x256 128x128@2x.png

# For macOS .icns (need iconutil on macOS)
mkdir -p icon.iconset
magick ../public/favicon.svg -resize 16x16 icon.iconset/icon_16x16.png
magick ../public/favicon.svg -resize 32x32 icon.iconset/icon_16x16@2x.png
magick ../public/favicon.svg -resize 32x32 icon.iconset/icon_32x32.png
magick ../public/favicon.svg -resize 64x64 icon.iconset/icon_32x32@2x.png
magick ../public/favicon.svg -resize 128x128 icon.iconset/icon_128x128.png
magick ../public/favicon.svg -resize 256x256 icon.iconset/icon_128x128@2x.png
magick ../public/favicon.svg -resize 512x512 icon.iconset/icon_256x256.png
magick ../public/favicon.svg -resize 1024x1024 icon.iconset/icon_256x256@2x.png
iconutil -c icns icon.iconset -o icon.icns
```

## Quick online alternative:
1. Open https://realfavicongenerator.net/
2. Upload `../public/favicon.svg`
3. Generate all formats
4. Download and place here