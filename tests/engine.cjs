'use strict';
const assert = require('node:assert/strict');
const E = require('../src/engine.js');

// 上卦为行、下卦为列；两轴均按乾兑离震巽坎艮坤排列。可查出上下卦或爻序写反。
const order = ['111','110','101','100','011','010','001','000'];
const matrix = [
  [ 1,10,13,25,44, 6,33,12], [43,58,49,17,28,47,31,45],
  [14,38,30,21,50,64,56,35], [34,54,55,51,32,40,62,16],
  [ 9,61,37,42,57,59,53,20], [ 5,60,63, 3,48,29,39, 8],
  [26,41,22,27,18, 4,52,23], [11,19,36,24,46, 7,15, 2]
];
assert.equal(E.list.length, 64);
assert.equal(new Set(E.list.map(h => h.bits)).size, 64);
assert.equal(new Set(E.list.map(h => h.name)).size, 64);
for (let up = 0; up < 8; up++) for (let down = 0; down < 8; down++) {
  assert.equal(E.fromBits(order[down] + order[up]).id, matrix[up][down]);
}
for (const h of E.list) {
  assert.equal(E.list[h.id - 1], h);
  assert.equal(E.get(String(h.id)), h);
  assert.equal(E.fromBits(h.bits), h);
  assert(E.search(h.name).includes(h));
  assert(E.search(h.title).includes(h));
  const {hu, zong, cuo} = E.related(h.id);
  assert.equal(E.related(zong.id).zong, h);
  assert.equal(E.related(cuo.id).cuo, h);
  for (let i = 0; i < 6; i++) {
    assert.equal(zong.bits[i], h.bits[5 - i]);
    assert.notEqual(cuo.bits[i], h.bits[i]);
    assert.equal(hu.bits[i], h.bits[[1,2,3,2,3,4][i]]);
    const change = E.flip(h.id, i);
    assert.equal(E.flip(change.id, i), h);
    const delta = [...h.bits].flatMap((b, j) => b === change.bits[j] ? [] : [j]);
    assert.deepEqual(delta, [i]);
  }
}
const relatedIds = id => {
  const {hu, zong, cuo} = E.related(id);
  return [hu.id, zong.id, cuo.id];
};
assert.deepEqual(relatedIds(13), [44,14,7]); // 同人 → 姤、大有、师。
assert.deepEqual(relatedIds(3), [23,4,50]); // 屯 → 剥、蒙、鼎。
assert.deepEqual(relatedIds(63), [64,64,64]);
assert.deepEqual(relatedIds(1), [1,1,2]);
assert.deepEqual([0,1,2,3,4,5].map(i => E.flip(13, i).id), [33,1,25,37,30,49]);
for (const [query, id] of [
  ['天火同人',13], ['同人卦',13], ['１３',13], ['周易第十三卦',13],
  ['第四十四卦',44], ['六十四',64], ['䷘',25], ['天雷無妄',25], ['兌為澤',58],
  ['地山謙',15], ['習坎',29], ['天山遯',33], ['乾上离下',13], ['上乾下离',13],
  ['坎',29], ['谦',15], [' 風 澤 中 孚 ',61]
]) assert.deepEqual(E.search(query).map(h => h.id), [id], query);
assert.deepEqual(E.search('小').map(h => h.id), [9,62]);
assert.equal(E.search('水').length,15);
assert.equal(E.search('').length,64);
assert.equal(E.search('65').length,0);
assert.equal(E.search('错误名字').length,0);
assert.equal(E.flip(13, 6),null);
assert.equal(E.fromBits('101'),null);
assert.equal(E.related(0),null);
process.stdout.write('通过：文王卦序 8×8 对照、384 种单爻变换、64 组互综错、简繁卦名及序号检索。\n');
