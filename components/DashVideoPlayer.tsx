"use client";

import { useEffect, useRef } from "react";

interface DashVideoPlayerProps {
    src: string;
    className?: string;
    autoPlay?: boolean;
    muted?: boolean;
    loop?: boolean;
}

export default function DashVideoPlayer({
    src,
    className,
    autoPlay = true,
    muted = true,
    loop = true,
}: DashVideoPlayerProps) {
    const videoRef = useRef<HTMLVideoElement>(null);
    const playerRef = useRef<any>(null);

    useEffect(() => {
        if (!src) return;

        const initPlayer = async () => {
            if (typeof window === "undefined") return;

            const dashjs = (await import("dashjs"));
            const video = videoRef.current;
            if (!video) return;

            // Initialize Dash.js
            const player = dashjs.MediaPlayer().create();
            player.initialize(video, src, autoPlay);
            playerRef.current = player;
        };

        initPlayer();

        return () => {
            if (playerRef.current) {
                playerRef.current.destroy();
                playerRef.current = null;
            }
        };
    }, [src, autoPlay]);

    return (
        <video
            ref={videoRef}
            className={className}
            muted={muted}
            loop={loop}
            playsInline
        />
    );
}
