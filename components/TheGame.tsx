"use client";

import { useState, useEffect, useCallback, useRef } from "react";
import Image from "next/image";
import { motion, AnimatePresence, useAnimationFrame } from "framer-motion";

// --- TYPES ---
type Difficulty = "EASY" | "MEDIUM" | "HARD";

interface TheGameProps {
  difficulty: Difficulty;
  onGameOver: (distance: number, time: number) => void;
  onVictory: (distance: number, time: number) => void;
}

interface Thought {
  id: string;
  text: string;
  x: number;
  y: number;
}

// --- CONFIG ---
const DIFFICULTY_CONFIG = {
  EASY: { windMultiplier: 0.5, windInterval: 4, failThreshold: 50, dreadRate: 0.5 },
  MEDIUM: { windMultiplier: 1.0, windInterval: 2, failThreshold: 45, dreadRate: 1.0 },
  HARD: { windMultiplier: 1.5, windInterval: 1, failThreshold: 40, dreadRate: 1.5 },
};

const GOAL_DISTANCE = 70;
const DREAD_MAX = 100;

const NIHILIST_THOUGHTS = [
  "Why walk?", "It's all white.", "My feet are cold.", "Is this it?",
  "Just endless snow.", "Do I exist?", "Silence is loud.", "Nobody is watching.",
  "A waste of energy.", "Going nowhere.", "What was I doing?", "Just stop.",
  "The mountain laughs.", "I am small.", "Entropy wins."
];

export default function TheGame({ difficulty, onGameOver, onVictory }: TheGameProps) {
  const config = DIFFICULTY_CONFIG[difficulty];

  // --- STATE ---
  // Physics
  const [penguinX, setPenguinX] = useState(0);
  const [penguinTilt, setPenguinTilt] = useState(0);
  const [distance, setDistance] = useState(0);

  // Atmosphere
  const [windForce, setWindForce] = useState(0);
  const [windStatus, setWindStatus] = useState("CALM");
  const [dread, setDread] = useState(0);
  const [thoughts, setThoughts] = useState<Thought[]>([]);
  const [isGameActive, setIsGameActive] = useState(true);

  // Game End
  const [gameEndState, setGameEndState] = useState<{ type: "victory" | "defeat" | null; distance: number; time: number }>({ type: null, distance: 0, time: 0 });

  // --- REFS ---
  const penguinXRef = useRef(0);
  const distanceRef = useRef(0);
  const dreadRef = useRef(0);
  const lastTimeRef = useRef(0);
  const windChangeTimerRef = useRef(0);
  const thoughtTimerRef = useRef(0);
  const gameStartTimeRef = useRef(Date.now());
  const tiltTimeoutRef = useRef<NodeJS.Timeout | null>(null);

  // --- DERIVED VALUES ---
  // Scale down penguin from 1.0 to 0.05 as he walks into the distance
  const progress = distance / GOAL_DISTANCE;
  const penguinScale = Math.max(0.05, 1.0 - progress * 0.95);
  const dreadOpacity = Math.min(0.8, dread / 100); // Screen gets darker/vignetted with dread

  // --- EFFECTS ---

  // Handle game end
  useEffect(() => {
    if (gameEndState.type === "victory") {
      onVictory(gameEndState.distance, gameEndState.time);
    } else if (gameEndState.type === "defeat") {
      onGameOver(gameEndState.distance, gameEndState.time);
    }
  }, [gameEndState, onVictory, onGameOver]);

  // Wind Logic
  const updateWind = useCallback(() => {
    const baseWind = (Math.random() - 0.5) * 2;
    const newWind = baseWind * config.windMultiplier;
    setWindForce(newWind);

    if (Math.abs(newWind) < 0.3) {
      setWindStatus("CALM");
    } else if (newWind < -0.3) {
      setWindStatus("← GUST");
    } else {
      setWindStatus("GUST →");
    }
  }, [config.windMultiplier]);

  // Initial Setup
  useEffect(() => {
    updateWind();
    gameStartTimeRef.current = Date.now();
  }, [updateWind]);

  // Input Handler
  const handleMove = useCallback((direction: "left" | "right") => {
    if (!isGameActive) return;

    const moveAmount = 4;
    const tiltAmount = direction === "left" ? -10 : 10;

    // Relief dread slightly on successful movement
    setDread(d => Math.max(0, d - 0.5));
    dreadRef.current = Math.max(0, dreadRef.current - 0.5);

    setPenguinX(prev => {
      const newX = direction === "left" ? prev - moveAmount : prev + moveAmount;
      penguinXRef.current = newX;
      return Math.max(-50, Math.min(50, newX));
    });

    setPenguinTilt(tiltAmount);

    if (tiltTimeoutRef.current) {
      clearTimeout(tiltTimeoutRef.current);
    }
    tiltTimeoutRef.current = setTimeout(() => {
      setPenguinTilt(0);
    }, 150);
  }, [isGameActive]);

  // Keyboard controls
  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === "ArrowLeft" || e.key === "a" || e.key === "A") {
        handleMove("left");
      } else if (e.key === "ArrowRight" || e.key === "d" || e.key === "D") {
        handleMove("right");
      }
    };

    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [handleMove]);

  // --- MAIN LOOP ---
  useAnimationFrame((time) => {
    if (!isGameActive) return;

    const deltaTime = lastTimeRef.current ? (time - lastTimeRef.current) / 1000 : 0;
    lastTimeRef.current = time;

    if (deltaTime > 0.1) return;

    // 1. Distance Calculation
    const distanceIncrement = deltaTime * 0.4;
    const newDistance = distanceRef.current + distanceIncrement;
    distanceRef.current = newDistance;
    setDistance(newDistance);

    // 2. Victory Check
    if (newDistance >= GOAL_DISTANCE) {
      setIsGameActive(false);
      const finalTime = (Date.now() - gameStartTimeRef.current) / 1000;
      setGameEndState({ type: "victory", distance: GOAL_DISTANCE, time: finalTime });
      return;
    }

    // 3. Physics & Fail Check
    const windEffect = windForce * deltaTime * 15;
    const newX = penguinXRef.current + windEffect;
    penguinXRef.current = newX;
    setPenguinX(newX);

    if (Math.abs(newX) > config.failThreshold) {
      setIsGameActive(false);
      const finalTime = (Date.now() - gameStartTimeRef.current) / 1000;
      setGameEndState({ type: "defeat", distance: newDistance, time: finalTime });
      return;
    }

    // 4. Dread Mechanic (Psychological Pressure)
    const dreadIncrease = deltaTime * config.dreadRate;
    const newDread = dreadRef.current + dreadIncrease;
    dreadRef.current = newDread;
    setDread(newDread);

    if (newDread >= DREAD_MAX) {
      setIsGameActive(false);
      const finalTime = (Date.now() - gameStartTimeRef.current) / 1000;
      setGameEndState({ type: "defeat", distance: newDistance, time: finalTime });
      return;
    }

    // 5. Thoughts System
    thoughtTimerRef.current += deltaTime;
    if (thoughtTimerRef.current > 6) { // Every 6 seconds
      if (Math.random() > 0.5) {
        const thoughtText = NIHILIST_THOUGHTS[Math.floor(Math.random() * NIHILIST_THOUGHTS.length)];
        const newThought = {
          id: Date.now().toString(),
          text: thoughtText,
          x: Math.random() * 60 - 30, // Random position near penguin
          y: Math.random() * 20 + 20
        };
        setThoughts(prev => [...prev.slice(-2), newThought]); // Keep last 3
      }
      thoughtTimerRef.current = 0;
    }

    // 6. Wind Timer
    windChangeTimerRef.current += deltaTime;
    if (windChangeTimerRef.current > config.windInterval) {
      updateWind();
      windChangeTimerRef.current = 0;
    }
  });

  const progressPercent = (distance / GOAL_DISTANCE) * 100;

  return (
    <div
      className="relative w-full h-[100dvh] overflow-hidden bg-cover bg-center bg-no-repeat"
      style={{
        backgroundImage: "url('/assets/real-mountain.jpg')",
        backgroundPosition: "center bottom",
        touchAction: "none"
      }}
    >
      {/* ============ CONTROLS ============ */}
      <div
        className="absolute left-0 top-0 w-1/2 h-full z-50 cursor-pointer"
        onTouchStart={() => handleMove("left")}
        onClick={() => handleMove("left")}
      />
      <div
        className="absolute right-0 top-0 w-1/2 h-full z-50 cursor-pointer"
        onTouchStart={() => handleMove("right")}
        onClick={() => handleMove("right")}
      />

      {/* ============ CINEMATIC OVERLAYS ============ */}
      {/* 1. Color Grade */}
      <div className="absolute inset-0 z-10 bg-blue-900/20 pointer-events-none" />

      {/* 2. Dread Vignette (Darkens edges as dread increases) */}
      <div
        className="absolute inset-0 z-15 pointer-events-none transition-opacity duration-1000"
        style={{
          opacity: dreadOpacity,
          background: "radial-gradient(circle at center, transparent 30%, black 120%)"
        }}
      />

      {/* ============ WIND VISUAL ============ */}
      {Math.abs(windForce) > 0.3 && (
        <motion.div
          className="absolute inset-0 z-20 pointer-events-none"
          style={{
            background: windForce < 0
              ? "linear-gradient(to left, transparent 50%, rgba(200,230,255,0.2) 100%)"
              : "linear-gradient(to right, transparent 50%, rgba(200,230,255,0.2) 100%)",
          }}
          animate={{ opacity: [0.2, 0.5, 0.2] }}
          transition={{ duration: 0.8, repeat: Infinity }}
        />
      )}

      {/* ============ THOUGHTS BUBBLES ============ */}
      <AnimatePresence>
        {thoughts.map(t => (
          <motion.div
            key={t.id}
            initial={{ opacity: 0, scale: 0.8, y: t.y }}
            animate={{ opacity: 1, scale: 1, y: t.y - 10 }}
            exit={{ opacity: 0, y: t.y - 20 }}
            className="absolute z-30 left-1/2 -translate-x-1/2 pointer-events-none"
            style={{ top: `${50 - t.y}%`, left: `calc(50% + ${t.x}px)` }}
          >
            <div className="bg-white/10 backdrop-blur-sm border border-white/20 px-3 py-1.5 rounded-full text-xs font-mono text-white/90">
              {t.text}
            </div>
          </motion.div>
        ))}
      </AnimatePresence>

      {/* ============ THE PENGUIN ============ */}
      <div className="absolute inset-0 z-20 pointer-events-none">
        <motion.div
          className="absolute left-1/2 -translate-x-1/2 bottom-[10%]"
          style={{
            x: `${penguinX}vw`,
            scale: penguinScale,
            rotate: penguinTilt,
          }}
          transition={{
            x: { type: "spring", stiffness: 300, damping: 30 },
            rotate: { duration: 0.1 },
            scale: { type: "tween", duration: 0.3 }
          }}
        >
          <motion.div
            className="relative w-32 h-48 md:w-48 md:h-64"
            animate={{ y: [0, -5, 0] }}
            transition={{ duration: 0.4, repeat: Infinity, ease: "easeInOut" }}
          >
            <Image
              src="/assets/back.png"
              alt="Walker"
              fill
              className="object-contain mix-blend-multiply grayscale brightness-50 contrast-125"
            />
          </motion.div>
        </motion.div>
      </div>

      {/* ============ HUD ============ */}
      <div className="fixed top-6 left-6 z-40 flex flex-col space-y-2 text-xs md:text-sm font-bold font-mono tracking-widest mix-blend-difference text-white">
        <div>DISTANCE: {distance.toFixed(2)} / {GOAL_DISTANCE} KM</div>
        <div>WIND: <span className={Math.abs(windForce) > 0.5 ? "text-red-400" : "text-green-400"}>{windStatus}</span></div>
        <div>DREAD: <span className="text-purple-300">{Math.round(dread)}%</span></div>
        <div className="text-[10px] opacity-70">{difficulty} • ← A / D →</div>
      </div>

      {/* ============ PROGRESS BAR ============ */}
      <div className="fixed top-0 left-0 right-0 z-40 h-1.5 bg-white/20">
        <motion.div
          className="h-full bg-white"
          style={{ width: `${progressPercent}%` }}
        />
      </div>

      {/* ============ DREAD BAR (Subtle bottom visual) ============ */}
      <div className="fixed bottom-0 left-0 right-0 z-40 h-1 bg-purple-900/0">
        <motion.div
          className="h-full bg-purple-500/50 blur-sm"
          style={{ width: `${dread}%` }}
        />
      </div>

      {/* ============ GOAL INDICATOR ============ */}
      <div className="fixed top-6 right-6 z-40 font-mono text-xs md:text-sm font-bold tracking-widest mix-blend-difference text-white">
        {(GOAL_DISTANCE - distance).toFixed(1)} KM LEFT
      </div>

      {/* ============ POSITION BAR ============ */}
      <div className="fixed bottom-4 left-1/2 -translate-x-1/2 z-40 w-48 h-2 bg-white/30 rounded-full overflow-hidden backdrop-blur-sm">
        <motion.div
          className="absolute top-0 h-full w-4 bg-white rounded-full shadow-lg"
          style={{ left: `calc(50% + ${penguinX}% - 8px)` }}
        />
        <div className="absolute left-0 top-0 w-[10%] h-full bg-red-500/50" />
        <div className="absolute right-0 top-0 w-[10%] h-full bg-red-500/50" />
      </div>

      {/* ============ TAP HINTS ============ */}
      <div className="md:hidden fixed bottom-14 left-4 z-40 text-xs font-mono text-white/50 pointer-events-none">← TAP</div>
      <div className="md:hidden fixed bottom-14 right-4 z-40 text-xs font-mono text-white/50 pointer-events-none">TAP →</div>
    </div>
  );
}
