// Exercise the simulator's actual outlet button handler in both published trees.
// A small DOM double lets this run without changing a user's browser settings.
const assert = require('assert');
const fs = require('fs');
const path = require('path');
const vm = require('vm');

for (const relative of ['dist/bar-demo/widget-pages.js', 'sites/ccnc-simulator/dist/widget-pages.js']) {
  const source = fs.readFileSync(path.join(__dirname, '..', '..', relative), 'utf8');
  const start = source.indexOf('  const outlets=');
  const end = source.indexOf('  function glassButton', start);
  assert(start >= 0 && end > start, relative + ': outlet handler missing');
  let autoResetCount = 0;
  const element = {
    attributes: {}, styles: {},
    setAttribute(name, value) { this.attributes[name] = value; },
    style: { setProperty(name, value) { element.styles[name] = value; } },
  };
  const context = { document: { createElement() { return element; } }, setAuto() { autoResetCount++; } };
  vm.runInNewContext(source.slice(start, end), context, { filename: relative });
  const seen = [];
  for (let i = 0; i < 5; i++) {
    seen.push([element.attributes['aria-label'], element.styles['--vent-position']]);
    if (i < 4) element.onclick();
  }
  assert.deepStrictEqual(seen, [
    ['바람 방향 · 전면', '0%'],
    ['바람 방향 · 하단', '25%'],
    ['바람 방향 · 전면+하단', '50%'],
    ['바람 방향 · 앞유리+하단', '100%'],
    ['바람 방향 · 전면', '0%'],
  ], relative + ': incorrect direction or sprite cycle');
  assert.strictEqual(autoResetCount, 4);
  const endGlass = source.indexOf('  const intake=', end);
  assert(endGlass > end, relative + ': FRONT/REAR handlers missing');
  context.document.createTextNode = text => ({ text });
  context.addAction = (name, icon, action) => ({
    attributes: {},
    setAttribute(key, value) { this.attributes[key] = value; },
    getAttribute(key) { return this.attributes[key]; },
    append() {},
    click: action,
  });
  vm.runInNewContext(source.slice(end, endGlass) + '\nglobalThis.frontTest=front;globalThis.rearTest=rear;', context);
  context.frontTest.click();
  assert.strictEqual(context.frontTest.getAttribute('aria-pressed'), 'true');
  element.onclick();
  assert.strictEqual(context.frontTest.getAttribute('aria-pressed'), 'true', 'vent change must not toggle FRONT');
  assert.strictEqual(context.rearTest.getAttribute('aria-pressed'), 'false', 'vent change must not toggle REAR');
  context.rearTest.click();
  assert.strictEqual(context.rearTest.getAttribute('aria-pressed'), 'true');
  context.frontTest.click();
  assert.strictEqual(context.frontTest.getAttribute('aria-pressed'), 'false');
  assert.strictEqual(context.rearTest.getAttribute('aria-pressed'), 'true', 'FRONT must not toggle REAR');
  console.log(relative + ': vent cycle passed');
}
