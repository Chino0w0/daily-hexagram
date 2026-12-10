import { readFile, writeFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';

const atRoot = name => new URL('../' + name, import.meta.url);
const [template, engine, readings] = await Promise.all(
  ['src/page.html', 'src/engine.js', 'src/readings.js'].map(
    path => readFile(atRoot(path), 'utf8')
  )
);
let page = template;
for (const [marker, source] of [
  ['/*__YI_ENGINE__*/', engine],
  ['/*__YI_READINGS__*/', readings],
]) {
  if (page.split(marker).length !== 2) throw new Error('页面模板的标记数量有误：' + marker);
  // 用回调替换，避免源码中的 $ 等字符被当作 replacement pattern。
  page = page.replace(marker, () => source.trim().replace(/<\/script/gi, '<\\/script'));
}
const target = atRoot('index.html');
if (process.argv.includes('--check')) {
  if (page !== await readFile(target, 'utf8')) throw new Error('index.html 已过期，请重新构建');
  console.log('index.html 与源码一致。');
} else {
  await writeFile(target, page, 'utf8');
  console.log('已生成 ' + fileURLToPath(target));
}
