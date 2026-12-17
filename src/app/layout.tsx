import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Futebol da Polícia Penal",
  description: "Cadastro de atletas, jogos e equipes.",
  manifest: "/manifest.json",
  appleWebApp: { capable: true, statusBarStyle: "default", title: "Futebol PP" }
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="pt-BR"><body>{children}</body></html>;
}