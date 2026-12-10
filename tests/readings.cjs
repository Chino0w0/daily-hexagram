'use strict';
const assert = require('node:assert/strict');
const E = require('../src/engine.js');
require('../src/readings.js');
const R = globalThis.YI_READINGS;
assert.deepEqual(Object.keys(R).map(Number).sort((a,b) => a-b), E.list.map(h => h.id));
let lineCount = 0;
for (const h of E.list) {
  const r = R[h.id];
  for (const key of ['gua','tuan','xiang','guaNote','xiangNote','heluoTag','heluoText','summary']) {
    assert.equal(typeof r[key], 'string', h.name + '.' + key);
    assert.ok(r[key].trim().length, h.name + '.' + key);
  }
  assert.ok(['吉','小吉','凶'].includes(r.calendarTag), h.name + '.calendarTag');
  assert.equal(r.yaoci.length, 6, h.name);
  for (const line of r.yaoci) {
    assert.equal(typeof line, 'string', h.name + '.yaoci');
    assert.ok(line.trim().length > 1, h.name);
    lineCount++;
  }
  const classics = [r.gua, r.tuan, r.xiang, ...r.yaoci, r.yong || ''];
  for (const t of classics) assert.doesNotMatch(t, /[<>�]|mw-parser|variant-tooltip|font-size|TemplateStyles|编辑本段/i, h.name + ' 原文夹入了网页标记');
  if (h.id > 2) assert.ok(!r.yong, h.name + '不应附用九/用六');
}
assert.equal(lineCount,384);
assert.match(R[1].yaoci[0], /潜龙/);
assert.match(R[1].yaoci[5], /亢龙/);
assert.match(R[1].yong, /群龙无首/);
assert.match(R[2].yong, /利永贞/);
assert.match(R[13].gua, /同人于野/);
assert.match(R[13].yaoci[0], /同人于门/);
assert.match(R[13].yaoci[5], /同人于郊/);
assert.equal(R[13].calendarTag,'吉');
assert.deepEqual(new Set(E.list.map(h=>R[h.id].calendarTag)), new Set(['吉','小吉','凶']));
assert.equal(new Set(E.list.map(h=>R[h.id].summary)).size,64, '每卦有自己的白话总结');
console.log('通过：64 卦四类解读和总结、384 条爻辞、乾坤用辞、三档日历卦评。');
