import { createTikTokStyleCaptions } from "@remotion/captions";
import type { Caption, TikTokPage } from "@remotion/captions";
import { useCallback, useEffect, useMemo, useState } from "react";
import { AbsoluteFill, Sequence, staticFile, useCurrentFrame, useDelayRender, useVideoConfig } from "remotion";
import { SANS } from "../theme";

// Switch pages often: 2–4 words at a time reads well on a phone.
const SWITCH_CAPTIONS_EVERY_MS = 950;
const HIGHLIGHT = "#FFD23F";

const CaptionPage: React.FC<{ page: TikTokPage }> = ({ page }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const absoluteTimeMs = page.startMs + (frame / fps) * 1000;
  return (
    // Middle-lower safe zone: clear of the TikTok/Shorts UI at the top ~20% and bottom ~25%.
    <AbsoluteFill style={{ justifyContent: "flex-start", alignItems: "center", top: 1215 }}>
      <div style={{ maxWidth: 920, textAlign: "center", fontFamily: SANS, fontWeight: 700, fontSize: 70, lineHeight: 1.1, whiteSpace: "pre", color: "white", WebkitTextStroke: "14px #000", paintOrder: "stroke fill" }}>
        {page.tokens.map((token, i) => {
          const active = token.fromMs <= absoluteTimeMs && token.toMs > absoluteTimeMs;
          return (
            <span key={`${token.fromMs}-${i}`} style={{ color: active ? HIGHLIGHT : "white" }}>
              {token.text}
            </span>
          );
        })}
      </div>
    </AbsoluteFill>
  );
};

export const Captions: React.FC = () => {
  const [captions, setCaptions] = useState<Caption[] | null>(null);
  const { delayRender, continueRender, cancelRender } = useDelayRender();
  const [handle] = useState(() => delayRender());
  const { fps } = useVideoConfig();

  const fetchCaptions = useCallback(async () => {
    try {
      const response = await fetch(staticFile("captions.json"));
      setCaptions(await response.json());
      continueRender(handle);
    } catch (e) {
      cancelRender(e);
    }
  }, [continueRender, cancelRender, handle]);

  useEffect(() => { fetchCaptions(); }, [fetchCaptions]);

  const pages = useMemo(() => (captions ? createTikTokStyleCaptions({ captions, combineTokensWithinMilliseconds: SWITCH_CAPTIONS_EVERY_MS }).pages : []), [captions]);
  if (!captions) return null;
  return (
    <AbsoluteFill>
      {pages.map((page, index) => {
        const next = pages[index + 1] ?? null;
        const startFrame = Math.round((page.startMs / 1000) * fps);
        const endFrame = Math.round(Math.min(next ? (next.startMs / 1000) * fps : Infinity, startFrame + ((SWITCH_CAPTIONS_EVERY_MS + 600) / 1000) * fps));
        const durationInFrames = endFrame - startFrame;
        if (durationInFrames <= 0) return null;
        return (
          <Sequence key={index} from={startFrame} durationInFrames={durationInFrames} name={`Caption ${index}`}>
            <CaptionPage page={page} />
          </Sequence>
        );
      })}
    </AbsoluteFill>
  );
};
