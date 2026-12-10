import assert from 'node:assert/strict';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { createRequire } from 'node:module';
import { dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const require = createRequire(import.meta.url);
const engine = require('../src/engine.js');
require('../src/readings.js');
const readings = globalThis.YI_READINGS;

const atRoot = (relPath) => new URL('../' + relPath, import.meta.url);
const targetUrl = atRoot('android/app/src/main/assets/hexagrams_v1.json');

const REQUIRED_TEXT_FIELDS = [
  'name',
  'title',
  'upper',
  'lower',
  'bits',
  'gua',
  'tuan',
  'xiang',
  'guaNote',
  'xiangNote',
  'heluoTag',
  'heluoText',
  'heluoSource',
  'calendarTag',
  'summary',
  'sourceUrl',
  'heluoUrl',
  'heluoGradeUrl',
];

const EXPECTED_HELUO_COUNTS = {
  吉: 15,
  小吉: 20,
  小凶: 11,
  凶: 18,
};

const EXPECTED_CALENDAR_COUNTS = {
  吉: 15,
  小吉: 20,
  凶: 29,
};

function buildPayload() {
  const sorted = engine.list.slice().sort((a, b) => a.id - b.id);
  const hexagrams = sorted.map((h) => {
    const r = readings[String(h.id)];
    assert.ok(r, `Missing reading for hexagram #${h.id}`);
    const entry = {
      id: h.id,
      name: h.name,
      title: h.title,
      upper: h.upper,
      lower: h.lower,
      bits: h.bits,
      gua: r.gua,
      tuan: r.tuan,
      xiang: r.xiang,
      guaNote: r.guaNote,
      xiangNote: r.xiangNote,
      heluoTag: r.heluoTag,
      heluoText: r.heluoText,
      heluoSource: r.heluoSource,
      calendarTag: r.calendarTag,
      summary: r.summary,
      yaoci: r.yaoci.slice(),
      ...(r.yong !== undefined ? { yong: r.yong } : {}),
      sourceUrl: r.sourceUrl,
      heluoUrl: r.heluoUrl,
      heluoGradeUrl: r.heluoGradeUrl,
    };
    return entry;
  });

  return {
    contentVersion: 'v1-2026-12-10',
    license: {
      name: 'CC BY-SA 4.0',
      url: 'https://creativecommons.org/licenses/by-sa/4.0/deed.zh-hans',
      source: '中文维基文库《周易》各分卦固定版本',
      sourceUrl: 'https://zh.wikisource.org/zh-hans/周易',
    },
    hexagrams,
  };
}

function validatePayload(payload) {
  assert.equal(payload.contentVersion, 'v1-2026-12-10');
  assert.equal(payload.hexagrams.length, 64, 'Expected 64 hexagrams');

  const seenBits = new Set();
  const heluoCounts = { 吉: 0, 小吉: 0, 小凶: 0, 凶: 0 };
  const calendarCounts = { 吉: 0, 小吉: 0, 凶: 0 };
  let yaociCount = 0;
  const yongIds = [];

  payload.hexagrams.forEach((h, idx) => {
    const expectedId = idx + 1;
    assert.equal(h.id, expectedId, `Expected id ${expectedId}, got ${h.id}`);
    assert.match(h.bits, /^[01]{6}$/, `Invalid bits on #${h.id}`);
    assert.ok(!seenBits.has(h.bits), `Duplicate bits on #${h.id}`);
    seenBits.add(h.bits);

    for (const field of REQUIRED_TEXT_FIELDS) {
      assert.equal(typeof h[field], 'string', `#${h.id}.${field} must be string`);
      assert.ok(h[field].trim().length > 0, `#${h.id}.${field} must be non-empty`);
    }

    assert.ok(Array.isArray(h.yaoci) && h.yaoci.length === 6, `#${h.id}.yaoci must have 6 items`);
    for (const line of h.yaoci) {
      assert.equal(typeof line, 'string', `#${h.id} yaoci item must be string`);
      assert.ok(line.trim().length > 0, `#${h.id} yaoci item must be non-empty`);
      yaociCount++;
    }

    if (h.id === 1 || h.id === 2) {
      assert.equal(typeof h.yong, 'string', `#${h.id}.yong must be present`);
      assert.ok(h.yong.trim().length > 0, `#${h.id}.yong must be non-empty`);
      yongIds.push(h.id);
    } else {
      assert.equal(h.yong, undefined, `#${h.id} must not have yong`);
    }

    assert.ok(Object.hasOwn(heluoCounts, h.heluoTag), `Unexpected heluoTag ${h.heluoTag} on #${h.id}`);
    heluoCounts[h.heluoTag]++;

    assert.ok(Object.hasOwn(calendarCounts, h.calendarTag), `Unexpected calendarTag ${h.calendarTag} on #${h.id}`);
    calendarCounts[h.calendarTag]++;
  });

  assert.equal(yaociCount, 384, 'Expected 384 yaoci');
  assert.deepEqual(yongIds, [1, 2], 'Expected yong only on #1 and #2');
  assert.deepEqual(heluoCounts, EXPECTED_HELUO_COUNTS, 'Unexpected heluoTag distribution');
  assert.deepEqual(calendarCounts, EXPECTED_CALENDAR_COUNTS, 'Unexpected calendarTag distribution');
}

const payload = buildPayload();
validatePayload(payload);
const jsonText = JSON.stringify(payload, null, 2) + '\n';
const expectedBytes = Buffer.from(jsonText, 'utf8');

if (process.argv.includes('--check')) {
  const actualBytes = await readFile(targetUrl);
  assert.ok(
    expectedBytes.equals(actualBytes),
    'android/app/src/main/assets/hexagrams_v1.json is out of date; run node tools/export_android_assets.mjs'
  );
  console.log(
    '通过：hexagrams_v1.json 字节一致（64 卦、384 爻辞、2 条用辞、河洛 15/20/11/18、日历 15/20/29）。'
  );
} else {
  const targetPath = fileURLToPath(targetUrl);
  await mkdir(dirname(targetPath), { recursive: true });
  await writeFile(targetUrl, expectedBytes);
  console.log(`已生成 ${targetPath}（${expectedBytes.length} bytes）`);
}
