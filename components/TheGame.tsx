"use client";

import { useState, useEffect, useCallback, useRef } from "react";
import Image from "next/image";
import { motion, useAnimationFrame } from "framer-motion";

type Difficulty = "EASY" | "MEDIUM" | "HARD";

interface TheGameProps {
    difficulty: Difficulty;
    onGameOver: (distance: number, time: number) => void;
    onVictory: (distance: number, time: number) => void;
}

const DIFFICULTY_CONFIG = {
    EASY: { windMultiplier: 0.5, windInterval: 4, failThreshold: 50 },
    MEDIUM: { windMultiplier: 1.0, windInterval: 2, failThreshold: 45 },
    HARD: { windMultiplier: 1.5, windInterval: 1, failThreshold: 40 },
};

const GOAL_DISTANCE = 70;

export default function TheGame({ difficulty, onGameOver, onVictory }: TheGameProps) {
    const config = DIFFICULTY_CONFIG[difficulty];

    // Game state
    const [penguinX, setPenguinX] = useState(0);
    const [penguinTilt, setPenguinTilt] = useState(0);
    const [distance, setDistance] = useState(0);
    const [windForce, setWindForce] = useState(0);
    const [windStatus, setWindStatus] = useState("CALM");
    const [isGameActive, setIsGameActive] = useState(true);

    const [gameEndState, setGameEndState] = useState<{ type: "victory" | "defeat" | null; distance: number; time: number }>({ type: null, distance: 0, time: 0 });

    // Refs
    const penguinXRef = useRef(0);
    const distanceRef = useRef(0);
    const lastTimeRef = useRef(0);
    const windChangeTimerRef = useRef(0);
    const gameStartTimeRef = useRef(Date.now());
    const tiltTimeoutRef = useRef<NodeJS.Timeout | null>(null);

    // THE KEY MECHANIC: Scale down penguin from 1.0 to 0.05 as he walks into the distance
    const progress = distance / GOAL_DISTANCE; // 0 to 1
    const penguinScale = Math.max(0.05, 1.0 - progress * 0.95); // 1.0 → 0.05

    // Handle game end via useEffect
    useEffect(() => {
        if (gameEndState.type === "victory") {
            onVictory(gameEndState.distance, gameEndState.time);
        } else if (gameEndState.type === "defeat") {
            onGameOver(gameEndState.distance, gameEndState.time);
        }
    }, [gameEndState, onVictory, onGameOver]);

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

    const handleMove = useCallback((direction: "left" | "right") => {
        if (!isGameActive) return;

        const moveAmount = 4;
        const tiltAmount = direction === "left" ? -10 : 10;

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

    // Main game loop
    useAnimationFrame((time) => {
        if (!isGameActive) return;

        const deltaTime = lastTimeRef.current ? (time - lastTimeRef.current) / 1000 : 0;
        lastTimeRef.current = time;

        if (deltaTime > 0.1) return;

        // Increase distance
        const distanceIncrement = deltaTime * 0.4;
        const newDistance = distanceRef.current + distanceIncrement;
        distanceRef.current = newDistance;
        setDistance(newDistance);

        // Check victory
        if (newDistance >= GOAL_DISTANCE) {
            setIsGameActive(false);
            const finalTime = (Date.now() - gameStartTimeRef.current) / 1000;
            setGameEndState({ type: "victory", distance: GOAL_DISTANCE, time: finalTime });
            return;
        }

        // Apply wind drift
        const windEffect = windForce * deltaTime * 15;
        const newX = penguinXRef.current + windEffect;
        penguinXRef.current = newX;
        setPenguinX(newX);

        // Check fail state
        if (Math.abs(newX) > config.failThreshold) {
            setIsGameActive(false);
            const finalTime = (Date.now() - gameStartTimeRef.current) / 1000;
            setGameEndState({ type: "defeat", distance: newDistance, time: finalTime });
            return;
        }

        // Change wind periodically
        windChangeTimerRef.current += deltaTime;
        if (windChangeTimerRef.current > config.windInterval) {
            updateWind();
            windChangeTimerRef.current = 0;
        }
    });

    useEffect(() => {
        updateWind();
        gameStartTimeRef.current = Date.now();
    }, [updateWind]);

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
            {/* ============ INVISIBLE TAP ZONES ============ */}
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

            {/* ============ COLOR GRADING OVERLAY (The Glue) ============ */}
            <div className="absolute inset-0 z-10 bg-blue-900/20 pointer-events-none" />

            {/* ============ WIND VISUAL ============ */}
            {Math.abs(windForce) > 0.3 && (
                <motion.div
                    className="absolute inset-0 z-15 pointer-events-none"
                    style={{
                        background: windForce < 0
                            ? "linear-gradient(to left, transparent 50%, rgba(180,200,230,0.4) 100%)"
                            : "linear-gradient(to right, transparent 50%, rgba(180,200,230,0.4) 100%)",
                    }}
                    animate={{ opacity: [0.3, 0.7, 0.3] }}
                    transition={{ duration: 0.6, repeat: Infinity }}
                />
            )}

            {/* ============ THE PENGUIN (Aligned to Footprints) ============ */}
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
                    {/* Walking animation */}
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
                <div className="text-[10px] opacity-70">{difficulty} • ← A / D →</div>
            </div>

            {/* ============ PROGRESS BAR ============ */}
            <div className="fixed top-0 left-0 right-0 z-40 h-1.5 bg-white/20">
                <motion.div
                    className="h-full bg-white"
                    style={{ width: `${progressPercent}%` }}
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
