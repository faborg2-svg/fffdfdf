import hero from "./assets/hero.jpg";
import cosmetics from "./assets/cosmetics.jpg";
import players from "./assets/players.jpg";
import { LAUNCHER_ZIP_BASE64 } from "./launcherZip";

function downloadLauncher() {
  const bytes = Uint8Array.from(atob(LAUNCHER_ZIP_BASE64), (c) => c.charCodeAt(0));
  const url = URL.createObjectURL(new Blob([bytes], { type: "application/zip" }));
  const link = document.createElement("a");
  link.href = url;
  link.download = "Kaname-Strike-v8.zip";
  link.click();
  setTimeout(() => URL.revokeObjectURL(url), 5000);
}

const steps = [
  ["ZIP entpacken", "Rechtsklick auf die Datei, dann „Alle extrahieren“. Nicht direkt in der ZIP starten."],
  ["START-HIER.bat doppelklicken", "Beim allerersten Mal lädt das Fenster etwa 130 MB. Danach öffnet sich der Launcher."],
  ["Auf „Installieren“ klicken", "Minecraft 1.8.9, Java 8, Forge und die Mods kommen automatisch."],
  ["Anmelden und spielen", "Mit Microsoft oder offline. Minecraft startet direkt aus Kaname Strike."],
];

const problems = [
  ["Windows zeigt „Der Computer wurde durch Windows geschützt“", "Der Launcher ist nicht signiert, deshalb kennt Windows ihn nicht. Klicke auf „Weitere Informationen“ und dann auf „Trotzdem ausführen“."],
  ["Der Offline-Modus ist gesperrt", "Melde dich einmal mit einem Konto an, das Minecraft: Java Edition besitzt. Danach geht offline auch ohne Internet."],
  ["Ich sehe meine Freunde nicht", "Alle brauchen dieselbe Version. Ladet den Launcher neu herunter und startet Minecraft danach neu."],
  ["Ein Cosmetic ist gesperrt", "Besondere Cosmetics gehören zum Premium-Rang. Den vergibt nur der Owner."],
  ["Minecraft stürzt ab", "Der Launcher zeigt danach einen Knopf für den Absturzbericht. Schalte zuletzt hinzugefügte Mods wieder aus."],
  ["Im schwarzen Fenster steht ein Fehler", "Dort steht, welche Datei fehlt. Lade die ZIP neu und entpacke sie in einen leeren Ordner. Das Fenster bleibt offen. Mach einen Screenshot davon, daran lässt sich die Ursache erkennen."],
];

export default function App() {
  return (
    <main>
      <section
        className="flex min-h-[86vh] items-center bg-cover bg-[position:72%_center] px-6 py-16 sm:px-12 lg:px-20"
        style={{ backgroundImage: `linear-gradient(90deg, rgba(11,16,28,.88), rgba(11,16,28,.25) 70%), url(${hero})` }}
      >
        <div className="max-w-xl">
          <h1 className="text-8xl leading-[0.82] sm:text-[9.5rem]">
            KANAME
            <span className="block pl-[0.21em] text-red">STRIKE</span>
          </h1>
          <p className="mt-8 max-w-md text-lg">
            Dein eigener Launcher für Minecraft 1.8.9. Mit 36 Capes, 36 Wings, Hüten, Auren, Motion Blur und einem Global Chat. Auf Deutsch und Englisch.
          </p>
          <button
            type="button"
            onClick={downloadLauncher}
            className="mt-8 cursor-pointer cut bg-red px-12 py-4 text-xl font-semibold text-white hover:bg-[#dd4052]"
          >
            Launcher für Windows laden
          </button>
          <p className="mt-4 text-soft">Für Windows 10 und 11. Du brauchst Minecraft: Java Edition.</p>
        </div>
      </section>

      <section className="mx-auto grid max-w-6xl gap-8 px-6 pt-16 sm:px-12 md:grid-cols-2">
        <figure>
          <img src={players} alt="Zwei Spieler mit Kronen-Zeichen neben dem Namen, einer mit Drachenflügeln und Bannkreis" className="w-full" />
          <figcaption className="mt-3 text-soft">Die Krone neben dem Namen zeigt, wer auch mit Kaname Strike spielt.</figcaption>
        </figure>
        <figure>
          <img src={cosmetics} alt="Kaname-Menü mit Anime-Capes und Vorschau der Figur" className="w-full" />
          <figcaption className="mt-3 text-soft">Die rechte Umschalttaste öffnet im Spiel das Menü für Mods, Cosmetics, Chat und Design.</figcaption>
        </figure>
      </section>

      <section className="mx-auto grid max-w-5xl gap-x-16 gap-y-12 px-6 py-16 sm:px-12 lg:grid-cols-[3fr_2fr]">
        <div>
          <h2 className="text-5xl">So startest du</h2>
          <ol className="mt-6 list-decimal space-y-5 pl-6 marker:font-semibold">
            {steps.map(([title, text]) => (
              <li key={title} className="pl-2">
                <h3 className="font-semibold">{title}</h3>
                <p className="mt-1 text-soft">{text}</p>
              </li>
            ))}
          </ol>
        </div>
        <div>
          <h2 className="text-5xl">Falls etwas hakt</h2>
          <div className="mt-4">
            {problems.map(([title, text]) => (
              <details key={title} className="border-b border-line py-4">
                <summary className="cursor-pointer font-semibold">{title}</summary>
                <p className="mt-2 text-soft">{text}</p>
              </details>
            ))}
          </div>
        </div>
      </section>
    </main>
  );
}
