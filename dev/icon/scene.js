// Release art scene for Profet's Backpack: the netherite bag of the game with its lantern (dev/icon/bag.bbmodel, written by model.py,
// opened read only in its own tab by tools/Assets/bb.py). Only the lantern swings; the bag stands still.
// Frames: 60 fps, transparent, a three-quarter view from the front left. Run: eval this file, then PBA.render(first, last, res, dir).
window.PBA = (() => {
  const fs = require('fs');
  const FPS = 60, LEN = 3.2;
  let PITCH = 23, YAW = 36;
  let ZOOM = 1;
  const grp = n => Group.all.find(g => g.name === n);
  const shown = c => { for (let o = c; o && o !== 'root'; o = o.parent) if (o.visibility === false) return false; return true; };
  function bounds() {
    const b = { min: [1e9, 1e9, 1e9], max: [-1e9, -1e9, -1e9] };
    Cube.all.filter(shown).forEach(c => {
      for (let i = 0; i < 3; i++) { b.min[i] = Math.min(b.min[i], c.from[i], c.to[i]); b.max[i] = Math.max(b.max[i], c.from[i], c.to[i]); }
    });
    return b;
  }
  function camera(zoom, pan) {
    const p = Preview.selected;
    p.setProjectionMode(true);
    ZOOM = zoom || ZOOM;
    const b = bounds();
    const t = [(b.min[0] + b.max[0]) / 2 + (pan ? pan[0] : 0), (b.min[1] + b.max[1]) / 2 + (pan ? pan[1] : 0), (b.min[2] + b.max[2]) / 2];
    const d = 400, py = PITCH * Math.PI / 180, yw = YAW * Math.PI / 180;
    // the lantern hangs at model -x; the camera stands at the front (+z) on that side
    const pos = [t[0] - d * Math.sin(yw) * Math.cos(py), t[1] + d * Math.sin(py), t[2] + d * Math.cos(yw) * Math.cos(py)];
    p.camera.position.set(...pos);
    p.controls.target.set(...t);
    p.camera.lookAt(...t);
    p.camera.zoom = ZOOM;
    p.camera.updateProjectionMatrix();
    p.controls.update();
    return JSON.stringify({ target: t, bounds: b });
  }
  // as in the game: the chain swings as one piece, the lamp trails it at its end
  function pose(t) {
    const w = 2 * Math.PI * t / LEN;
    const lan = grp('lantern'), lamp = grp('lamp');
    lan.rotation = [8 * Math.sin(w), 0, 3 * Math.sin(w - 1.2)];
    lamp.rotation = [7 * Math.sin(w - 1.7), 0, 2 * Math.sin(w - 2.6)];
    Canvas.updateAllBones();
  }
  function render(first, last, res, dir) {
    res = res || 2400;
    if (!fs.existsSync(dir)) fs.mkdirSync(dir, { recursive: true });
    const shot = f => new Promise(done => {
      pose(f / FPS);
      Screencam.advancedScreenshot(Preview.selected, { angle_preset: 'view', resolution: [res, res], anti_aliasing: 'none', shading: false }, url => {
        fs.writeFileSync(dir + 'frame_' + String(f).padStart(3, '0') + '.png', Buffer.from(url.split(',')[1], 'base64'));
        done();
      });
    });
    return (async () => { for (let f = first; f <= last; f++) await shot(f); return `rendered ${first}..${last}`; })();
  }
  const view = (yaw, pitch) => { YAW = yaw; PITCH = pitch; return [YAW, PITCH]; };
  return { FPS, LEN, camera, pose, render, bounds, grp, view };
})();
'ok'
