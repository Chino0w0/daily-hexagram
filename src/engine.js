/* 文王卦序；每条爻串从左到右表示初爻至上爻，1 阳、0 阴。 */
(function (root) {
  'use strict';
  const trigram = Object.freeze({
    '乾': ['111', '天'], '兑': ['110', '泽'], '离': ['101', '火'], '震': ['100', '雷'],
    '巽': ['011', '风'], '坎': ['010', '水'], '艮': ['001', '山'], '坤': ['000', '地']
  });
  // 每项依次列出卦名、上卦、下卦；复卦全称则按上象、下象、卦名书写。
  const rows = [
    ['乾','乾','乾'], ['坤','坤','坤'], ['屯','坎','震'], ['蒙','艮','坎'],
    ['需','坎','乾'], ['讼','乾','坎'], ['师','坤','坎'], ['比','坎','坤'],
    ['小畜','巽','乾'], ['履','乾','兑'], ['泰','坤','乾'], ['否','乾','坤'],
    ['同人','乾','离'], ['大有','离','乾'], ['谦','坤','艮'], ['豫','震','坤'],
    ['随','兑','震'], ['蛊','艮','巽'], ['临','坤','兑'], ['观','巽','坤'],
    ['噬嗑','离','震'], ['贲','艮','离'], ['剥','艮','坤'], ['复','坤','震'],
    ['无妄','乾','震'], ['大畜','艮','乾'], ['颐','艮','震'], ['大过','兑','巽'],
    ['坎','坎','坎'], ['离','离','离'], ['咸','兑','艮'], ['恒','震','巽'],
    ['遁','乾','艮'], ['大壮','震','乾'], ['晋','离','坤'], ['明夷','坤','离'],
    ['家人','巽','离'], ['睽','离','兑'], ['蹇','坎','艮'], ['解','震','坎'],
    ['损','艮','兑'], ['益','巽','震'], ['夬','兑','乾'], ['姤','乾','巽'],
    ['萃','兑','坤'], ['升','坤','巽'], ['困','兑','坎'], ['井','坎','巽'],
    ['革','兑','离'], ['鼎','离','巽'], ['震','震','震'], ['艮','艮','艮'],
    ['渐','巽','艮'], ['归妹','震','兑'], ['丰','震','离'], ['旅','离','艮'],
    ['巽','巽','巽'], ['兑','兑','兑'], ['涣','巽','坎'], ['节','坎','兑'],
    ['中孚','巽','兑'], ['小过','震','艮'], ['既济','坎','离'], ['未济','离','坎']
  ];
  const list = Object.freeze(rows.map(([name, upper, lower], i) => {
    const title = upper === lower ? upper + '为' + trigram[upper][1]
      : trigram[upper][1] + trigram[lower][1] + name;
    return Object.freeze({ id: i + 1, name, title, upper, lower, bits: trigram[lower][0] + trigram[upper][0] });
  }));
  const byBits = new Map(list.map(h => [h.bits, h]));
  const get = id => (typeof id === 'number' || (typeof id === 'string' && /^\d+$/.test(id)))
    && Number.isInteger(Number(id)) && Number(id) >= 1 && Number(id) <= 64 ? list[Number(id) - 1] : null;
  const fromBits = bits => byBits.get(bits) || null;

  function flip(id, index) {
    const h = get(id);
    if (!h || !Number.isInteger(index) || index < 0 || index > 5) return null;
    return fromBits(h.bits.slice(0, index) + (h.bits[index] === '1' ? '0' : '1') + h.bits.slice(index + 1));
  }
  function related(id) {
    const h = get(id);
    if (!h) return null;
    const s = h.bits;
    return {
      hu: fromBits(s.slice(1, 4) + s.slice(2, 5)), // 二三四爻作下卦，三四五爻作上卦。
      zong: fromBits([...s].reverse().join('')),  // 六爻上下颠倒。
      cuo: fromBits([...s].map(b => b === '1' ? '0' : '1').join('')) // 六爻逐一阴阳互换。
    };
  }

  const variants = {
    '幹':'乾', '干':'乾', '訟':'讼', '師':'师', '風':'风', '澤':'泽', '謙':'谦', '隨':'随',
    '蠱':'蛊', '臨':'临', '觀':'观', '賁':'贲', '剝':'剥', '復':'复', '無':'无',
    '頤':'颐', '過':'过', '離':'离', '恆':'恒', '遯':'遁', '壯':'壮', '晉':'晋', '損':'损',
    '昇':'升', '漸':'渐', '歸':'归', '豐':'丰', '兌':'兑', '渙':'涣', '節':'节', '濟':'济',
    '為':'为', '爲':'为', '純':'纯', '習':'习', '經':'经', '兩':'两', '〇':'零'
  };
  const digits = '零一二三四五六七八九';
  const ordinal = n => (n < 10 ? digits[n] : (n < 20 ? '' : digits[Math.floor(n / 10)])
    + '十' + (n % 10 ? digits[n % 10] : ''));
  const ordinals = new Map(list.map(h => [ordinal(h.id), h.id]));
  function normalize(input) {
    return Array.from(String(input == null ? '' : input).normalize('NFKC'), c => variants[c] || c)
      .join('').replace(/[\s·.。_：:、\-《》〈〉（）()]/g, '');
  }
  function search(query) {
    const q = normalize(query).replace(/^(?:周易|易经)/, '').replace(/^第/, '').replace(/卦$/, '');
    if (!q) return list.slice();
    if (/^\d+$/.test(q) || ordinals.has(q)) {
      const h = get(ordinals.has(q) ? ordinals.get(q) : q);
      return h ? [h] : [];
    }
    return list.filter(h => {
      const aliases = h.upper === h.lower ? ['纯' + h.name, '重' + h.name, '上下' + h.name] : [];
      if (h.id === 29) aliases.push('习坎');
      if (/[上下]/.test(q)) aliases.push(h.upper + '上' + h.lower + '下', '上' + h.upper + '下' + h.lower);
      return [h.title, h.name,
        String(h.id) + h.title, String.fromCodePoint(0x4DBF + h.id), ...aliases].some(word => word.includes(q));
    });
  }
  const api = Object.freeze({ list, get, fromBits, flip, related, search });
  root.YI_ENGINE = api;
  if (typeof module === 'object' && module.exports) module.exports = api;
})(typeof globalThis === 'object' ? globalThis : window);
