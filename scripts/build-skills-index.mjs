#!/usr/bin/env node
// Gera .github/SKILLS_INDEX.md COMPACTO com todas as skills e playbooks encontrados.
//  - remove duplicatas (mesma skill em várias pastas): vale a primeira da ordem de prioridade
//  - índice em camadas: "Principais" (descrição curta, por categoria) + "Outras stacks" (só nomes)
//  - nada é escondido: tudo continua listado e pode ser aberto
// Uso:  node scripts/build-skills-index.mjs [--root <pasta>] [--extra <pasta>]... [--desc-max 130]
// Perfil opcional em .github/skills-profile.json:
//   { "other": ["regex de nomes a mandar p/ 'Outras stacks'"], "focus": ["regex de nomes que são sempre Principais"] }
import fs from "node:fs";
import path from "node:path";
import os from "node:os";

const args = process.argv.slice(2);
let root = process.cwd();
let descMax = 130;
const extra = [];
for (let i = 0; i < args.length; i++) {
  if (args[i] === "--root") root = path.resolve(args[++i]);
  else if (args[i] === "--extra") extra.push(path.resolve(args[++i]));
  else if (args[i] === "--desc-max") descMax = parseInt(args[++i], 10) || 130;
}
const home = os.homedir();
const norm = (p) => p.split(path.sep).join("/");

// Ordem = prioridade na deduplicação (projeto antes do usuário)
const skillRoots = [
  [".github/skills", "P1"], [".claude/skills", "P2"], [".agents/skills", "P3"], [".copilot/skills", "P4"], ["skills", "P5"], [".clinerules/skills", "P6"],
].map(([p, c]) => ({ dir: path.join(root, p), code: c }))
  .concat([
    { dir: path.join(home, ".claude", "skills"), code: "U1" },
    { dir: path.join(home, ".agents", "skills"), code: "U2" },
    { dir: path.join(home, ".copilot", "skills"), code: "U3" },
  ], extra.map((d, i) => ({ dir: d, code: "X" + (i + 1) })));
const playbookRoots = [[".github/agents", "A1"], [".claude/agents", "A2"], [".agents/agents", "A3"], [".clinerules/agents", "A4"]]
  .map(([p, c]) => ({ dir: path.join(root, p), code: c }))
  .concat([
    { dir: path.join(home, ".claude", "agents"), code: "UA1" },
    { dir: path.join(home, ".copilot", "agents"), code: "UA2" },
    { dir: path.join(home, ".agents", "agents"), code: "UA3" },
    { dir: path.join(process.env.APPDATA || path.join(home, ".config"), "Code", "User", "prompts"), code: "UA4" }, // agentes de perfil do VS Code
  ]);

// ---------- perfil / categorias ----------
let profile = { other: [], focus: [] };
try { profile = { ...profile, ...JSON.parse(fs.readFileSync(path.join(root, ".github", "skills-profile.json"), "utf8")) }; } catch {}
const rx = (arr) => arr.map((s) => new RegExp(s, "i"));
const userOther = rx(profile.other), userFocus = rx(profile.focus);

// Stacks/domínios que não são de um app Android/Kotlin (ajuste no skills-profile.json)
const OTHER = /^(django|laravel|rails|springboot|quarkus|golang|rust-|cpp-|perl-|java-|jpa|csharp|dotnet|fsharp|nestjs|nextjs|nuxt|vue|ui-to-vue|angular|python|pytorch|homelab|network-|cisco|netmiko|healthcare|hipaa|defi|evm|nodejs-keccak|kubernetes|docker|postgres|mysql|redis|clickhouse|prisma|bun-|vite|fastapi|mle|recsys|ml-adoption|llm-trading|tinystruct|uncloud|flox|accelerated|kotlin-ktor|kotlin-exposed|react-native|react-(patterns|performance|testing)|compose-multiplatform|generating-python|security-bounty|windows-desktop|write-swift|text-to-speech|terminal-opener|clickhouse|laravel)/i;
// Playbooks (revisores/resolvedores) de linguagens e domínios que o app Android/Kotlin não usa
const OTHER_PB = /^(go-|golang|php-|csharp|fsharp|swift-|cpp-|java-|rust-|python-|pytorch|django|fastapi|vue-|react-|typescript-|build-error-resolver|harmonyos|mle-|rag-|healthcare|homelab|network-|opensource|seo-|marketing|gan-|database-reviewer|chief-of-staff|conversation-analyzer|loop-operator|harness-optimizer|impeccable-)/i;
const CATS = [
  ["Android / Kotlin / Mobile", /^(android|kotlin|compose|dart|flutter|relogio|ble|health|gps|room|firebase)/i],
  ["Design / UI / Animação", /((?<!api-)(?<!codebase-)design|^ui-|animat|motion|a11y|accessib|brand|banner|impeccable|interfaces|layout|apple|slides|frontend|pick-ui|replica|emil|inherit-legacy)/i],
  ["Bugs / Testes / Qualidade / Segurança", /(debug|diagnos|^tdd|test|verification|review|audit|gate|guard|safety|security|regression|canary|click-path|e2e|qa|quality|comply|triage|error-handling|git-guardrails|hookify)/i],
  ["Planejamento / Processo / Entrega", /(plan|brainstorm|spec|ticket|grill|handoff|implement|execut|finish|git-|worktree|^pr$|delivery|deploy|prototype|retro|wayfinder|dev-team|software-factory|subagent|dispatch|intent|contract|loop|wizard|questionnaire|research|product|domain|scaffold|migrate|council|santa)/i],
  ["Arquitetura / Dados / Código", /(architect|database|migration|api-|backend|coding-standards|hexagonal|codebase|repo-scan|reverse|patterns|living-docs|rules|i18n|config|context|onboarding|tour)/i],
  ["Meta (skills, agentes, memória)", /(skill|agent|learning|memory|ecc|ck$|^ck|growth|observer|introspection|eval|find-skills|using-superpowers|writing|teach|globais|setup|configure|unified|strategic|ask-|claude)/i],
];
function classify(name) {
  if (userFocus.some((r) => r.test(name))) return catOf(name);
  if (userOther.some((r) => r.test(name)) || OTHER.test(name)) return null;
  return catOf(name);
}
function catOf(name) { for (const [t, r] of CATS) if (r.test(name)) return t; return "Outras úteis"; }

// ---------- leitura ----------
function parseFrontmatter(text) {
  const m = text.replace(/^﻿/, "").match(/^---\r?\n([\s\S]*?)\r?\n---/);
  const out = {};
  if (!m) return out;
  const lines = m[1].split(/\r?\n/);
  for (let i = 0; i < lines.length; i++) {
    const kv = lines[i].match(/^([A-Za-z0-9_-]+):\s*(.*)$/);
    if (!kv) continue;
    let [, key, val] = kv;
    if (/^[>|][+-]?$/.test(val.trim())) {
      const buf = [];
      while (i + 1 < lines.length && (/^\s+/.test(lines[i + 1]) || lines[i + 1] === "")) buf.push(lines[++i].trim());
      val = buf.join(" ").trim();
    } else val = val.trim().replace(/^(['"])(.*)\1$/, "$2");
    out[key] = val;
  }
  return out;
}
function walk(dir, test, depth = 0, acc = []) {
  if (depth > 4 || !fs.existsSync(dir)) return acc;
  let entries = [];
  try { entries = fs.readdirSync(dir, { withFileTypes: true }); } catch { return acc; }
  for (const e of entries) {
    const p = path.join(dir, e.name);
    if (e.isDirectory() && e.name !== "node_modules" && e.name !== ".git") walk(p, test, depth + 1, acc);
    else if (e.isFile() && test(e.name)) acc.push(p);
  }
  return acc;
}
const clip = (s, n) => (s.length <= n ? s : s.slice(0, n - 1).replace(/\s+\S*$/, "") + "…");

const byName = new Map();          // chave = tipo:nome
let totalFound = 0;
function add(kind, rootInfo, file) {
  totalFound++;
  let real; try { real = fs.realpathSync(file); } catch { real = file; }
  const text = fs.readFileSync(file, "utf8");
  const fm = parseFrontmatter(text);
  const rel = norm(path.relative(rootInfo.dir, file));
  const folder = kind === "skill" ? norm(path.dirname(rel)) : rel; // playbook: arquivo exato (ex.: x.agent.md)
  const name = (fm.name || path.basename(folder)).trim();
  const key = kind + ":" + name.toLowerCase();
  if (byName.has(key)) { byName.get(key).dups++; return; }
  byName.set(key, {
    kind, name, folder, code: rootInfo.code, real,
    desc: (fm.description || "").replace(/\s+/g, " ").trim(),
    warn: !fm.name || !fm.description,
  });
}
for (const r of skillRoots) for (const f of walk(r.dir, (n) => n === "SKILL.md")) add("skill", r, f);
for (const r of playbookRoots) for (const f of walk(r.dir, (n) => /\.md$/.test(n) && !/README/i.test(n))) add("playbook", r, f);

const items = [...byName.values()].sort((a, b) => a.name.localeCompare(b.name, "pt"));
const skills = items.filter((i) => i.kind === "skill");
const playbooks = items.filter((i) => i.kind === "playbook");

// ---------- escrita ----------
const shown = (d) => (d.startsWith(root) ? norm(path.relative(root, d)) : d.startsWith(home) ? "~/" + norm(path.relative(home, d)) : norm(d));
const legend = [...skillRoots, ...playbookRoots].filter((r) => items.some((i) => i.code === r.code))
  .map((r) => `- \`${r.code}\` = \`${shown(r.dir)}\``);
const pathHint = (i) => `${i.code}:${i.folder}`;

let md = `# Índice de skills e playbooks (compacto)\n\n`;
md += `Gerado em ${new Date().toISOString()} por \`scripts/build-skills-index.mjs\`. Não edite à mão.\n`;
md += `${totalFound} arquivos encontrados → **${skills.length} skills + ${playbooks.length} playbooks únicos** (${totalFound - items.length} duplicatas removidas).\n\n`;
md += `## Como abrir um item\nO campo \`[CÓDIGO:pasta]\` indica onde está. Skill: \`<pasta do código>/<pasta>/SKILL.md\`. Playbook: \`<pasta do código>/<nome-do-arquivo>\` (o nome já inclui a extensão; não acrescente outra extensão).\n\n${legend.join("\n")}\n\n`;

const main = new Map(); const others = [];
for (const s of skills) { const c = classify(s.name); if (c) { if (!main.has(c)) main.set(c, []); main.get(c).push(s); } else others.push(s); }

md += `# 1. Principais (leia estas descrições para escolher)\n\n`;
for (const [title] of CATS.concat([["Outras úteis"]])) {
  const list = main.get(title); if (!list) continue;
  md += `## ${title} (${list.length})\n`;
  for (const s of list) md += `- **${s.name}**${s.warn ? " ⚠" : ""} \`[${pathHint(s)}]\` — ${clip(s.desc || "(sem description)", descMax)}\n`;
  md += "\n";
}
const pbMain = playbooks.filter((p) => userFocus.some((r) => r.test(p.name)) || !(OTHER_PB.test(p.name) || userOther.some((r) => r.test(p.name))));
const pbOther = playbooks.filter((p) => !pbMain.includes(p));
if (pbMain.length) {
  md += `# 2. Playbooks (papéis/agentes com método próprio) (${pbMain.length})\n`;
  for (const p of pbMain) md += `- **${p.name}** \`[${pathHint(p)}]\` — ${clip(p.desc || "(sem description)", descMax)}\n`;
  md += "\n";
}
if (pbOther.length) {
  md += `# 2b. Playbooks de outras stacks (só nomes; abra só se a tarefa for dessa área)\n`;
  md += pbOther.map((p) => `${p.name} \`[${pathHint(p)}]\``).join(" · ") + "\n\n";
}
if (others.length) {
  md += `# 3. Outras stacks e domínios (só nomes; abra só se a tarefa for dessa área)\n`;
  md += others.map((s) => `${s.name} \`[${pathHint(s)}]\``).join(" · ") + "\n\n";
}
const warns = items.filter((i) => i.warn);
if (warns.length) md += `⚠ ${warns.length} sem \`name\`/\`description\` no frontmatter: ${warns.map((w) => w.name).join(", ")}\n`;

const outDir = path.join(root, ".github");
fs.mkdirSync(outDir, { recursive: true });
const out = path.join(outDir, "SKILLS_INDEX.md");
fs.writeFileSync(out, md, "utf8");
const kb = (Buffer.byteLength(md) / 1024).toFixed(1);
console.log(`OK: ${totalFound} arquivos → ${items.length} únicos (${skills.length} skills, ${playbooks.length} playbooks); principais ${skills.length - others.length}, outras stacks ${others.length}; playbooks principais ${pbMain.length}, outras stacks ${pbOther.length}.`);
console.log(`Índice: ${out} (${kb} KB)`);
if (warns.length) console.log(`AVISO: ${warns.length} sem name/description`);
