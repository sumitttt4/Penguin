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

// Philosophical quotes when hitting obstacles
const OBSTACLE_PHILOSOPHY = [
  "Ah yes, another metaphor for life",
  "Naturally.",
  "Of course. Why not.",
  "This was inevitable",
  "Sisyphus would understand",
  "Add it to the list",
  "Expected nothing, still disappointed",
  "The universe is consistent, at least",
  "Another day, another obstacle",
  "Life finds a way... to be difficult",
  "Peak existence right here",
  "Camus was right",
];

// Sigh sounds
const SIGH_TEXTS = [
  "*sigh*",
  "*heavy sigh*",
  "*exhales meaninglessly*",
  "*breathes out slowly*",
  "...",
  "*dejected sigh*",
];

// Absurdist obstacles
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

// Collectible types
const COLLECTIBLE_TYPES = [
  { type: "coffee", emoji: "☕", text: "COFFEE", dreadReduction: 15, message: "*caffeine hits*... briefly helpful" },
  { type: "coffee", emoji: "☕", text: "COFFEE", dreadReduction: 15, message: "Ah yes, the corporate fuel" },
  { type: "fish", emoji: "🐟", text: "FISH", dreadReduction: 20, message: "*eats fish*... still empty inside" },
  { type: "fish", emoji: "🐟", text: "FISH", dreadReduction: 20, message: "Comfort food. Emphasis on comfort." },
  { type: "therapy", emoji: "🧊", text: "THERAPY ICE", dreadReduction: 35, message: "A moment of clarity... fleeting" },
  { type: "therapy", emoji: "🧊", text: "THERAPY ICE", dreadReduction: 35, message: "*processes emotions*... for now" },
  { type: "nap", emoji: "💤", text: "MICRO NAP", dreadReduction: 25, message: "2 seconds of peace" },
  { type: "meme", emoji: "📱", text: "RELATABLE MEME", dreadReduction: 10, message: "Others suffer too. Oddly comforting." },
];

// Breakdown quotes
const BREAKDOWN_QUOTES = [
  "I need to stop and question everything.",
  "Why am I doing this again?",
  "The weight of existence is... heavy.",
  "Is this all there is?",
  "I've forgotten what I'm walking toward.",
  "Maybe stopping is the answer.",
];

// Milestone definitions (distance in meters, converted to km for display)
const MILESTONES = [
  { distance: 10, message: "10m down. 60m of regret to go.", subtext: "*pauses to question life choices*" },
  { distance: 25, message: "Halfway through the first half. Still don't know why.", subtext: "*stares into the void*" },
  { distance: 35, message: "Remember when I had hopes? Me neither.", subtext: "*existential shrug*" },
  { distance: 50, message: "70% complete. 100% questioning life choices.", subtext: "*contemplates turning back*" },
  { distance: 69, message: "Nice. Still meaningless.", subtext: "*reluctant chuckle*" },
  { distance: 70, message: "You made it. Was it worth it? ...Probably not.", subtext: "*hollow victory*" },
];

// Ambient nihilist thoughts for corner display
const AMBIENT_THOUGHTS = [
  "the wind doesn't care either",
  "ice is just frozen regret",
  "every step is a choice. a bad one.",
  "the mountain judges silently",
  "penguins can't fly. metaphor.",
  "70m is arbitrary. like everything.",
  "cold outside. colder inside.",
  "the horizon: always retreating",
  "footprints fade. so do dreams.",
  "fish would be nice. fish won't help.",
  "walking: the illusion of progress",
  "destination unknown. mood: same.",
  "the void walks with me",
  "optimism froze 30m ago",
  "silence speaks volumes here",
];

// Reactions
const OBSTACLE_REACTIONS = [
  "*unbothered*",
  "*doesn't notice*",
  "*keeps walking*",
  "*whatever*",
  "*seen worse*",
  "*not today*",
  "*meh*",
  "*barely registers*",
  "*numb to it*",
];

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

interface Collectible {
  id: number;
  type: typeof COLLECTIBLE_TYPES[number];
  x: number;
  y: number;
  collected: boolean;
}

interface Reaction {
  id: number;
  text: string;
  x: number;
}

interface PhilosophyQuote {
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
  const [obstacles, setObstacles] = useState<Obstacle[]>([]);
  const [collectibles, setCollectibles] = useState<Collectible[]>([]);
  const [reactions, setReactions] = useState<Reaction[]>([]);
  const [isDodging, setIsDodging] = useState(false);
  const [obstaclesPassed, setObstaclesPassed] = useState(0);

  // Existential Dread system
  const [dread, setDread] = useState(0); // 0-100
  const [isBreakdown, setIsBreakdown] = useState(false);
  const [breakdownQuote, setBreakdownQuote] = useState("");
  const [philosophyQuote, setPhilosophyQuote] = useState<PhilosophyQuote | null>(null);
  const [collectMessage, setCollectMessage] = useState<string | null>(null);
  const [breaksTaken, setBreaksTaken] = useState(0);
  const [keptGoingCount, setKeptGoingCount] = useState(0);

  // Milestone system
  const [milestonesReached, setMilestonesReached] = useState<number[]>([]);
  const [currentMilestone, setCurrentMilestone] = useState<typeof MILESTONES[number] | null>(null);
  const [isPaused, setIsPaused] = useState(false);
  const [ambientThought, setAmbientThought] = useState(AMBIENT_THOUGHTS[0]);
  const [gameComplete, setGameComplete] = useState(false);

  // Refs
  const distanceRef = useRef(0);
  const lastTimeRef = useRef(0);
  const penguinXRef = useRef(0);
  const dreadRef = useRef(0);
  const directionChangeTimerRef = useRef(0);
  const thoughtTimerRef = useRef(0);
  const obstacleTimerRef = useRef(0);
  const collectibleTimerRef = useRef(0);
  const tapIdRef = useRef(0);
  const thoughtIdRef = useRef(0);
  const obstacleIdRef = useRef(0);
  const collectibleIdRef = useRef(0);
  const reactionIdRef = useRef(0);
  const philosophyIdRef = useRef(0);
  const ambientThoughtTimerRef = useRef(0);
  const lastMilestoneCheckRef = useRef(0);

  // Calculate slouch based on dread (more dread = more slouched)
  const slouchAmount = 0.95 - (dread / 100) * 0.1; // 0.95 to 0.85
  const brightnessAmount = 0.4 - (dread / 100) * 0.15; // gets darker with dread

  // Random direction change
  const changeDirection = useCallback(() => {
    const directions: ("left" | "center" | "right")[] = ["left", "center", "right"];
    const newDirection = directions[Math.floor(Math.random() * directions.length)];
    setDirection(newDirection);
  }, []);

  // Show existential thought
  const showThought = useCallback(() => {
    const thought = EXISTENTIAL_THOUGHTS[Math.floor(Math.random() * EXISTENTIAL_THOUGHTS.length)];
    const id = thoughtIdRef.current++;
    setCurrentThought({ id, text: thought });
    setTimeout(() => {
      setCurrentThought(prev => prev?.id === id ? null : prev);
    }, 3000);
  }, []);

  // Show philosophy quote (when hitting obstacles)
  const showPhilosophy = useCallback(() => {
    const quote = OBSTACLE_PHILOSOPHY[Math.floor(Math.random() * OBSTACLE_PHILOSOPHY.length)];
    const id = philosophyIdRef.current++;
    setPhilosophyQuote({ id, text: quote });
    setTimeout(() => {
      setPhilosophyQuote(prev => prev?.id === id ? null : prev);
    }, 2500);
  }, []);

  // Show reaction text
  const showReaction = useCallback((text: string, xPos: number) => {
    const id = reactionIdRef.current++;
    setReactions(prev => [...prev, { id, text, x: xPos }]);
    setTimeout(() => {
      setReactions(prev => prev.filter(r => r.id !== id));
    }, 1500);
  }, []);

  // Spawn obstacle
  const spawnObstacle = useCallback(() => {
    const type = OBSTACLE_TYPES[Math.floor(Math.random() * OBSTACLE_TYPES.length)];
    const side = Math.random() > 0.5 ? "left" : "right";
    const id = obstacleIdRef.current++;
    const obstacle: Obstacle = {
      id,
      type,
      x: side === "left" ? -150 : window.innerWidth + 150,
      y: 30 + Math.random() * 40,
      side,
      speed: 40 + Math.random() * 30,
      passed: false,
    };
    setObstacles(prev => [...prev, obstacle]);
  }, []);

  // Spawn collectible
  const spawnCollectible = useCallback(() => {
    const type = COLLECTIBLE_TYPES[Math.floor(Math.random() * COLLECTIBLE_TYPES.length)];
    const side = Math.random() > 0.5 ? "left" : "right";
    const id = collectibleIdRef.current++;
    const collectible: Collectible = {
      id,
      type,
      x: side === "left" ? -100 : window.innerWidth + 100,
      y: 25 + Math.random() * 35,
      collected: false,
    };
    setCollectibles(prev => [...prev, collectible]);
  }, []);

  // Handle tap
  const handleTap = useCallback((e: React.TouchEvent | React.MouseEvent) => {
    if (isBreakdown) return;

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
  }, [showThought, isBreakdown]);

  // Handle breakdown choices
  const handleKeepGoing = useCallback(() => {
    setIsBreakdown(false);
    setDread(60); // Reduced but not gone
    dreadRef.current = 60;
    setKeptGoingCount(prev => prev + 1);
    showThought();
  }, [showThought]);

  const handleTakeBreak = useCallback(() => {
    setIsBreakdown(false);
    setDread(30); // More recovery
    dreadRef.current = 30;
    setBreaksTaken(prev => prev + 1);
    setCollectMessage("*took a moment*... marginally better");
    setTimeout(() => setCollectMessage(null), 2000);
  }, []);

  // Prevent scrolling
  useEffect(() => {
    const preventScroll = (e: TouchEvent) => {
      e.preventDefault();
    };
    document.addEventListener('touchmove', preventScroll, { passive: false });
    return () => document.removeEventListener('touchmove', preventScroll);
  }, []);

  // Trigger milestone
  const triggerMilestone = useCallback((milestone: typeof MILESTONES[number]) => {
    setCurrentMilestone(milestone);
    setIsPaused(true);
    setIsSighing(true);
    setSighText("*stops walking*");

    // Auto-dismiss after showing
    setTimeout(() => {
      setSighText("*heavy sigh*");
    }, 1000);

    setTimeout(() => {
      setSighText("*continues anyway*");
    }, 2500);

    setTimeout(() => {
      setIsSighing(false);
      setSighText(null);
    }, 3500);
  }, []);

  // Continue after milestone
  const handleContinueMilestone = useCallback(() => {
    setCurrentMilestone(null);
    setIsPaused(false);

    // Check if game complete
    if (currentMilestone?.distance === 70) {
      setGameComplete(true);
    }
  }, [currentMilestone]);

  // Main game loop
  useAnimationFrame((time) => {
    if (isBreakdown || isPaused || gameComplete) return;

    const deltaTime = lastTimeRef.current ? (time - lastTimeRef.current) / 1000 : 0;
    lastTimeRef.current = time;
    if (deltaTime > 0.1) return;

    // Distance increment
    const distanceIncrement = deltaTime * 0.15;
    const newDistance = distanceRef.current + distanceIncrement;
    distanceRef.current = newDistance;
    setDistance(newDistance);

    // Check milestones
    for (const milestone of MILESTONES) {
      if (newDistance >= milestone.distance && !milestonesReached.includes(milestone.distance)) {
        setMilestonesReached(prev => [...prev, milestone.distance]);
        triggerMilestone(milestone);
        return; // Pause for milestone
      }
    }

    // Rotate ambient thoughts
    ambientThoughtTimerRef.current += deltaTime;
    if (ambientThoughtTimerRef.current > 12) {
      const newThought = AMBIENT_THOUGHTS[Math.floor(Math.random() * AMBIENT_THOUGHTS.length)];
      setAmbientThought(newThought);
      ambientThoughtTimerRef.current = 0;
    }

    // DREAD INCREASES as penguin walks (life is exhausting)
    const dreadIncrement = deltaTime * 2; // Fills up over ~50 seconds
    const newDread = Math.min(100, dreadRef.current + dreadIncrement);
    dreadRef.current = newDread;
    setDread(newDread);

    // Check for breakdown
    if (newDread >= 100) {
      setIsBreakdown(true);
      const quote = BREAKDOWN_QUOTES[Math.floor(Math.random() * BREAKDOWN_QUOTES.length)];
      setBreakdownQuote(quote);
      return;
    }

    // Direction drift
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

    // Random thoughts (more frequent at high dread)
    thoughtTimerRef.current += deltaTime;
    const thoughtThreshold = 8 - (dreadRef.current / 100) * 4; // 8s to 4s
    if (thoughtTimerRef.current > thoughtThreshold + Math.random() * 8) {
      showThought();
      thoughtTimerRef.current = 0;
    }

    // Spawn obstacles
    obstacleTimerRef.current += deltaTime;
    if (obstacleTimerRef.current > 3 + Math.random() * 4) {
      spawnObstacle();
      obstacleTimerRef.current = 0;
    }

    // Spawn collectibles (less frequent)
    collectibleTimerRef.current += deltaTime;
    if (collectibleTimerRef.current > 8 + Math.random() * 7) {
      spawnCollectible();
      collectibleTimerRef.current = 0;
    }

    const screenCenter = typeof window !== 'undefined' ? window.innerWidth / 2 : 500;
    const penguinScreenX = screenCenter + penguinXRef.current * 3;

    // Update obstacles
    setObstacles(prev => {
      return prev.map(obs => {
        let newObsX = obs.x;
        if (obs.side === "left") {
          newObsX += obs.speed * deltaTime;
        } else {
          newObsX -= obs.speed * deltaTime;
        }

        const passingThrough = Math.abs(newObsX - penguinScreenX) < 80;

        if (passingThrough && !obs.passed) {
          const willDodge = Math.random() > 0.7;

          if (willDodge) {
            setIsDodging(true);
            const dodgeDir = obs.side === "left" ? 8 : -8;
            penguinXRef.current = Math.max(-30, Math.min(30, penguinXRef.current + dodgeDir));
            setPenguinX(penguinXRef.current);
            const reaction = DODGE_REACTIONS[Math.floor(Math.random() * DODGE_REACTIONS.length)];
            showReaction(reaction, penguinScreenX);
            setTimeout(() => setIsDodging(false), 500);
          } else {
            const reaction = OBSTACLE_REACTIONS[Math.floor(Math.random() * OBSTACLE_REACTIONS.length)];
            showReaction(reaction, penguinScreenX);
          }

          // Add dread when hitting obstacles
          const dreadIncrease = obs.type.size === "large" ? 8 : obs.type.size === "medium" ? 5 : 3;
          dreadRef.current = Math.min(100, dreadRef.current + dreadIncrease);
          setDread(dreadRef.current);

          // Show philosophy quote
          if (Math.random() > 0.5) {
            showPhilosophy();
          }

          setObstaclesPassed(p => p + 1);

          if (Math.random() > 0.6) {
            setTimeout(() => showThought(), 500);
          }

          return { ...obs, x: newObsX, passed: true };
        }

        return { ...obs, x: newObsX };
      }).filter(obs => {
        if (obs.side === "left" && obs.x > (typeof window !== 'undefined' ? window.innerWidth + 200 : 1200)) return false;
        if (obs.side === "right" && obs.x < -200) return false;
        return true;
      });
    });

    // Update collectibles
    setCollectibles(prev => {
      return prev.map(col => {
        let newColX = col.x;
        // Collectibles drift slowly toward center
        if (col.x < screenCenter) {
          newColX += 50 * deltaTime;
        } else {
          newColX -= 50 * deltaTime;
        }

        const nearPenguin = Math.abs(newColX - penguinScreenX) < 60;

        if (nearPenguin && !col.collected) {
          // Collect it!
          dreadRef.current = Math.max(0, dreadRef.current - col.type.dreadReduction);
          setDread(dreadRef.current);
          setCollectMessage(col.type.message);
          setTimeout(() => setCollectMessage(null), 2500);

          return { ...col, x: newColX, collected: true };
        }

        return { ...col, x: newColX };
      }).filter(col => {
        if (col.collected) return false;
        if (col.x > window.innerWidth + 150 || col.x < -150) return false;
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
      {/* Overlays */}
      <div className="absolute inset-0 z-10 existential-overlay pointer-events-none" />
      <div className="absolute inset-0 z-10 vignette pointer-events-none" />
      <div
        className="absolute inset-0 z-10 pointer-events-none fog-layer opacity-20"
        style={{
          background: "linear-gradient(90deg, transparent 0%, rgba(50,50,60,0.3) 50%, transparent 100%)"
        }}
      />

      {/* Dread overlay - gets redder as dread increases */}
      <div
        className="absolute inset-0 z-10 pointer-events-none transition-opacity duration-1000"
        style={{
          background: `radial-gradient(circle, transparent 30%, rgba(80, 20, 20, ${dread / 200}) 100%)`,
        }}
      />

      {/* Tap feedback */}
      {tapFeedbacks.map(tap => (
        <div
          key={tap.id}
          className="absolute z-50 w-16 h-16 rounded-full border-2 border-gray-400/50 tap-feedback pointer-events-none"
          style={{ left: tap.x - 32, top: tap.y - 32 }}
        />
      ))}

      {/* COLLECTIBLES */}
      <AnimatePresence>
        {collectibles.map(col => (
          <motion.div
            key={col.id}
            initial={{ opacity: 0, scale: 0 }}
            animate={{
              opacity: 0.9,
              scale: [1, 1.1, 1],
              y: [0, -8, 0],
            }}
            exit={{ opacity: 0, scale: 1.5 }}
            transition={{
              scale: { duration: 1.5, repeat: Infinity },
              y: { duration: 2, repeat: Infinity, ease: "easeInOut" }
            }}
            className="absolute z-25 pointer-events-none"
            style={{
              left: col.x,
              bottom: `${col.y}%`,
              transform: 'translateX(-50%)'
            }}
          >
            <div className="flex flex-col items-center gap-1 px-3 py-2 rounded-full bg-gray-900/60 border border-gray-500/40 backdrop-blur-sm">
              <span className="text-2xl">{col.type.emoji}</span>
              <span className="text-[8px] font-mono text-gray-400 tracking-wider">{col.type.text}</span>
            </div>
          </motion.div>
        ))}
      </AnimatePresence>

      {/* OBSTACLES */}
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

      {/* Philosophy quote overlay */}
      <AnimatePresence>
        {philosophyQuote && (
          <motion.div
            key={philosophyQuote.id}
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -10 }}
            className="fixed top-1/3 left-1/2 -translate-x-1/2 z-40 pointer-events-none"
          >
            <div className="bg-black/70 text-gray-300 px-6 py-3 rounded-lg font-mono text-sm italic border border-gray-600/30">
              "{philosophyQuote.text}"
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Collect message */}
      <AnimatePresence>
        {collectMessage && (
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -10 }}
            className="fixed top-1/2 left-1/2 -translate-x-1/2 z-40 pointer-events-none"
          >
            <div className="bg-gray-800/80 text-green-400/80 px-4 py-2 rounded-lg font-mono text-xs border border-green-900/30">
              {collectMessage}
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Reactions */}
      <AnimatePresence>
        {reactions.map(reaction => (
          <motion.div
            key={reaction.id}
            initial={{ opacity: 0, y: 0 }}
            animate={{ opacity: 1, y: -30 }}
            exit={{ opacity: 0, y: -50 }}
            transition={{ duration: 1 }}
            className="absolute z-30 pointer-events-none"
            style={{ left: reaction.x, bottom: '25%', transform: 'translateX(-50%)' }}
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
          <motion.div
            className={`relative w-32 h-48 md:w-40 md:h-56 ${isSighing ? 'sigh-animation' : 'waddle-animation'}`}
            style={{
              transform: `scaleY(${slouchAmount})`,
              transformOrigin: 'bottom center'
            }}
          >
            <Image
              src="/assets/back.png"
              alt="Depressed Penguin"
              fill
              className="object-contain"
              style={{
                filter: `grayscale(100%) brightness(${brightnessAmount}) contrast(1.2)`
              }}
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

      {/* ============ EXISTENTIAL DREAD BAR ============ */}
      <div className="fixed top-20 left-6 z-40 w-48">
        <div className="flex items-center justify-between mb-1">
          <span className="text-[10px] font-mono text-gray-500 tracking-widest">EXISTENTIAL DREAD</span>
          <span className="text-[10px] font-mono text-gray-600">{Math.floor(dread)}%</span>
        </div>
        <div className="h-3 bg-gray-800/60 rounded-full overflow-hidden border border-gray-700/50">
          <motion.div
            className="h-full rounded-full"
            style={{
              width: `${dread}%`,
              background: dread > 80
                ? 'linear-gradient(90deg, #7f1d1d, #991b1b)'
                : dread > 50
                  ? 'linear-gradient(90deg, #78350f, #92400e)'
                  : 'linear-gradient(90deg, #374151, #4b5563)'
            }}
            transition={{ duration: 0.3 }}
          />
        </div>
        <div className="mt-1 text-[8px] font-mono text-gray-600 italic">
          {dread < 30 && "manageable... for now"}
          {dread >= 30 && dread < 50 && "the weight builds"}
          {dread >= 50 && dread < 70 && "everything feels heavy"}
          {dread >= 70 && dread < 90 && "approaching critical mass"}
          {dread >= 90 && "imminent breakdown"}
        </div>
      </div>

      {/* HUD */}
      <div className="fixed top-6 left-6 z-40 font-mono text-gray-500">
        <div className="apathetic-counter">
          <div className="text-[10px] tracking-widest opacity-50">DISTANCE (MEANINGLESS)</div>
          <div className="text-2xl md:text-3xl font-bold tracking-wider">
            {distance.toFixed(2)} <span className="text-xs opacity-50">m</span>
          </div>
        </div>
        <div className="mt-1 text-[10px] tracking-widest opacity-40">
          OBSTACLES IGNORED: {obstaclesPassed}
        </div>

        {/* Next milestone indicator */}
        <div className="mt-3 text-[9px] tracking-widest opacity-30">
          {(() => {
            const nextMilestone = MILESTONES.find(m => m.distance > distance);
            if (nextMilestone) {
              return `NEXT CHECKPOINT: ${nextMilestone.distance}m (${(nextMilestone.distance - distance).toFixed(1)}m away)`;
            }
            return "NO MORE CHECKPOINTS. JUST VOID.";
          })()}
        </div>
      </div>

      {/* Milestones reached display */}
      <div className="fixed top-44 left-6 z-40 font-mono">
        <div className="text-[8px] text-gray-600 tracking-widest mb-1 opacity-50">MILESTONES</div>
        <div className="flex gap-1">
          {MILESTONES.slice(0, -1).map((m) => (
            <div
              key={m.distance}
              className={`w-6 h-6 rounded flex items-center justify-center text-[8px] border ${
                milestonesReached.includes(m.distance)
                  ? 'bg-gray-700/50 border-gray-600 text-gray-400'
                  : 'bg-gray-800/30 border-gray-700/30 text-gray-600'
              }`}
              title={m.message}
            >
              {m.distance}
            </div>
          ))}
        </div>
      </div>

      {/* Stats */}
      <div className="fixed top-6 right-6 z-40 font-mono text-gray-600 text-xs tracking-widest text-right">
        <div className="opacity-50">HEADING</div>
        <div className="text-sm">
          {direction === "left" && "← nowhere"}
          {direction === "center" && "forward-ish"}
          {direction === "right" && "→ nowhere"}
        </div>
        <div className="mt-2 text-[10px] opacity-40">
          <div>BREAKS TAKEN: {breaksTaken}</div>
          <div>KEPT GOING: {keptGoingCount}</div>
        </div>
      </div>

      {/* Tap hint */}
      <div className="fixed bottom-8 left-1/2 -translate-x-1/2 z-40 text-gray-600 text-xs font-mono tracking-widest text-center">
        <div className="opacity-40">TAP TO SIGH</div>
        <div className="opacity-30 text-[10px]">(collect ☕🐟🧊 to reduce dread)</div>
      </div>

      {/* Ambient nihilist thought corner */}
      <div className="fixed bottom-20 right-4 z-30 max-w-[140px] text-right">
        <motion.p
          key={ambientThought}
          initial={{ opacity: 0, x: 10 }}
          animate={{ opacity: 0.4, x: 0 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 1 }}
          className="text-gray-500 text-[9px] font-mono italic leading-relaxed"
        >
          {ambientThought}
        </motion.p>
      </div>

      {/* Quote */}
      <div className="fixed bottom-4 left-4 right-4 z-30 text-center">
        <p className="text-gray-600/40 text-[10px] font-mono tracking-widest">
          "BURNOUT IS NOT A BADGE OF HONOR. BUT HERE WE ARE."
        </p>
      </div>

      {/* ============ MILESTONE MODAL ============ */}
      <AnimatePresence>
        {currentMilestone && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 z-[100] flex items-center justify-center bg-black/70 backdrop-blur-sm"
          >
            <motion.div
              initial={{ scale: 0.9, y: 30 }}
              animate={{ scale: 1, y: 0 }}
              exit={{ scale: 0.9, y: -20 }}
              className="bg-gray-900/95 border border-gray-700 rounded-xl p-8 max-w-md mx-4 text-center"
            >
              {/* Milestone badge */}
              <div className="inline-block px-4 py-1 bg-gray-800 rounded-full mb-4">
                <span className="text-[10px] font-mono text-gray-400 tracking-widest">
                  MILESTONE REACHED
                </span>
              </div>

              {/* Distance */}
              <div className="text-4xl font-mono text-gray-300 mb-2 tracking-wider">
                {currentMilestone.distance}m
              </div>

              {/* Main message */}
              <p className="text-gray-400 font-mono text-sm mb-2 leading-relaxed">
                "{currentMilestone.message}"
              </p>

              {/* Subtext */}
              <p className="text-gray-600 font-mono text-xs italic mb-6">
                {currentMilestone.subtext}
              </p>

              {/* Weather report (always gray) */}
              <div className="bg-gray-800/50 rounded-lg px-4 py-2 mb-6 inline-block">
                <span className="text-[10px] font-mono text-gray-500 tracking-wider">
                  WEATHER: <span className="text-gray-400">gray</span> · OUTLOOK: <span className="text-gray-400">also gray</span>
                </span>
              </div>

              {/* Continue button */}
              <button
                onClick={handleContinueMilestone}
                className="w-full py-3 px-6 bg-gray-800 hover:bg-gray-700 border border-gray-600 rounded-lg font-mono text-gray-300 text-sm tracking-wider transition-colors"
              >
                {currentMilestone.distance === 70 ? "ACCEPT THE VOID" : "CONTINUE WALKING"}
                <span className="block text-[10px] text-gray-500 mt-1">
                  {currentMilestone.distance === 70
                    ? "(what else is there?)"
                    : `(${70 - currentMilestone.distance}m of questionable decisions remain)`
                  }
                </span>
              </button>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* ============ GAME COMPLETE MODAL ============ */}
      <AnimatePresence>
        {gameComplete && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 z-[100] flex items-center justify-center bg-black/90"
          >
            <motion.div
              initial={{ scale: 0.8 }}
              animate={{ scale: 1 }}
              className="text-center max-w-md mx-4"
            >
              <div className="text-6xl mb-6">🐧</div>
              <h1 className="text-3xl font-mono text-gray-300 mb-4 tracking-wider">
                JOURNEY COMPLETE
              </h1>
              <p className="text-gray-500 font-mono text-sm mb-2">
                70 meters of existential wandering.
              </p>
              <p className="text-gray-600 font-mono text-xs mb-8 italic">
                You made it. The penguin is... still the same, honestly.
              </p>

              <div className="grid grid-cols-2 gap-4 mb-8 text-center">
                <div className="bg-gray-800/50 rounded-lg p-4">
                  <div className="text-2xl font-mono text-gray-400">{obstaclesPassed}</div>
                  <div className="text-[10px] text-gray-600 tracking-wider">OBSTACLES IGNORED</div>
                </div>
                <div className="bg-gray-800/50 rounded-lg p-4">
                  <div className="text-2xl font-mono text-gray-400">{breaksTaken + keptGoingCount}</div>
                  <div className="text-[10px] text-gray-600 tracking-wider">BREAKDOWNS SURVIVED</div>
                </div>
              </div>

              <p className="text-gray-700 font-mono text-[10px] mb-4">
                "In the end, the penguin walked. Not because it mattered, but because that's what penguins do."
              </p>

              <button
                onClick={() => window.location.reload()}
                className="px-8 py-3 bg-gray-800 hover:bg-gray-700 border border-gray-600 rounded-lg font-mono text-gray-400 text-sm tracking-wider transition-colors"
              >
                WALK AGAIN (WHY NOT)
              </button>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* ============ BREAKDOWN MODAL ============ */}
      <AnimatePresence>
        {isBreakdown && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 z-[100] flex items-center justify-center bg-black/80 backdrop-blur-sm"
          >
            <motion.div
              initial={{ scale: 0.9, y: 20 }}
              animate={{ scale: 1, y: 0 }}
              exit={{ scale: 0.9, y: 20 }}
              className="bg-gray-900 border border-gray-700 rounded-xl p-8 max-w-md mx-4 text-center"
            >
              <div className="text-4xl mb-4">🐧</div>
              <h2 className="text-xl font-mono text-gray-300 mb-2 tracking-wider">
                DREAD METER FULL
              </h2>
              <p className="text-gray-500 font-mono text-sm mb-6 italic">
                "{breakdownQuote}"
              </p>

              <div className="space-y-3">
                <button
                  onClick={handleKeepGoing}
                  className="w-full py-3 px-6 bg-gray-800 hover:bg-gray-700 border border-gray-600 rounded-lg font-mono text-gray-300 text-sm tracking-wider transition-colors"
                >
                  KEEP GOING ANYWAY
                  <span className="block text-[10px] text-gray-500 mt-1">
                    (reduce dread to 60%, gain existential resilience)
                  </span>
                </button>

                <button
                  onClick={handleTakeBreak}
                  className="w-full py-3 px-6 bg-gray-800/50 hover:bg-gray-700/50 border border-dashed border-gray-600 rounded-lg font-mono text-gray-400 text-sm tracking-wider transition-colors"
                >
                  TAKE A BREAK
                  <span className="block text-[10px] text-gray-500 mt-1">
                    (reduce dread to 30%, it's okay to rest)
                  </span>
                </button>
              </div>

              <p className="mt-6 text-[10px] text-gray-600 font-mono">
                Either choice is valid. The march continues regardless.
              </p>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
