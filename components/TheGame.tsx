"use client";

import { useState, useEffect, useCallback, useRef } from "react";
import Image from "next/image";
import { motion, AnimatePresence, useAnimationFrame } from "framer-motion";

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
  "Why am I even waddling?",
  "70km for what exactly?",
  "Does my rescuer even remember me?",
  "...they said it gets better",
  "...it didn't",
  "...at least the ice is cold",
  "...cold like my prospects",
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

// Absurdist obstacles representing life's struggles
const OBSTACLE_TYPES = [
  { text: "RESPONSIBILITIES", emoji: "📋", size: "large" },
  { text: "EXPECTATIONS", emoji: "👀", size: "large" },
  { text: "MONDAY", emoji: "📅", size: "medium" },
  { text: "SMALL TALK", emoji: "💬", size: "medium" },
  { text: "MOTIVATION", emoji: "✨", size: "small", ironic: true },
  { text: "ADULTING", emoji: "🏠", size: "medium" },
  { text: "EMAILS", emoji: "📧", size: "small" },
  { text: "TAXES", emoji: "📑", size: "large" },
  { text: "ALARM CLOCK", emoji: "⏰", size: "small" },
  { text: "NETWORKING", emoji: "🤝", size: "medium" },
  { text: "SELF CARE", emoji: "🧘", size: "small", ironic: true },
  { text: "PRODUCTIVITY", emoji: "📈", size: "medium", ironic: true },
  { text: "PHONE CALLS", emoji: "📱", size: "small" },
  { text: "OPTIMISM", emoji: "🌈", size: "small", ironic: true },
  { text: "DEADLINES", emoji: "⏳", size: "large" },
  { text: "RENT", emoji: "💸", size: "large" },
  { text: "FUTURE PLANS", emoji: "🗓️", size: "medium" },
  { text: "SOCIAL EVENTS", emoji: "🎉", size: "medium" },
  { text: "GROCERIES", emoji: "🛒", size: "small" },
  { text: "EXERCISE", emoji: "🏃", size: "small", ironic: true },
];

// Reactions when obstacle passes through penguin
const OBSTACLE_REACTIONS = [
  "*unbothered*",
  "*doesn't notice*",
  "*keeps walking*",
  "*whatever*",
  "*seen worse*",
  "*not today*",
  "*meh*",
  "...",
  "*barely registers*",
  "*numb to it*",
];

// Annoyed dodge reactions
const DODGE_REACTIONS = [
  "*annoyed shuffle*",
  "*reluctant sidestep*",
  "*ugh, fine*",
  "*visible irritation*",
  "*minimal effort dodge*",
  "*barely moves*",
  "*sighs and shifts*",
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

interface Obstacle {
  id: number;
  type: typeof OBSTACLE_TYPES[number];
  x: number;
  y: number;
  side: "left" | "right";
  speed: number;
  passed: boolean;
}

interface Reaction {
  id: number;
  text: string;
  x: number;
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
  const [obstacles, setObstacles] = useState<Obstacle[]>([]);
  const [reactions, setReactions] = useState<Reaction[]>([]);
  const [isDodging, setIsDodging] = useState(false);
  const [obstaclesPassed, setObstaclesPassed] = useState(0);

  // Refs for animation frame
  const distanceRef = useRef(0);
  const lastTimeRef = useRef(0);
  const penguinXRef = useRef(0);
  const directionChangeTimerRef = useRef(0);
  const thoughtTimerRef = useRef(0);
  const obstacleTimerRef = useRef(0);
  const tapIdRef = useRef(0);
  const thoughtIdRef = useRef(0);
  const obstacleIdRef = useRef(0);
  const reactionIdRef = useRef(0);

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

    setTimeout(() => {
      setCurrentThought(prev => prev?.id === id ? null : prev);
    }, 3000);
  }, []);

  // Show reaction text
  const showReaction = useCallback((text: string, xPos: number) => {
    const id = reactionIdRef.current++;
    setReactions(prev => [...prev, { id, text, x: xPos }]);

    setTimeout(() => {
      setReactions(prev => prev.filter(r => r.id !== id));
    }, 1500);
  }, []);

  // Spawn a new obstacle
  const spawnObstacle = useCallback(() => {
    const type = OBSTACLE_TYPES[Math.floor(Math.random() * OBSTACLE_TYPES.length)];
    const side = Math.random() > 0.5 ? "left" : "right";
    const id = obstacleIdRef.current++;

    const obstacle: Obstacle = {
      id,
      type,
      x: side === "left" ? -150 : window.innerWidth + 150,
      y: 30 + Math.random() * 40, // percentage from bottom
      side,
      speed: 40 + Math.random() * 30, // pixels per second
      passed: false,
    };

    setObstacles(prev => [...prev, obstacle]);
  }, []);

  // Handle tap - penguin sighs and keeps walking
  const handleTap = useCallback((e: React.TouchEvent | React.MouseEvent) => {
    const clientX = 'touches' in e ? e.touches[0].clientX : e.clientX;
    const clientY = 'touches' in e ? e.touches[0].clientY : e.clientY;

    const id = tapIdRef.current++;
    setTapFeedbacks(prev => [...prev, { id, x: clientX, y: clientY }]);

    setTimeout(() => {
      setTapFeedbacks(prev => prev.filter(t => t.id !== id));
    }, 600);

    setIsSighing(true);
    const sigh = SIGH_TEXTS[Math.floor(Math.random() * SIGH_TEXTS.length)];
    setSighText(sigh);

    setTimeout(() => {
      setIsSighing(false);
      setSighText(null);
    }, 800);

    if (Math.random() > 0.6) {
      showThought();
    }
  }, [showThought]);

  // Prevent default touch behavior
  useEffect(() => {
    const preventScroll = (e: TouchEvent) => {
      e.preventDefault();
    };

    document.addEventListener('touchmove', preventScroll, { passive: false });
    return () => document.removeEventListener('touchmove', preventScroll);
  }, []);

  // Main game loop
  useAnimationFrame((time) => {
    const deltaTime = lastTimeRef.current ? (time - lastTimeRef.current) / 1000 : 0;
    lastTimeRef.current = time;

    if (deltaTime > 0.1) return;

    // Slow distance increment
    const distanceIncrement = deltaTime * 0.15;
    const newDistance = distanceRef.current + distanceIncrement;
    distanceRef.current = newDistance;
    setDistance(newDistance);

    // Apply drift based on direction
    let driftAmount = 0;
    if (direction === "left") driftAmount = -0.3;
    if (direction === "right") driftAmount = 0.3;

    const driftEffect = driftAmount * deltaTime * 8;
    let newX = penguinXRef.current + driftEffect;
    newX = Math.max(-30, Math.min(30, newX));
    penguinXRef.current = newX;
    setPenguinX(newX);

    // Direction changes
    directionChangeTimerRef.current += deltaTime;
    if (directionChangeTimerRef.current > 4 + Math.random() * 6) {
      changeDirection();
      directionChangeTimerRef.current = 0;
    }

    // Random thoughts
    thoughtTimerRef.current += deltaTime;
    if (thoughtTimerRef.current > 8 + Math.random() * 12) {
      showThought();
      thoughtTimerRef.current = 0;
    }

    // Spawn obstacles
    obstacleTimerRef.current += deltaTime;
    if (obstacleTimerRef.current > 3 + Math.random() * 4) {
      spawnObstacle();
      obstacleTimerRef.current = 0;
    }

    // Update obstacles
    setObstacles(prev => {
      const screenCenter = typeof window !== 'undefined' ? window.innerWidth / 2 : 500;
      const penguinScreenX = screenCenter + penguinXRef.current * 3;

      return prev.map(obs => {
        let newObsX = obs.x;
        if (obs.side === "left") {
          newObsX += obs.speed * deltaTime;
        } else {
          newObsX -= obs.speed * deltaTime;
        }

        // Check if obstacle passes through penguin area
        const passingThrough = Math.abs(newObsX - penguinScreenX) < 80;

        if (passingThrough && !obs.passed) {
          // 30% chance to dodge, 70% chance to walk through
          const willDodge = Math.random() > 0.7;

          if (willDodge) {
            // Annoyed dodge
            setIsDodging(true);
            const dodgeDir = obs.side === "left" ? 8 : -8;
            penguinXRef.current = Math.max(-30, Math.min(30, penguinXRef.current + dodgeDir));
            setPenguinX(penguinXRef.current);

            const reaction = DODGE_REACTIONS[Math.floor(Math.random() * DODGE_REACTIONS.length)];
            showReaction(reaction, penguinScreenX);

            setTimeout(() => setIsDodging(false), 500);
          } else {
            // Walk through unbothered
            const reaction = OBSTACLE_REACTIONS[Math.floor(Math.random() * OBSTACLE_REACTIONS.length)];
            showReaction(reaction, penguinScreenX);
          }

          setObstaclesPassed(p => p + 1);

          // Sometimes trigger a thought when obstacle passes
          if (Math.random() > 0.6) {
            setTimeout(() => showThought(), 500);
          }

          return { ...obs, x: newObsX, passed: true };
        }

        return { ...obs, x: newObsX };
      }).filter(obs => {
        // Remove obstacles that have gone off screen
        if (obs.side === "left" && obs.x > (typeof window !== 'undefined' ? window.innerWidth + 200 : 1200)) return false;
        if (obs.side === "right" && obs.x < -200) return false;
        return true;
      });
    });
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
      {/* Existential overlay */}
      <div className="absolute inset-0 z-10 existential-overlay pointer-events-none" />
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
          style={{ left: tap.x - 32, top: tap.y - 32 }}
        />
      ))}

      {/* OBSTACLES - Life's struggles floating across */}
      <AnimatePresence>
        {obstacles.map(obs => (
          <motion.div
            key={obs.id}
            initial={{ opacity: 0, scale: 0.5 }}
            animate={{
              opacity: obs.passed ? 0.3 : 0.7,
              scale: obs.passed ? 0.8 : 1,
              y: [0, -5, 0, 5, 0]
            }}
            exit={{ opacity: 0, scale: 0.5 }}
            transition={{
              opacity: { duration: 0.3 },
              y: { duration: 2, repeat: Infinity, ease: "easeInOut" }
            }}
            className="absolute z-15 pointer-events-none"
            style={{
              left: obs.x,
              bottom: `${obs.y}%`,
              transform: 'translateX(-50%)'
            }}
          >
            <div className={`
              flex flex-col items-center gap-1 px-3 py-2 rounded-lg
              ${obs.type.ironic ? 'bg-gray-700/40 border border-dashed border-gray-500/30' : 'bg-gray-800/50 border border-gray-600/30'}
              ${obs.type.size === 'large' ? 'scale-110' : obs.type.size === 'small' ? 'scale-90' : ''}
              ${obs.passed ? 'line-through opacity-50' : ''}
            `}>
              <span className="text-lg md:text-xl">{obs.type.emoji}</span>
              <span className={`
                text-[10px] md:text-xs font-mono tracking-wider
                ${obs.type.ironic ? 'text-gray-400 italic' : 'text-gray-300'}
              `}>
                {obs.type.text}
              </span>
              {obs.type.ironic && (
                <span className="text-[8px] text-gray-500">(lol)</span>
              )}
            </div>
          </motion.div>
        ))}
      </AnimatePresence>

      {/* Reaction texts floating up */}
      <AnimatePresence>
        {reactions.map(reaction => (
          <motion.div
            key={reaction.id}
            initial={{ opacity: 0, y: 0 }}
            animate={{ opacity: 1, y: -30 }}
            exit={{ opacity: 0, y: -50 }}
            transition={{ duration: 1 }}
            className="absolute z-30 pointer-events-none"
            style={{
              left: reaction.x,
              bottom: '25%',
              transform: 'translateX(-50%)'
            }}
          >
            <span className="text-xs font-mono text-gray-400 italic whitespace-nowrap">
              {reaction.text}
            </span>
          </motion.div>
        ))}
      </AnimatePresence>

      {/* THE PENGUIN */}
      <div className="absolute inset-0 z-20 pointer-events-none">
        <motion.div
          className="absolute left-1/2 -translate-x-1/2 bottom-[15%]"
          animate={{
            x: penguinX * 3,
            rotate: isDodging ? (penguinX > 0 ? 5 : -5) : 0,
          }}
          transition={{
            x: { type: "spring", stiffness: 50, damping: 20 },
            rotate: { duration: 0.2 },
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
              style={{ filter: "grayscale(100%) brightness(0.4) contrast(1.2)" }}
            />
          </motion.div>

          {/* Sigh text */}
          <AnimatePresence>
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
          </AnimatePresence>

          {/* Thought bubble */}
          <AnimatePresence>
            {currentThought && (
              <motion.div
                key={currentThought.id}
                initial={{ opacity: 0, y: 10, scale: 0.8 }}
                animate={{ opacity: 1, y: 0, scale: 1 }}
                exit={{ opacity: 0, y: -5, scale: 0.95 }}
                transition={{ duration: 0.3 }}
                className="absolute -top-24 left-1/2 -translate-x-1/2"
              >
                <div className="relative bg-gray-800/90 text-gray-400 px-4 py-2 rounded-lg text-xs md:text-sm font-mono max-w-[220px] text-center border border-gray-700/50">
                  {currentThought.text}
                  <div className="absolute -bottom-2 left-1/2 -translate-x-1/2 w-0 h-0 border-l-[6px] border-r-[6px] border-t-[8px] border-l-transparent border-r-transparent border-t-gray-800/90" />
                </div>
              </motion.div>
            )}
          </AnimatePresence>
        </motion.div>
      </div>

      {/* HUD - Apathetic stats */}
      <div className="fixed top-6 left-6 z-40 font-mono text-gray-500">
        <div className="apathetic-counter">
          <div className="text-[10px] tracking-widest opacity-50">DISTANCE (NOT THAT IT MATTERS)</div>
          <div className="text-2xl md:text-3xl font-bold tracking-wider">
            {distance.toFixed(2)} <span className="text-xs opacity-50">m</span>
          </div>
        </div>
        <div className="mt-3 text-[10px] tracking-widest opacity-40">
          LIFE OBSTACLES IGNORED: {obstaclesPassed}
        </div>
      </div>

      {/* Direction indicator */}
      <div className="fixed top-6 right-6 z-40 font-mono text-gray-600 text-xs tracking-widest text-right">
        <div className="opacity-50">HEADING</div>
        <div className="text-sm">
          {direction === "left" && "← nowhere"}
          {direction === "center" && "forward-ish"}
          {direction === "right" && "→ nowhere"}
        </div>
      </div>

      {/* Mobile tap hint */}
      <div className="fixed bottom-8 left-1/2 -translate-x-1/2 z-40 text-gray-600 text-xs font-mono tracking-widest text-center">
        <div className="opacity-40">TAP TO SIGH</div>
        <div className="opacity-30 text-[10px]">(it won't change anything)</div>
      </div>

      {/* Existential quote */}
      <div className="fixed bottom-4 left-4 right-4 z-30 text-center">
        <p className="text-gray-600/40 text-[10px] font-mono tracking-widest">
          "OBSTACLES COME AND GO. THE PENGUIN REMAINS INDIFFERENT."
        </p>
      </div>
    </div>
  );
}
