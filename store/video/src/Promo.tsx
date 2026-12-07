import { loadFont } from "@remotion/fonts";
import { Audio } from "@remotion/media";
import {
  AbsoluteFill,
  Sequence,
  Easing,
  Img,
  interpolate,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from "remotion";

// SellSnap light theme tokens (designsystem/utils/ThemesFactory.kt)
const TEAL = "#0F766E";
const TEAL_DEEP = "#0B4F4A";
const BG = "#F5FBFA";
const INK = "#10201E";
const MUTED = "#4E635F";

loadFont({ family: "Manrope", url: staticFile("manrope.ttf"), weight: "200 800" });

const OUT = Easing.bezier(0.16, 1, 0.3, 1); // fast start, long soft landing
const IN = Easing.bezier(0.7, 0, 0.84, 0);
const SPRING = Easing.spring({ damping: 16, mass: 0.9, stiffness: 120 });

const clamp = { extrapolateLeft: "clamp", extrapolateRight: "clamp" } as const;
const tween = (f: number, from: [number, number], to: [number, number], easing = OUT) =>
  interpolate(f, from, to, { ...clamp, easing });

// ---------- timing (frames @30fps) ----------
// Music: "House Vibez" (Mixkit) from 61.043 s. Bars are 59 frames (~122 BPM),
// the drop lands on frame 59, so cuts sit on frames 59, 118, 177, 236 and beats between.
const MUSIC_FROM_SEC = 61.043;
const BAR = 59;
const BEAT = BAR / 4;
const HERO_OUT = 44;
const PHONE_IN = 47;
const SLIDES = [
  { src: "new_listing_light.png", at: 0 },
  { src: "ai_writing_light.png", at: 2 * BAR },
  { src: "listing_ready_light.png", at: 3 * BAR },
  { src: "published_light.png", at: Math.round(3 * BAR + 3 * BEAT) },
];
const CAPTIONS = [
  { text: ["Нове оголошення", "за хвилину"], from: BAR, to: 2 * BAR - 4 },
  { text: ["Оголошення", "пишеться саме"], from: 2 * BAR + 2, to: 3 * BAR - 5 },
  { text: ["Опублікуйте", "в один тап"], from: 3 * BAR + 2, to: 4 * BAR - 4 },
];
const TAP_AT = Math.round(3 * BAR + 2 * BEAT);
const END_AT = 4 * BAR;

// ---------- background ----------
const Backdrop = () => {
  const f = useCurrentFrame();
  return (
    <AbsoluteFill style={{ background: BG, overflow: "hidden" }}>
      <div
        style={{
          position: "absolute",
          width: 1400,
          height: 1400,
          borderRadius: "50%",
          left: -300,
          top: 900,
          background: "radial-gradient(circle, rgba(15,118,110,0.16) 0%, rgba(15,118,110,0) 65%)",
          translate: `${interpolate(f, [0, 300], [0, 180])}px ${interpolate(f, [0, 300], [0, -260])}px`,
        }}
      />
      <div
        style={{
          position: "absolute",
          width: 1000,
          height: 1000,
          borderRadius: "50%",
          right: -420,
          top: -260,
          background: "radial-gradient(circle, rgba(94,211,196,0.22) 0%, rgba(94,211,196,0) 65%)",
          translate: `${interpolate(f, [0, 300], [0, -120])}px 0px`,
        }}
      />
    </AbsoluteFill>
  );
};

// ---------- hero headline: words rise one after another ----------
const Hero = () => {
  const f = useCurrentFrame();
  const lines = [["Продавайте"], ["швидше", "з", "ШІ"]];
  let i = 0;
  return (
    <AbsoluteFill
      style={{
        justifyContent: "center",
        alignItems: "center",
        opacity: tween(f, [HERO_OUT, HERO_OUT + 10], [1, 0], IN),
        translate: `0px ${tween(f, [HERO_OUT, HERO_OUT + 12], [0, -160], IN)}px`,
      }}
    >
      <div style={{ fontFamily: "Manrope", fontWeight: 800, fontSize: 132, lineHeight: 1.05, color: INK, textAlign: "center", letterSpacing: -3 }}>
        {lines.map((words, li) => (
          <div key={li} style={{ display: "flex", gap: 30, justifyContent: "center", overflow: "hidden", paddingBottom: 12 }}>
            {words.map((w) => {
              const start = 4 + i++ * 5;
              return (
                <span
                  key={w}
                  style={{
                    display: "inline-block",
                    color: li === 1 && w !== "швидше" ? TEAL : INK,
                    translate: `0px ${tween(f, [start, start + 16], [150, 0])}px`,
                    opacity: tween(f, [start, start + 8], [0, 1]),
                  }}
                >
                  {w}
                </span>
              );
            })}
          </div>
        ))}
        <div
          style={{
            marginTop: 40,
            fontWeight: 600,
            fontSize: 46,
            letterSpacing: 0,
            color: MUTED,
            opacity: tween(f, [24, 36], [0, 1]),
            translate: `0px ${tween(f, [24, 38], [30, 0])}px`,
          }}
        >
          Сфотографуйте — решту зробимо ми
        </div>
      </div>
    </AbsoluteFill>
  );
};

// ---------- caption above the phone ----------
const Caption = ({ text, from, to }: { text: string[]; from: number; to: number }) => {
  const f = useCurrentFrame();
  if (f < from - 1 || f > to + 10) return null;
  return (
    <div
      style={{
        position: "absolute",
        top: 150,
        width: "100%",
        textAlign: "center",
        fontFamily: "Manrope",
        fontWeight: 800,
        fontSize: 92,
        lineHeight: 1.06,
        letterSpacing: -2,
        color: INK,
        opacity: tween(f, [from, from + 10], [0, 1]) * tween(f, [to, to + 8], [1, 0], IN),
        translate: `0px ${tween(f, [from, from + 16], [60, 0]) + tween(f, [to, to + 8], [0, -50], IN)}px`,
      }}
    >
      {text.map((t, i) => (
        <div key={i} style={{ color: i === 1 ? TEAL : INK }}>
          {t}
        </div>
      ))}
    </div>
  );
};

// ---------- phone with sliding app screens ----------
const SCREEN_W = 660;
const SCREEN_H = Math.round(SCREEN_W * (2868 / 1320));
const BEZEL = 16;

const Phone = () => {
  const f = useCurrentFrame();
  // How many screens have slid past: fractional while a slide is in motion.
  const progress = SLIDES.slice(1).reduce(
    (acc, s) => acc + tween(f, [s.at, s.at + 16], [0, 1], Easing.bezier(0.65, 0, 0.35, 1)),
    0,
  );
  const tap = tween(f, [TAP_AT, TAP_AT + 14], [0, 1]);
  return (
    <div
      style={{
        position: "absolute",
        left: (1080 - SCREEN_W - BEZEL * 2) / 2,
        top: 430,
        width: SCREEN_W + BEZEL * 2,
        height: SCREEN_H + BEZEL * 2,
        borderRadius: 104,
        background: INK,
        padding: BEZEL,
        boxShadow: "0 60px 120px rgba(11,79,74,0.28), 0 18px 40px rgba(16,32,30,0.18)",
        translate: `0px ${interpolate(f, [PHONE_IN, PHONE_IN + 34], [1500, 0], { ...clamp, easing: SPRING }) + tween(f, [END_AT, END_AT + 14], [0, 260], IN)}px`,
        rotate: `${interpolate(f, [PHONE_IN, PHONE_IN + 34], [8, 0], { ...clamp, easing: SPRING })}deg`,
        scale: tween(f, [END_AT, END_AT + 14], [1, 0.9], IN),
        opacity: (f < PHONE_IN ? 0 : 1) * tween(f, [END_AT + 4, END_AT + 14], [1, 0], IN),
      }}
    >
      <div style={{ position: "relative", width: SCREEN_W, height: SCREEN_H, borderRadius: 88, overflow: "hidden", background: BG }}>
        {SLIDES.map((s, i) => (
          <Img
            key={s.src}
            src={staticFile(s.src)}
            style={{
              position: "absolute",
              inset: 0,
              width: "100%",
              height: "100%",
              objectFit: "cover",
              translate: `${(i - progress) * SCREEN_W}px 0px`,
            }}
          />
        ))}
        {/* tap on "Опублікувати на OLX" */}
        {f >= TAP_AT - 10 && f < TAP_AT + 16 && (
          <>
            {/* expanding ring after the press */}
            <div
              style={{
                position: "absolute",
                left: SCREEN_W / 2 + 175 - 90,
                top: SCREEN_H * 0.921 - 90,
                width: 180,
                height: 180,
                borderRadius: "50%",
                border: "6px solid rgba(255,255,255,0.95)",
                scale: interpolate(tap, [0, 1], [0.4, 1.9]),
                opacity: interpolate(tap, [0, 0.15, 1], [0, 1, 0]),
              }}
            />
            {/* fingertip: lands, presses, lifts */}
            <div
              style={{
                position: "absolute",
                left: SCREEN_W / 2 + 175 - 52,
                top: SCREEN_H * 0.921 - 52,
                width: 104,
                height: 104,
                borderRadius: "50%",
                background: "rgba(255,255,255,0.92)",
                boxShadow: "0 10px 30px rgba(11,79,74,0.45)",
                opacity: tween(f, [TAP_AT - 10, TAP_AT - 4], [0, 1]) * tween(f, [TAP_AT + 6, TAP_AT + 12], [1, 0], IN),
                scale: interpolate(f, [TAP_AT - 10, TAP_AT - 2, TAP_AT, TAP_AT + 4], [1.4, 1, 0.82, 1], clamp),
              }}
            />
          </>
        )}
      </div>
    </div>
  );
};

// ---------- sound ----------
const Sfx = ({ at, file, volume }: { at: number; file: string; volume: number }) => (
  <Sequence from={at} durationInFrames={30} layout="none">
    <Audio src={staticFile(`audio/sfx/${file}`)} volume={volume} />
  </Sequence>
);

const Soundtrack = () => {
  const { fps } = useVideoConfig();
  return (
    <>
      <Audio
        src={staticFile("audio/music.mp3")}
        trimBefore={Math.round(MUSIC_FROM_SEC * fps)}
        volume={(f) => 0.72 * interpolate(f, [0, 6, 282, 300], [0, 1, 1, 0], clamp)}
      />
      <Sfx at={PHONE_IN} file="fs-789840.mp3" volume={0.55} />
      <Sfx at={SLIDES[1].at} file="fs-877976.mp3" volume={0.45} />
      <Sfx at={SLIDES[2].at} file="fs-877976.mp3" volume={0.45} />
      <Sfx at={TAP_AT - 6} file="fs-488534.mp3" volume={0.9} />
      <Sfx at={SLIDES[3].at + 4} file="fs-878254.mp3" volume={0.6} />
      <Sfx at={END_AT} file="fs-789840.mp3" volume={0.55} />
    </>
  );
};

// ---------- end card ----------
const EndCard = () => {
  const f = useCurrentFrame();
  if (f < END_AT) return null;
  return (
    <AbsoluteFill style={{ justifyContent: "center", alignItems: "center" }}>
      <div
        style={{
          position: "absolute",
          width: 2600,
          height: 2600,
          borderRadius: "50%",
          background: `radial-gradient(circle at 50% 50%, ${TEAL} 0%, ${TEAL_DEEP} 100%)`,
          scale: tween(f, [END_AT, END_AT + 22], [0, 1], Easing.bezier(0.65, 0, 0.35, 1)),
        }}
      />
      <div style={{ display: "flex", flexDirection: "column", alignItems: "center", fontFamily: "Manrope" }}>
        <Img
          src={staticFile("icon.png")}
          style={{
            width: 300,
            height: 300,
            borderRadius: 72,
            boxShadow: "0 40px 90px rgba(0,0,0,0.35)",
            scale: interpolate(f, [END_AT + 10, END_AT + 36], [0, 1], { ...clamp, easing: SPRING, output: "perceptual-scale" }),
            rotate: `${interpolate(f, [END_AT + 10, END_AT + 36], [-14, 0], { ...clamp, easing: SPRING })}deg`,
          }}
        />
        <div
          style={{
            marginTop: 56,
            fontWeight: 800,
            fontSize: 124,
            letterSpacing: -3,
            color: "#FFFFFF",
            opacity: tween(f, [END_AT + 20, END_AT + 30], [0, 1]),
            translate: `0px ${tween(f, [END_AT + 20, END_AT + 36], [40, 0])}px`,
          }}
        >
          SellSnap
        </div>
        <div
          style={{
            marginTop: 18,
            fontWeight: 600,
            fontSize: 48,
            color: "rgba(255,255,255,0.82)",
            opacity: tween(f, [END_AT + 28, END_AT + 38], [0, 1]),
            translate: `0px ${tween(f, [END_AT + 28, END_AT + 42], [30, 0])}px`,
          }}
        >
          Продавайте швидше з ШІ
        </div>
      </div>
    </AbsoluteFill>
  );
};

export const Promo = () => (
  <AbsoluteFill>
    <Backdrop />
    <Hero />
    {CAPTIONS.map((c) => (
      <Caption key={c.from} {...c} />
    ))}
    <Phone />
    <EndCard />
    <Soundtrack />
  </AbsoluteFill>
);
