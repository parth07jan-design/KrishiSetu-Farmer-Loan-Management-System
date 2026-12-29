/* ============================================================================
   KrishiSetu Zero-Dependency Canvas2D Charts (Crisp Retina, Works Offline!)
   ============================================================================ */

const Charts = (() => {
  const PALETTE = ["#2D6A4F", "#D49A1A", "#B91C1C", "#52B788", "#075985"];

  function prepCanvas(canvas) {
    if (!canvas) return null;
    const dpr = window.devicePixelRatio || 1;
    const rect = canvas.getBoundingClientRect();
    const w = Math.max(260, Math.round(rect.width || canvas.clientWidth || 380));
    const h = Math.max(200, Math.round(rect.height || canvas.clientHeight || 240));
    canvas.width = w * dpr;
    canvas.height = h * dpr;
    const ctx = canvas.getContext("2d");
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, w, h);
    return { ctx, w, h };
  }

  function shortNum(v) {
    if (v >= 100000) return `${(v / 100000).toFixed(1)}L`;
    if (v >= 1000) return `${(v / 1000).toFixed(0)}K`;
    return `${Math.round(v)}`;
  }

  function drawDonut(canvas, dataObj) {
    const setup = prepCanvas(canvas);
    if (!setup) return;
    const { ctx, w, h } = setup;
    const entries = Object.entries(dataObj || {}).map(([k, v]) => [k, Math.max(0, Number(v) || 0)]);
    const total = entries.reduce((acc, [, v]) => acc + v, 0);

    const diameter = Math.min(h - 32, Math.min(176, w * 0.48));
    const cx = diameter / 2 + 16;
    const cy = h / 2;
    const radius = diameter / 2;

    if (total <= 0) {
      ctx.beginPath();
      ctx.arc(cx, cy, radius, 0, Math.PI * 2);
      ctx.fillStyle = "#ece7db";
      ctx.fill();
      ctx.beginPath();
      ctx.arc(cx, cy, radius * 0.58, 0, Math.PI * 2);
      ctx.fillStyle = "#ffffff";
      ctx.fill();
      ctx.fillStyle = "#6c7a74";
      ctx.font = "600 12px Segoe UI, sans-serif";
      ctx.textAlign = "center";
      ctx.fillText("No data yet", cx, cy + 4);
    } else {
      let start = -Math.PI / 2;
      entries.forEach(([, val], idx) => {
        if (val <= 0) return;
        const sweep = (val / total) * Math.PI * 2;
        ctx.beginPath();
        ctx.moveTo(cx, cy);
        ctx.arc(cx, cy, radius, start, start + sweep);
        ctx.closePath();
        ctx.fillStyle = PALETTE[idx % PALETTE.length];
        ctx.fill();
        start += sweep;
      });
      ctx.beginPath();
      ctx.arc(cx, cy, radius * 0.58, 0, Math.PI * 2);
      ctx.fillStyle = "#ffffff";
      ctx.fill();

      ctx.fillStyle = "#1B4332";
      ctx.font = "700 13px Segoe UI, sans-serif";
      ctx.textAlign = "center";
      ctx.fillText("Total", cx, cy - 4);
      ctx.font = "700 14px Segoe UI, sans-serif";
      ctx.fillText(shortNum(total), cx, cy + 14);
    }

    // Legend
    const lx = cx + radius + 28;
    let ly = Math.max(36, cy - (entries.length * 32) / 2);
    ctx.textAlign = "left";
    entries.forEach(([label, val], idx) => {
      const pct = total > 0 ? ((val / total) * 100).toFixed(1) : "0.0";
      ctx.fillStyle = PALETTE[idx % PALETTE.length];
      ctx.beginPath();
      ctx.roundRect(lx, ly - 10, 12, 12, 3);
      ctx.fill();

      ctx.fillStyle = "#1A2B24";
      ctx.font = "700 12.5px Segoe UI, sans-serif";
      ctx.fillText(label, lx + 20, ly);

      ctx.fillStyle = "#5C6C65";
      ctx.font = "500 11.5px Segoe UI, sans-serif";
      ctx.fillText(`${shortNum(val)} (${pct}%)`, lx + 20, ly + 15);
      ly += 38;
    });
  }

  function drawBar(canvas, dataObj) {
    const setup = prepCanvas(canvas);
    if (!setup) return;
    const { ctx, w, h } = setup;
    const entries = Object.entries(dataObj || {}).map(([k, v]) => [k, Math.max(0, Number(v) || 0)]);

    const pad = { top: 26, right: 16, bottom: 34, left: 46 };
    const cw = w - pad.left - pad.right;
    const ch = h - pad.top - pad.bottom;

    if (!entries.length) {
      ctx.fillStyle = "#6c7a74";
      ctx.font = "600 13px Segoe UI, sans-serif";
      ctx.textAlign = "center";
      ctx.fillText("No data yet", w / 2, h / 2);
      return;
    }

    let max = Math.max(...entries.map(([, v]) => v));
    if (max <= 0) max = 100;

    // Gridlines
    ctx.font = "500 10.5px Segoe UI, sans-serif";
    ctx.textAlign = "right";
    for (let i = 0; i <= 4; i++) {
      const y = pad.top + ch - (ch * i) / 4;
      ctx.strokeStyle = "#f0ebdf";
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.moveTo(pad.left, y);
      ctx.lineTo(pad.left + cw, y);
      ctx.stroke();

      ctx.fillStyle = "#6c7a74";
      ctx.fillText(shortNum((max * i) / 4), pad.left - 8, y + 3);
    }

    const slot = cw / entries.length;
    const barW = Math.max(16, Math.min(44, slot - 16));
    entries.forEach(([label, val], idx) => {
      const barH = Math.max(3, (val / max) * (ch - 6));
      const x = pad.left + idx * slot + (slot - barW) / 2;
      const y = pad.top + ch - barH;

      ctx.fillStyle = idx === entries.length - 1 ? "#1B4332" : "#40916C";
      ctx.beginPath();
      ctx.roundRect(x, y, barW, barH, [6, 6, 0, 0]);
      ctx.fill();

      ctx.fillStyle = "#1A2B24";
      ctx.font = "700 10.5px Segoe UI, sans-serif";
      ctx.textAlign = "center";
      ctx.fillText(shortNum(val), x + barW / 2, y - 6);

      ctx.fillStyle = "#5C6C65";
      ctx.font = "500 11px Segoe UI, sans-serif";
      ctx.fillText(label, x + barW / 2, pad.top + ch + 18);
    });
  }

  return { drawDonut, drawBar };
})();
