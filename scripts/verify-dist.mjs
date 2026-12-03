import fs from 'node:fs';
import path from 'node:path';

const publicDir = path.resolve('public');
const distDir = path.resolve('dist');
const distIndex = path.join(distDir, 'index.html');
const vercelConfig = path.resolve('vercel.json');
const isBuild = !process.argv.includes('--lint') && !process.argv.includes('--validate');

if (fs.existsSync(path.join(publicDir, 'index.html')) && (isBuild || !fs.existsSync(distIndex))) {
  fs.mkdirSync(distDir, { recursive: true });
  fs.cpSync(publicDir, distDir, { recursive: true, force: true });
}

if (!fs.existsSync(distIndex)) {
  console.error('Missing built dist/index.html');
  process.exit(1);
}

const indexHtml = fs.readFileSync(distIndex, 'utf8');
const assetRefs = [...indexHtml.matchAll(/(?:src|href)=["'](\.\/[^"']+)["']/g)].map((m) => m[1]);
for (const ref of assetRefs) {
  const target = path.join(distDir, ref.slice(2));
  if (!fs.existsSync(target)) {
    console.error(`Missing asset referenced by dist/index.html: ${ref}`);
    process.exit(1);
  }
}

const speciesPaths = [
  path.resolve('dist/data/species.json'),
  path.resolve('public/data/species.json'),
  path.resolve('app/src/main/assets/data/species.json'),
].filter((p) => fs.existsSync(p));

if (speciesPaths.length === 0) {
  console.error('No species.json datasets found.');
  process.exit(1);
}

for (const filePath of speciesPaths) {
  const data = JSON.parse(fs.readFileSync(filePath, 'utf8'));
  if (!Array.isArray(data) || data.length === 0) {
    console.error(`Invalid species data in ${filePath}`);
    process.exit(1);
  }
}

if (fs.existsSync(vercelConfig)) {
  const parsed = JSON.parse(fs.readFileSync(vercelConfig, 'utf8'));
  if (parsed.outputDirectory && !fs.existsSync(path.resolve(parsed.outputDirectory))) {
    console.error(`Missing Vercel outputDirectory: ${parsed.outputDirectory}`);
    process.exit(1);
  }
}

console.log('✓ Built and verified dist bundle, Vercel config, and species datasets.');
