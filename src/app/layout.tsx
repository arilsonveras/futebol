import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Futebol da Polícia Penal",
  description: "Cadastro de atletas, jogos e equipes."
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="pt-BR"><body>{children}</body></html>;
}