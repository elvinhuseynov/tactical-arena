import fs from 'node:fs';
import path from 'node:path';
import ts from 'typescript';

const root = path.resolve(import.meta.dirname, '..');
const catalogDir = path.join(root, 'apps/web/src/i18n/messages');
const catalogs = Object.fromEntries(['en', 'az', 'tr', 'ru'].map((locale) => [locale, JSON.parse(fs.readFileSync(path.join(catalogDir, `${locale}.json`), 'utf8'))]));
const failures = [];
const placeholders = (text) => [...text.matchAll(/\{\d+\}/g)].map((match) => match[0]).sort().join(',');
for (const [locale, catalog] of Object.entries(catalogs)) {
  for (const key of new Set([...Object.keys(catalogs.en), ...Object.keys(catalog)])) {
    if (!catalog[key] || !catalogs.en[key]) failures.push(`${locale}: missing ${key}`);
    else if (placeholders(key) !== placeholders(catalog[key])) failures.push(`${locale}: placeholder mismatch: ${key}`);
  }
}
function requireKey(key, file) {
  if (!Object.hasOwn(catalogs.en, key)) failures.push(`${path.relative(root, file)}: uncatalogued message: ${key}`);
}
function walk(dir) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const file = path.join(dir, entry.name);
    if (entry.isDirectory()) { if (entry.name !== 'i18n' && entry.name !== 'test') walk(file); continue; }
    if (!/\.tsx?$/.test(file) || file.includes('.test.')) continue;
    const source = ts.createSourceFile(file, fs.readFileSync(file, 'utf8'), ts.ScriptTarget.Latest, true);
    const dataModule = /(?:orderGuide|matchText)\.ts$/.test(file) || /(?:page|SiteHeader|ShapePreviewPitch)\.tsx$/.test(file);
    function visit(node) {
      if (ts.isCallExpression(node) && ['t', 'trn'].includes(node.expression.getText(source)) && node.arguments[0] && ts.isStringLiteral(node.arguments[0])) requireKey(node.arguments[0].text, file);
      if (dataModule && ts.isStringLiteral(node) && ts.isPropertyAssignment(node.parent) && ['label', 'title', 'detail', 'week', 'state', 'summary', 'question', 'hint', 'caption'].includes(node.parent.name.getText(source))) requireKey(node.text, file);
      if (file.endsWith('orderGuide.ts') && ts.isStringLiteral(node) && ts.isArrayLiteralExpression(node.parent)) requireKey(node.text, file);
      if (ts.isJsxText(node) && /[A-Za-z]/.test(node.text)) failures.push(`${path.relative(root, file)}: untranslated JSX: ${node.text.trim()}`);
      ts.forEachChild(node, visit);
    }
    visit(source);
  }
}
walk(path.join(root, 'apps/web/src'));
const backendDir = path.join(root, 'backend/api/src/main/resources/i18n');
for (const locale of ['en', 'az', 'tr', 'ru']) {
  const file = path.join(backendDir, `messages${locale === 'en' ? '' : `_${locale}`}.properties`);
  for (const line of fs.readFileSync(file, 'utf8').split('\n')) {
    if (!line || line.startsWith('#')) continue;
    const key = line.slice(0, line.indexOf('='));
    const english = fs.readFileSync(path.join(backendDir, 'messages.properties'), 'utf8').split('\n').find((line) => line.startsWith(key + '='))?.slice(key.length + 1);
    if (!english) failures.push(`${locale}: missing API message ${key}`);
    else {
      requireKey(english, file);
      if (catalogs[locale][english] !== line.slice(key.length + 1)) failures.push(`${locale}: API/web translation differs for ${key}`);
    }
  }
}
if (failures.length) { console.error(failures.join('\n')); process.exitCode = 1; }
else console.log(`i18n: ${Object.keys(catalogs.en).length} messages per language; source coverage, placeholders, and API/web catalogs verified.`);
