"use client";

import { useState, useEffect, useCallback, useRef } from "react";
import Image from "next/image";
import { motion, useAnimationFrame } from "framer-motion";

// Nihilist thoughts that appear randomly
const EXISTENTIAL_THOUGHTS = [
  "...why am I walking?",
  "...does it matter?",
  "...the ice melts anyway",
  "...sigh",
  "...where even is 'forward'?",
  "...another step. great.",
  "...the void is cold",
  "...fish won't fix this",
  "...I forgot why I started",
  "...existence is exhausting",
  "...what's the point?",
  "...",
  "...maybe I'll just stop",
  "...or not. whatever.",
  "...the horizon never gets closer",
  "...feet hurt. soul hurts more.",
];

// Sigh sounds (visual text representations)
const SIGH_TEXTS = [
  "*sigh*",
  "*heavy sigh*",
  "*exhales meaninglessly*",
  "*breathes out slowly*",
  "...",
  "*dejected sigh*",
];

interface TapFeedback {
  id: number;
  x: number;
  y: number;
}

interface ThoughtBubble {
  id: number;
  text: string;
}

export default function TheGame() {
  // Penguin state
  const [penguinX, setPenguinX] = useState(0);
  const [distance, setDistance] = useState(0);
  const [isSighing, setIsSighing] = useState(false);
  const [currentThought, setCurrentThought] = useState<ThoughtBubble | null>(null);
  const [tapFeedbacks, setTapFeedbacks] = useState<TapFeedback[]>([]);
  const [sighText, setSighText] = useState<string | null>(null);
  const [direction, setDirection] = useState<"left" | "center" | "right">("center");

  // Refs for animation frame
  const distanceRef = useRef(0);
  const lastTimeRef = useRef(0);
  const penguinXRef = useRef(0);
  const directionChangeTimerRef = useRef(0);
  const thoughtTimerRef = useRef(0);
  const tapIdRef = useRef(0);
  const thoughtIdRef = useRef(0);

  // Random direction change (penguin questions his path)
  const changeDirection = useCallback(() => {
    const directions: ("left" | "center" | "right")[] = ["left", "center", "right"];
    const newDirection = directions[Math.floor(Math.random() * directions.length)];
    setDirection(newDirection);
  }, []);

  // Show a random existential thought
  const showThought = useCallback(() => {
    const thought = EXISTENTIAL_THOUGHTS[Math.floor(Math.random() * EXISTENTIAL_THOUGHTS.length)];
    const id = thoughtIdRef.current++;
    setCurrentThought({ id, text: thought });

    // Clear thought after 3 seconds
    setTimeout(() => {
      setCurrentThought(prev => prev?.id === id ? null : prev);
    }, 3000);
  }, []);

  // Handle tap - penguin sighs and keeps walking
  const handleTap = useCallback((e: React.TouchEvent | React.MouseEvent) => {
    // Get tap position for visual feedback
    const clientX = 'touches' in e ? e.touches[0].clientX : e.clientX;
    const clientY = 'touches' in e ? e.touches[0].clientY : e.clientY;

    // Add tap feedback ripple
    const id = tapIdRef.current++;
    setTapFeedbacks(prev => [...prev, { id, x: clientX, y: clientY }]);

    // Remove ripple after animation
    setTimeout(() => {
      setTapFeedbacks(prev => prev.filter(t => t.id !== id));
    }, 600);

    // Penguin sighs
    setIsSighing(true);
    const sigh = SIGH_TEXTS[Math.floor(Math.random() * SIGH_TEXTS.length)];
    setSighText(sigh);

    setTimeout(() => {
      setIsSighing(false);
      setSighText(null);
    }, 800);

    // Sometimes show a thought when tapped
    if (Math.random() > 0.6) {
      showThought();
    }
  }, [showThought]);

  // Prevent default touch behavior (scrolling)
  useEffect(() => {
    const preventScroll = (e: TouchEvent) => {
      e.preventDefault();
    };

    document.addEventListener('touchmove', preventScroll, { passive: false });
    return () => document.removeEventListener('touchmove', preventScroll);
  }, []);

  // Main game loop - slow, aimless walking
  useAnimationFrame((time) => {
    const deltaTime = lastTimeRef.current ? (time - lastTimeRef.current) / 1000 : 0;
    lastTimeRef.current = time;

    if (deltaTime > 0.1) return;

    // Slow, meaningless distance increment
    const distanceIncrement = deltaTime * 0.15; // Very slow
    const newDistance = distanceRef.current + distanceIncrement;
    distanceRef.current = newDistance;
    setDistance(newDistance);

    // Apply drift based on current direction (penguin wanders)
    let driftAmount = 0;
    if (direction === "left") driftAmount = -0.3;
    if (direction === "right") driftAmount = 0.3;

    const driftEffect = driftAmount * deltaTime * 8;
    let newX = penguinXRef.current + driftEffect;

    // Keep penguin within bounds (but barely care)
    newX = Math.max(-30, Math.min(30, newX));
    penguinXRef.current = newX;
    setPenguinX(newX);

    // Random direction changes (penguin questions his path)
    directionChangeTimerRef.current += deltaTime;
    if (directionChangeTimerRef.current > 4 + Math.random() * 6) {
      changeDirection();
      directionChangeTimerRef.current = 0;
    }

    // Random existential thoughts
    thoughtTimerRef.current += deltaTime;
    if (thoughtTimerRef.current > 8 + Math.random() * 12) {
      showThought();
      thoughtTimerRef.current = 0;
    }
  });

  return (
    <div
      className="relative w-full h-[100dvh] overflow-hidden nihilist-filter"
      style={{
        backgroundImage: "url('/assets/real-mountain.jpg')",
        backgroundSize: "cover",
        backgroundPosition: "center bottom",
        touchAction: "none"
      }}
      onTouchStart={handleTap}
      onClick={handleTap}
    >
      {/* Existential overlay - desaturated, dark */}
      <div className="absolute inset-0 z-10 existential-overlay pointer-events-none" />

      {/* Vignette for extra dread */}
      <div className="absolute inset-0 z-10 vignette pointer-events-none" />

      {/* Fog layer */}
      <div
        className="absolute inset-0 z-10 pointer-events-none fog-layer opacity-20"
        style={{
          background: "linear-gradient(90deg, transparent 0%, rgba(50,50,60,0.3) 50%, transparent 100%)"
        }}
      />

      {/* Tap feedback ripples */}
      {tapFeedbacks.map(tap => (
        <div
          key={tap.id}
          className="absolute z-50 w-16 h-16 rounded-full border-2 border-gray-400/50 tap-feedback pointer-events-none"
          style={{
            left: tap.x - 32,
            top: tap.y - 32,
          }}
        />
      ))}

      {/* THE PENGUIN - slouched and sad */}
      <div className="absolute inset-0 z-20 pointer-events-none">
        <motion.div
          className="absolute left-1/2 -translate-x-1/2 bottom-[15%]"
          animate={{
            x: penguinX * 3,
          }}
          transition={{
            x: { type: "spring", stiffness: 50, damping: 20 },
          }}
        >
          {/* Waddle animation container */}
          <motion.div
            className={`relative w-32 h-48 md:w-40 md:h-56 slouched ${isSighing ? 'sigh-animation' : 'waddle-animation'}`}
          >
            <Image
              src="/assets/back.png"
              alt="Depressed Penguin"
              fill
              className="object-contain grayscale brightness-[0.4] contrast-125"
              style={{
                filter: "grayscale(100%) brightness(0.4) contrast(1.2)"
              }}
            />
          </motion.div>

          {/* Sigh text */}
          {sighText && (
            <motion.div
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0 }}
              className="absolute -top-8 left-1/2 -translate-x-1/2 text-gray-400 text-sm font-mono whitespace-nowrap"
            >
              {sighText}
            </motion.div>
          )}

          {/* Thought bubble */}
          {currentThought && (
            <div
              key={currentThought.id}
              className="absolute -top-20 left-1/2 -translate-x-1/2 thought-bubble"
            >
              <div className="relative bg-gray-800/80 text-gray-400 px-4 py-2 rounded-lg text-xs md:text-sm font-mono max-w-[200px] text-center">
                {currentThought.text}
                {/* Thought bubble tail */}
                <div className="absolute -bottom-2 left-1/2 -translate-x-1/2 w-0 h-0 border-l-[6px] border-r-[6px] border-t-[8px] border-l-transparent border-r-transparent border-t-gray-800/80" />
              </div>
            </div>
          )}
        </motion.div>
      </div>

      {/* HUD - Apathetic distance counter */}
      <div className="fixed top-6 left-6 z-40 font-mono text-gray-500 apathetic-counter">
        <div className="text-xs tracking-widest opacity-50">DISTANCE (NOT THAT IT MATTERS)</div>
        <div className="text-2xl md:text-3xl font-bold tracking-wider">
          {distance.toFixed(2)} <span className="text-xs opacity-50">m</span>
        </div>
      </div>

      {/* Direction indicator */}
      <div className="fixed top-6 right-6 z-40 font-mono text-gray-600 text-xs tracking-widest">
        <div className="opacity-50">HEADING</div>
        <div className="text-sm">
          {direction === "left" && "← nowhere in particular"}
          {direction === "center" && "forward... probably"}
          {direction === "right" && "→ somewhere, maybe"}
        </div>
      </div>

      {/* Mobile tap hint */}
      <div className="fixed bottom-8 left-1/2 -translate-x-1/2 z-40 text-gray-600 text-xs font-mono tracking-widest text-center">
        <div className="opacity-40">TAP ANYWHERE</div>
        <div className="opacity-30 text-[10px]">(it won't help)</div>
      </div>

      {/* Existential quote at bottom */}
      <div className="fixed bottom-4 left-4 right-4 z-30 text-center">
        <p className="text-gray-600/40 text-[10px] font-mono tracking-widest">
          "THE PENGUIN WALKS NOT BECAUSE HE HAS A DESTINATION, BUT BECAUSE HE HAS FEET"
        </p>
      </div>
    </div>
  );
}
