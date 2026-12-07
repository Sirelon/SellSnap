# Promo video

A Remotion project that renders SellSnap promo videos from real app screens. The current
composition `Promo` is a 10-second vertical video (1080×1920, 30 fps) in Ukrainian: headline,
a phone that walks through four app screens with a tap on "Опублікувати на OLX", and an end
card. Music and sound effects are cut to the beat.

## Run

```sh
cd store/video
npm install
npm run assets        # copies screens, icon, font and music into public/ (arg: language, default uk)
npm run studio        # live preview in the browser
npm run render        # writes out/promo.mp4
```

`npm run assets` needs `store/captures/iphone/<lang>/` (made by the `sellsnap-screenshots`
skill, not in git) and the `video-shotcraft` skill installed globally (it holds the music file).

## Skills

Installed globally on the owner's Mac with `npx skills add <repo> -g -a claude-code`:

| Skill | Use |
| --- | --- |
| `remotion-markup` and the other `remotion-*` skills ([remotion-dev/skills](https://github.com/remotion-dev/skills)) | Animation rules: `interpolate()` with `Easing.bezier`/`Easing.spring`, the `scale`/`translate`/`rotate` style props, `<Audio>` from `@remotion/media` |
| `video-shotcraft` ([Vincentwei1021/video-shotcraft](https://github.com/Vincentwei1021/video-shotcraft)) | 124 shot recipe cards with demo code, bundled Mixkit music, the Freesound search script |

The local copy of `video-shotcraft` has its author-promotion and social-publishing parts removed
(the delivery checklist, `publish/`, `references/publish-upload-post.md`). `npx skills update`
restores them; remove them again after an update.

## Timing to the music

The music starts at 61.043 s of "House Vibez", so the drop lands on frame 59 as the phone
lands. A bar is 59 frames (about 122 BPM), and every cut sits on a bar or a beat; the
constants at the top of `src/Promo.tsx` hold the grid. To find the grid of another track,
`python3 scripts/onsets.py <file.mp3> <from-sec> <to-sec>` prints the kick onsets (no numpy:
standard library plus ffmpeg).

## Music and sound licences

- Music: Mixkit Stock Music Free License, read on https://mixkit.co/license/#musicFree on
  2026-12-07. Free for commercial use, social media posts and online ads; no TV, radio, games or
  CDs; no remixing into a music-only track, no Content ID registration. No attribution required.
  The track file is not committed.
- Sound effects: Freesound, all CC0. Sources, hashes and measurements are in
  `public/audio/sfx/audio-manifest.json` and `FREESOUND-CREDITS.md`. Find more with
  `python3 ~/.claude/skills/video-shotcraft/assets/scripts/sfx-source.py search "<sound>"`, then
  `get fs:<id> --out-dir public/audio/sfx` (CC0 only by default, no API key).

## Gotchas

- CSS `transition` and `animation` do not render in Remotion; every motion comes from
  `useCurrentFrame()`.
- The phone sits 1500 px below the frame before it enters, and its rotated corner still showed
  on the first frames; it is hidden until `PHONE_IN`.
- Mix target used: about −13 LUFS integrated, true peak −2 dBFS
  (`ffmpeg -i out/promo.mp4 -af ebur128=peak=true -f null -`).
