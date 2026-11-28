# Store screenshots

Finished App Store and Google Play screenshots, one folder per target and language. They are
generated on demand and not tracked in git (only the feature graphics are). How to make, check and
upload them, with every size, console slot and source file: the `sellsnap-screenshots` skill
(`.claude/skills/sellsnap-screenshots/`).

## Layout

Paths relative to `store/assets/`:

```
app-store/iphone-6.9/<lang>/NN-<id>.jpg
app-store/ipad-13/<lang>/NN-<id>.jpg
app-store/iphone-duo-inner/<lang>/NN-<id>.jpg
app-store/iphone-duo-outer/<lang>/NN-<id>.jpg
play-store/phone/<lang>/NN-<id>.jpg
play-store/tablet/<lang>/NN-<id>.jpg
play-store/feature-graphic/
```

`NN` is the upload order and `<lang>` a language code.
