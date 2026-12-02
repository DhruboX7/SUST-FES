import fs from 'node:fs';
import path from 'node:path';

const distIndex = path.resolve('dist/index.html');
const distSpecies = path.resolve('dist/data/species.json');
const androidSpecies = path.resolve('app/src/main/assets/data/species.json');

if (!fs.existsSync(distIndex)) {
  console.error('Missing built dist/index.html');
  process.exit(1);
}

const checks = [distSpecies, androidSpecies].filter((p) => fs.existsSync(p));
for (const filePath of checks) {
  const data = JSON.parse(fs.readFileSync(filePath, 'utf8'));
  if (!Array.isArray(data) || data.length === 0) {
    console.error(`Invalid species data in ${filePath}`);
    process.exit(1);
  }
}

console.log('✓ Verified prebuilt dist bundle and species datasets.');
