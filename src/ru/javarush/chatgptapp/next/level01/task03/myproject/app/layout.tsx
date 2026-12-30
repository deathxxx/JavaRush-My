import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Simple Tabs Switcher",
  description: "Учебный проект: локальные вкладки без API и библиотек.",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body className="min-h-screen antialiased">{children}</body>
    </html>
  );
}