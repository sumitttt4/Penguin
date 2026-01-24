"use client";

import { useState } from "react";
import Image from "next/image";
import { motion, AnimatePresence } from "framer-motion";
import TheGame from "@/components/TheGame";

type Phase = "GATE" | "GAME";

export default function Home() {
  const [phase, setPhase] = useState<Phase>("GATE");

  const handleBeginMarch = () => {
    setPhase("GAME");
  };

  const handleRestart = () => {
    setPhase("GATE");
  };

  return (
    <main className="relative h-screen w-full overflow-hidden bg-[#1a1a1a] font-mono select-none">

      {/* ----------------- PHASE 1: THE GATE (Nihilist Hero) ----------------- */}
      <AnimatePresence mode="wait">
        {phase === "GATE" && (
          <motion.div
            key="gate"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 1 }}
            className="absolute inset-0 z-50 flex flex-col items-center justify-center text-gray-400"
          >
            {/* Background Image - desaturated */}
            <div className="absolute inset-0 z-0">
              <Image
                src="/assets/gate-bg.jpg"
                alt="Empty Landscape"
                fill
                className="object-cover grayscale brightness-[0.3] contrast-75"
                priority
              />
              <div className="absolute inset-0 bg-black/60"></div>
              <div className="absolute inset-0 vignette"></div>
            </div>

            {/* Content - Nihilist Design */}
            <motion.div
              className="relative z-10 text-center space-y-6 px-4 tracking-widest"
              initial={{ y: 20, opacity: 0 }}
              animate={{ y: 0, opacity: 1 }}
              transition={{ delay: 0.5, duration: 1 }}
            >
              <h1 className="text-5xl md:text-8xl font-black uppercase text-gray-300 tracking-wider">
                But Why
              </h1>
              <p className="text-xs md:text-sm font-normal text-gray-500 max-w-md mx-auto leading-relaxed">
                A penguin walks. Not toward anything. Not away from anything.
                <br />
                <span className="opacity-50">Just... walks.</span>
              </p>
              <p className="text-[10px] text-gray-600 tracking-[0.3em] uppercase mt-4">
                Based on the viral depressed penguin meme
              </p>
            </motion.div>

            <motion.button
              onClick={handleBeginMarch}
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              transition={{ delay: 1.5, duration: 0.5 }}
              className="relative z-10 mt-12 group border border-gray-600 px-12 py-4 text-gray-400 hover:bg-gray-900 hover:text-gray-300 transition-all duration-500"
            >
              <span className="uppercase font-normal tracking-[0.25em] text-sm">Begin the March</span>
              <span className="block text-[10px] text-gray-600 mt-1 tracking-widest">(or don't. it doesn't matter.)</span>
            </motion.button>

            {/* Existential quote */}
            <motion.p
              className="absolute bottom-8 left-4 right-4 text-center text-[10px] text-gray-700 tracking-widest z-10"
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              transition={{ delay: 2, duration: 1 }}
            >
              "THE MARCH CONTINUES WHETHER YOU WATCH OR NOT"
            </motion.p>
          </motion.div>
        )}
      </AnimatePresence>


      {/* ----------------- PHASE 2: THE GAME (Walking Simulator) ----------------- */}
      <AnimatePresence>
        {phase === "GAME" && (
          <motion.div
            key="game"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ duration: 2 }}
            className="absolute inset-0 w-full h-full"
          >
            <TheGame />

            {/* Exit button - very subtle */}
            <button
              onClick={handleRestart}
              className="fixed top-4 right-4 z-50 text-gray-600 hover:text-gray-400 text-xs font-mono tracking-widest opacity-30 hover:opacity-60 transition-opacity"
            >
              [EXIT]
            </button>
          </motion.div>
        )}
      </AnimatePresence>

    </main>
  );
}
