"use client";

import { useState, useEffect } from "react";
import Image from "next/image";
import { motion, AnimatePresence } from "framer-motion";
import TheGame from "@/components/TheGame";

type Difficulty = "EASY" | "MEDIUM" | "HARD";
type Phase = "GATE" | "DIFFICULTY" | "INSTRUCTIONS" | "GAME" | "VICTORY" | "DEFEAT";

export default function Home() {
  const [phase, setPhase] = useState<Phase>("GATE");
  const [difficulty, setDifficulty] = useState<Difficulty>("MEDIUM");
  const [status, setStatus] = useState("ACTIVE");
  const [finalDistance, setFinalDistance] = useState(0);
  const [finalTime, setFinalTime] = useState(0);
  const [hasSeenInstructions, setHasSeenInstructions] = useState(false);

  // Check localStorage for first-time visit
  useEffect(() => {
    const seen = localStorage.getItem("penguin-instructions-seen");
    if (seen === "true") {
      setHasSeenInstructions(true);
    }
  }, []);

  // Handle Visibility Change (Psychological Defeat)
  useEffect(() => {
    if (phase !== "GAME") return;

    const handleVisibilityChange = () => {
      if (document.hidden) {
        setPhase("DEFEAT");
        setStatus("YOU LOOKED AWAY");
      }
    };

    document.addEventListener("visibilitychange", handleVisibilityChange);
    return () => document.removeEventListener("visibilitychange", handleVisibilityChange);
  }, [phase]);

  const handleBeginMarch = () => {
    // After Begin March, show difficulty selection
    setPhase("DIFFICULTY");
  };

  const handleDifficultySelect = (d: Difficulty) => {
    setDifficulty(d);
    if (hasSeenInstructions) {
      setPhase("GAME");
    } else {
      setPhase("INSTRUCTIONS");
    }
  };

  const handleStartGame = () => {
    localStorage.setItem("penguin-instructions-seen", "true");
    setHasSeenInstructions(true);
    setPhase("GAME");
  };

  const handleGameOver = (distance: number, time: number) => {
    setFinalDistance(distance);
    setFinalTime(time);
    setStatus("YOU LOST CONTROL");
    setPhase("DEFEAT");
  };

  const handleVictory = (distance: number, time: number) => {
    setFinalDistance(distance);
    setFinalTime(time);
    setPhase("VICTORY");
  };

  const handleRestart = () => {
    setPhase("GATE");
    setStatus("ACTIVE");
    setFinalDistance(0);
    setFinalTime(0);
  };

  const formatTime = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = Math.floor(seconds % 60);
    return `${mins}:${secs.toString().padStart(2, "0")}`;
  };

  return (
    <main className="relative h-screen w-full overflow-hidden bg-[#F5F9FC] font-mono select-none">

      {/* ----------------- PHASE 1: THE GATE (Original Hero) ----------------- */}
      <AnimatePresence mode="wait">
        {phase === "GATE" && (
          <motion.div
            key="gate"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.5 }}
            className="absolute inset-0 z-50 flex flex-col items-center justify-center text-black"
          >
            {/* Background Image */}
            <div className="absolute inset-0 z-0">
              <Image
                src="/assets/gate-bg.jpg"
                alt="Arctic Landscape"
                fill
                className="object-cover"
                priority
              />
              <div className="absolute inset-0 bg-white/40"></div>
            </div>

            {/* Content - Original "But Why" Design */}
            <div className="relative z-10 text-center space-y-4 px-4 tracking-widest">
              <h1 className="text-6xl md:text-9xl font-black uppercase drop-shadow-sm">But Why</h1>
              <p className="text-sm md:text-base font-bold text-gray-700">UNTIL DEATH, ALL DEFEAT IS PSYCHOLOGICAL.</p>
            </div>

            <button
              onClick={handleBeginMarch}
              className="relative z-10 mt-12 group bg-black px-16 py-6 text-white hover:bg-neutral-800 transition-all duration-300 active:scale-95"
            >
              <span className="uppercase font-bold tracking-[0.25em] text-lg">Begin March</span>
            </button>
          </motion.div>
        )}
      </AnimatePresence>


      {/* ----------------- PHASE 2: DIFFICULTY SELECTION ----------------- */}
      <AnimatePresence mode="wait">
        {phase === "DIFFICULTY" && (
          <motion.div
            key="difficulty"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.5 }}
            className="absolute inset-0 z-50 flex flex-col items-center justify-center bg-[#F5F9FC] text-black"
          >
            <div className="text-center space-y-8">
              <h2 className="text-4xl md:text-6xl font-black uppercase tracking-widest">Choose Your Path</h2>
              <p className="text-gray-600 tracking-widest">70 KM TO SURVIVAL</p>

              <div className="flex flex-col md:flex-row gap-4 mt-8">
                {(["EASY", "MEDIUM", "HARD"] as Difficulty[]).map((d) => (
                  <button
                    key={d}
                    onClick={() => handleDifficultySelect(d)}
                    className="group px-12 py-6 bg-white border-2 border-black hover:bg-black hover:text-white transition-all duration-300"
                  >
                    <span className="block text-2xl font-black uppercase tracking-wider">{d}</span>
                    <span className="block text-xs mt-2 opacity-60">
                      {d === "EASY" && "Gentle winds"}
                      {d === "MEDIUM" && "Strong gusts"}
                      {d === "HARD" && "Blizzard"}
                    </span>
                  </button>
                ))}
              </div>
            </div>
          </motion.div>
        )}
      </AnimatePresence>


      {/* ----------------- PHASE 3: INSTRUCTIONS ----------------- */}
      <AnimatePresence mode="wait">
        {phase === "INSTRUCTIONS" && (
          <motion.div
            key="instructions"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.5 }}
            className="absolute inset-0 z-50 flex flex-col items-center justify-center bg-[#F5F9FC] text-black px-8"
          >
            <div className="max-w-md text-center space-y-8">
              <h2 className="text-4xl md:text-6xl font-black uppercase tracking-widest">How to Survive</h2>

              <div className="space-y-6 text-left">
                <div className="flex items-start gap-4">
                  <span className="text-2xl font-black">01</span>
                  <div>
                    <p className="font-bold uppercase tracking-wider">The Wind</p>
                    <p className="text-gray-600 text-sm">Arctic gusts will push your penguin left and right.</p>
                  </div>
                </div>

                <div className="flex items-start gap-4">
                  <span className="text-2xl font-black">02</span>
                  <div>
                    <p className="font-bold uppercase tracking-wider">Stay Centered</p>
                    <p className="text-gray-600 text-sm">Use <span className="font-mono bg-black text-white px-2 py-0.5">←</span> <span className="font-mono bg-black text-white px-2 py-0.5">→</span> or <span className="font-mono bg-black text-white px-2 py-0.5">A</span> <span className="font-mono bg-black text-white px-2 py-0.5">D</span> to fight the wind.</p>
                  </div>
                </div>

                <div className="flex items-start gap-4">
                  <span className="text-2xl font-black">03</span>
                  <div>
                    <p className="font-bold uppercase tracking-wider">Reach 70 KM</p>
                    <p className="text-gray-600 text-sm">March through the storm. Never look away.</p>
                  </div>
                </div>
              </div>

              <p className="text-xs text-gray-500 tracking-widest uppercase pt-4">Mobile: Tap left/right side of screen</p>

              <button
                onClick={handleStartGame}
                className="mt-8 bg-black px-12 py-4 text-white hover:bg-neutral-800 transition-all duration-300 active:scale-95"
              >
                <span className="uppercase font-bold tracking-[0.2em]">I Understand</span>
              </button>
            </div>
          </motion.div>
        )}
      </AnimatePresence>


      {/* ----------------- PHASE 4: THE GAME ----------------- */}
      <AnimatePresence>
        {phase === "GAME" && (
          <motion.div
            key="game"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ duration: 1 }}
            className="absolute inset-0 w-full h-full"
          >
            <TheGame
              difficulty={difficulty}
              onGameOver={handleGameOver}
              onVictory={handleVictory}
            />
          </motion.div>
        )}
      </AnimatePresence>


      {/* ----------------- PHASE 5: VICTORY SCREEN ----------------- */}
      <AnimatePresence>
        {phase === "VICTORY" && (
          <motion.div
            key="victory"
            initial={{ opacity: 0, scale: 0.9 }}
            animate={{ opacity: 1, scale: 1 }}
            exit={{ opacity: 0 }}
            className="absolute inset-0 z-50 flex flex-col items-center justify-center bg-gradient-to-b from-sky-100 to-white text-black"
          >
            <motion.div
              initial={{ y: 20 }}
              animate={{ y: 0 }}
              transition={{ delay: 0.2 }}
              className="text-center"
            >
              <h1 className="text-5xl md:text-8xl font-black tracking-widest uppercase mb-4">
                YOU MADE IT
              </h1>
              <p className="text-xl md:text-2xl font-bold tracking-widest text-gray-600 mb-8">
                70 KM CONQUERED
              </p>

              <div className="flex gap-8 justify-center mb-12">
                <div className="text-center">
                  <p className="text-4xl font-black">{formatTime(finalTime)}</p>
                  <p className="text-xs tracking-widest text-gray-500">TIME</p>
                </div>
                <div className="text-center">
                  <p className="text-4xl font-black">{difficulty}</p>
                  <p className="text-xs tracking-widest text-gray-500">DIFFICULTY</p>
                </div>
              </div>

              <button
                onClick={handleRestart}
                className="bg-black px-12 py-4 text-white hover:bg-neutral-800 transition-all active:scale-95"
              >
                <span className="uppercase font-bold tracking-[0.2em]">Play Again</span>
              </button>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>


      {/* ----------------- PHASE 6: DEFEAT SCREEN ----------------- */}
      <AnimatePresence>
        {phase === "DEFEAT" && (
          <motion.div
            key="defeat"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="absolute inset-0 z-50 flex flex-col items-center justify-center backdrop-blur-md bg-white/60 text-red-600"
          >
            <h1 className="text-4xl md:text-7xl font-black tracking-widest uppercase glitch-text mb-4 text-center px-4">
              Psychological Defeat
            </h1>
            <p className="text-black font-bold tracking-[0.2em] mb-2">{status}</p>
            <p className="text-gray-500 text-sm tracking-widest mb-12">
              Distance: {finalDistance.toFixed(2)} KM
            </p>

            <button
              onClick={handleRestart}
              className="border-2 border-black px-10 py-3 text-black font-bold uppercase tracking-widest hover:bg-black hover:text-white transition-colors"
            >
              Try Again
            </button>
          </motion.div>
        )}
      </AnimatePresence>

    </main>
  );
}
