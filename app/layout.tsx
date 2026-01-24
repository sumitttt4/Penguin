import type { Metadata } from "next";
import { Geist_Mono } from "next/font/google";
import "./globals.css";

const geistMono = Geist_Mono({
  variable: "--font-geist-mono",
  subsets: ["latin"],
});

export const metadata: Metadata = {
  title: "But Why | A Penguin Walking Simulator",
  description: "A nihilist penguin walks. Not toward anything. Not away from anything. Based on the viral depressed penguin meme.",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en">
      <body
        className={`${geistMono.variable} font-mono antialiased bg-[#1a1a1a] text-gray-400 h-screen overflow-hidden`}
      >
        {children}
      </body>
    </html>
  );
}
