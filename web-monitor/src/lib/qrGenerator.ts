/**
 * Pure TypeScript ISO/IEC 18004 Byte-mode QR Code encoder (ECC Level M, Versions 1..12)
 * Zero external network calls — works offline on iOS, macOS, Windows, and Android PWAs.
 */

interface VersionSpec {
  version: number;
  totalDataCodewords: number;
  ecPerBlock: number;
  g1Blocks: number;
  g1Data: number;
  g2Blocks: number;
  g2Data: number;
  alignmentCenters: number[];
}

const SPECS: VersionSpec[] = [
  { version: 1, totalDataCodewords: 16, ecPerBlock: 10, g1Blocks: 1, g1Data: 16, g2Blocks: 0, g2Data: 0, alignmentCenters: [] },
  { version: 2, totalDataCodewords: 28, ecPerBlock: 16, g1Blocks: 1, g1Data: 28, g2Blocks: 0, g2Data: 0, alignmentCenters: [6, 18] },
  { version: 3, totalDataCodewords: 44, ecPerBlock: 26, g1Blocks: 1, g1Data: 44, g2Blocks: 0, g2Data: 0, alignmentCenters: [6, 22] },
  { version: 4, totalDataCodewords: 64, ecPerBlock: 18, g1Blocks: 2, g1Data: 32, g2Blocks: 0, g2Data: 0, alignmentCenters: [6, 26] },
  { version: 5, totalDataCodewords: 86, ecPerBlock: 24, g1Blocks: 2, g1Data: 43, g2Blocks: 0, g2Data: 0, alignmentCenters: [6, 30] },
  { version: 6, totalDataCodewords: 108, ecPerBlock: 16, g1Blocks: 4, g1Data: 27, g2Blocks: 0, g2Data: 0, alignmentCenters: [6, 34] },
  { version: 7, totalDataCodewords: 124, ecPerBlock: 18, g1Blocks: 4, g1Data: 31, g2Blocks: 0, g2Data: 0, alignmentCenters: [6, 22, 38] },
  { version: 8, totalDataCodewords: 154, ecPerBlock: 22, g1Blocks: 2, g1Data: 38, g2Blocks: 2, g2Data: 39, alignmentCenters: [6, 24, 42] },
  { version: 9, totalDataCodewords: 182, ecPerBlock: 22, g1Blocks: 3, g1Data: 36, g2Blocks: 2, g2Data: 37, alignmentCenters: [6, 26, 46] },
  { version: 10, totalDataCodewords: 216, ecPerBlock: 26, g1Blocks: 4, g1Data: 43, g2Blocks: 1, g2Data: 44, alignmentCenters: [6, 28, 50] },
  { version: 11, totalDataCodewords: 254, ecPerBlock: 30, g1Blocks: 1, g1Data: 50, g2Blocks: 4, g2Data: 51, alignmentCenters: [6, 30, 54] },
  { version: 12, totalDataCodewords: 290, ecPerBlock: 22, g1Blocks: 6, g1Data: 36, g2Blocks: 2, g2Data: 37, alignmentCenters: [6, 32, 58] },
];

function gfMultiply(x: number, y: number): number {
  let z = 0;
  for (let bit = 7; bit >= 0; bit--) {
    z = (z << 1) ^ ((z >> 7) * 0x11d);
    if (((y >> bit) & 1) !== 0) z ^= x;
  }
  return z;
}

function rsComputeDivisor(degree: number): number[] {
  const result = new Array<number>(degree).fill(0);
  result[degree - 1] = 1;
  let root = 1;
  for (let i = 0; i < degree; i++) {
    for (let j = 0; j < degree; j++) {
      result[j] = gfMultiply(result[j], root);
      if (j + 1 < degree) result[j] ^= result[j + 1];
    }
    root = gfMultiply(root, 0x02);
  }
  return result;
}

function rsComputeRemainder(data: number[], divisor: number[]): number[] {
  const result = new Array<number>(divisor.length).fill(0);
  for (const b of data) {
    const factor = b ^ result[0];
    for (let i = 0; i < result.length - 1; i++) {
      result[i] = result[i + 1];
    }
    result[result.length - 1] = 0;
    for (let i = 0; i < divisor.length; i++) {
      result[i] ^= gfMultiply(divisor[i], factor);
    }
  }
  return result;
}

export function encodeQrMatrix(text: string): boolean[][] {
  const bytes = new TextEncoder().encode(text);
  const spec = SPECS.find((s) => {
    const countBits = s.version <= 9 ? 8 : 16;
    const reqBits = 4 + countBits + bytes.length * 8;
    return reqBits <= s.totalDataCodewords * 8;
  });
  if (!spec) {
    throw new Error('Teks terlalu panjang untuk QR lokal.');
  }

  // Build data codewords
  const bits: number[] = [];
  const pushBits = (val: number, len: number) => {
    for (let i = len - 1; i >= 0; i--) bits.push((val >> i) & 1);
  };
  pushBits(0b0100, 4); // Byte mode
  pushBits(bytes.length, spec.version <= 9 ? 8 : 16);
  for (const b of bytes) pushBits(b, 8);

  const capBits = spec.totalDataCodewords * 8;
  const term = Math.min(4, capBits - bits.length);
  pushBits(0, term);
  while (bits.length % 8 !== 0) bits.push(0);

  const padBytes = [0xec, 0x11];
  let padIdx = 0;
  while (bits.length < capBits) {
    pushBits(padBytes[padIdx % 2], 8);
    padIdx++;
  }

  const dataCodewords: number[] = [];
  for (let i = 0; i < spec.totalDataCodewords; i++) {
    let v = 0;
    for (let b = 0; b < 8; b++) v = (v << 1) | bits[i * 8 + b];
    dataCodewords.push(v);
  }

  // Error correction + interleaving
  const divisor = rsComputeDivisor(spec.ecPerBlock);
  const blocks: number[][] = [];
  const eccs: number[][] = [];
  let offset = 0;
  const totalBlocks = spec.g1Blocks + spec.g2Blocks;
  for (let i = 0; i < totalBlocks; i++) {
    const len = i < spec.g1Blocks ? spec.g1Data : spec.g2Data;
    const block = dataCodewords.slice(offset, offset + len);
    offset += len;
    blocks.push(block);
    eccs.push(rsComputeRemainder(block, divisor));
  }

  const finalStream: number[] = [];
  const maxDataLen = Math.max(spec.g1Data, spec.g2Data);
  for (let i = 0; i < maxDataLen; i++) {
    for (const blk of blocks) {
      if (i < blk.length) finalStream.push(blk[i]);
    }
  }
  for (let i = 0; i < spec.ecPerBlock; i++) {
    for (const ec of eccs) finalStream.push(ec[i]);
  }

  const size = 17 + spec.version * 4;
  let bestPenalty = Infinity;
  let bestMatrix: boolean[][] = [];

  for (let mask = 0; mask < 8; mask++) {
    const modules = Array.from({ length: size }, () => new Array<boolean>(size).fill(false));
    const isFunc = Array.from({ length: size }, () => new Array<boolean>(size).fill(false));

    const setFunc = (x: number, y: number, dark: boolean) => {
      if (x >= 0 && y >= 0 && x < size && y < size) {
        modules[y][x] = dark;
        isFunc[y][x] = true;
      }
    };

    const drawFinder = (cx: number, cy: number) => {
      for (let dy = -4; dy <= 4; dy++) {
        for (let dx = -4; dx <= 4; dx++) {
          const dist = Math.max(Math.abs(dx), Math.abs(dy));
          setFunc(cx + dx, cy + dy, dist !== 2 && dist !== 4);
        }
      }
    };

    drawFinder(3, 3);
    drawFinder(size - 4, 3);
    drawFinder(3, size - 4);

    // Alignment
    const centers = spec.alignmentCenters;
    for (let i = 0; i < centers.length; i++) {
      for (let j = 0; j < centers.length; j++) {
        if (
          (i === 0 && j === 0) ||
          (i === 0 && j === centers.length - 1) ||
          (i === centers.length - 1 && j === 0)
        ) {
          continue;
        }
        const cx = centers[i];
        const cy = centers[j];
        for (let dy = -2; dy <= 2; dy++) {
          for (let dx = -2; dx <= 2; dx++) {
            setFunc(cx + dx, cy + dy, Math.max(Math.abs(dx), Math.abs(dy)) !== 1);
          }
        }
      }
    }

    // Timing
    for (let i = 8; i < size - 8; i++) {
      setFunc(6, i, i % 2 === 0);
      setFunc(i, 6, i % 2 === 0);
    }

    // Format reserve
    for (let i = 0; i <= 8; i++) {
      if (i !== 6) {
        isFunc[8][i] = true;
        isFunc[i][8] = true;
      }
    }
    for (let i = size - 8; i < size; i++) isFunc[8][i] = true;
    for (let i = size - 7; i < size; i++) isFunc[i][8] = true;
    setFunc(8, size - 8, true);

    // Version bits
    if (spec.version >= 7) {
      let rem = spec.version;
      for (let i = 0; i < 12; i++) rem = (rem << 1) ^ ((rem >> 11) * 0x1f25);
      const bitsV = (spec.version << 12) | rem;
      for (let i = 0; i < 18; i++) {
        const bit = ((bitsV >> i) & 1) !== 0;
        const a = size - 11 + (i % 3);
        const b = Math.floor(i / 3);
        setFunc(a, b, bit);
        setFunc(b, a, bit);
      }
    }

    // Zig-zag codewords
    let bitIdx = 0;
    const totalBits = finalStream.length * 8;
    for (let right = size - 1; right >= 1; right -= 2) {
      if (right === 6) right = 5;
      for (let vert = 0; vert < size; vert++) {
        for (let j = 0; j < 2; j++) {
          const x = right - j;
          const upward = ((right + 1) & 2) === 0;
          const y = upward ? size - 1 - vert : vert;
          if (!isFunc[y][x] && bitIdx < totalBits) {
            const byteVal = finalStream[bitIdx >> 3];
            modules[y][x] = ((byteVal >> (7 - (bitIdx & 7))) & 1) !== 0;
            bitIdx++;
          }
        }
      }
    }

    // Apply mask
    for (let y = 0; y < size; y++) {
      for (let x = 0; x < size; x++) {
        if (isFunc[y][x]) continue;
        let invert = false;
        switch (mask) {
          case 0: invert = (x + y) % 2 === 0; break;
          case 1: invert = y % 2 === 0; break;
          case 2: invert = x % 3 === 0; break;
          case 3: invert = (x + y) % 3 === 0; break;
          case 4: invert = (Math.floor(x / 3) + Math.floor(y / 2)) % 2 === 0; break;
          case 5: invert = ((x * y) % 2) + ((x * y) % 3) === 0; break;
          case 6: invert = (((x * y) % 2) + ((x * y) % 3)) % 2 === 0; break;
          case 7: invert = (((x + y) % 2) + ((x * y) % 3)) % 2 === 0; break;
        }
        if (invert) modules[y][x] = !modules[y][x];
      }
    }

    // Draw format bits (ECC M = 00)
    const fmtData = (0 << 3) | mask;
    let fmtRem = fmtData;
    for (let i = 0; i < 10; i++) fmtRem = (fmtRem << 1) ^ ((fmtRem >> 9) * 0x537);
    const fmtBits = ((fmtData << 10) | fmtRem) ^ 0x5412;
    for (let i = 0; i <= 5; i++) modules[8][i] = ((fmtBits >> i) & 1) !== 0;
    modules[8][7] = ((fmtBits >> 6) & 1) !== 0;
    modules[8][8] = ((fmtBits >> 7) & 1) !== 0;
    modules[7][8] = ((fmtBits >> 8) & 1) !== 0;
    for (let i = 9; i < 15; i++) modules[14 - i][8] = ((fmtBits >> i) & 1) !== 0;
    for (let i = 0; i < 8; i++) modules[8][size - 1 - i] = ((fmtBits >> i) & 1) !== 0;
    for (let i = 8; i < 15; i++) modules[size - 15 + i][8] = ((fmtBits >> i) & 1) !== 0;

    // Simple penalty
    let penalty = 0;
    for (let y = 0; y < size; y++) {
      let run = 1;
      for (let x = 1; x < size; x++) {
        if (modules[y][x] === modules[y][x - 1]) {
          run++;
          if (run === 5) penalty += 3;
          else if (run > 5) penalty++;
        } else run = 1;
      }
    }
    for (let x = 0; x < size; x++) {
      let run = 1;
      for (let y = 1; y < size; y++) {
        if (modules[y][x] === modules[y - 1][x]) {
          run++;
          if (run === 5) penalty += 3;
          else if (run > 5) penalty++;
        } else run = 1;
      }
    }

    if (penalty < bestPenalty) {
      bestPenalty = penalty;
      bestMatrix = modules;
    }
  }

  return bestMatrix;
}

export function qrToSvgDataUrl(text: string): string {
  const matrix = encodeQrMatrix(text);
  const n = matrix.length;
  const quiet = 3;
  const total = n + quiet * 2;
  const rects: string[] = [];
  for (let y = 0; y < n; y++) {
    for (let x = 0; x < n; x++) {
      if (matrix[y][x]) {
        rects.push(`<rect x="${x + quiet}" y="${y + quiet}" width="1" height="1"/>`);
      }
    }
  }
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${total} ${total}" shape-rendering="crispEdges"><rect width="${total}" height="${total}" fill="#ffffff"/><g fill="#0b1324">${rects.join('')}</g></svg>`;
  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`;
}

export function downloadQrPng(text: string, filename = 'qr_laporan_kasku.png'): void {
  const matrix = encodeQrMatrix(text);
  const n = matrix.length;
  const scale = 12;
  const quiet = 3 * scale;
  const size = n * scale + quiet * 2;
  const canvas = document.createElement('canvas');
  canvas.width = size;
  canvas.height = size;
  const ctx = canvas.getContext('2d');
  if (!ctx) return;
  ctx.fillStyle = '#FFFFFF';
  ctx.fillRect(0, 0, size, size);
  ctx.fillStyle = '#0B1324';
  for (let y = 0; y < n; y++) {
    for (let x = 0; x < n; x++) {
      if (matrix[y][x]) {
        ctx.fillRect(quiet + x * scale, quiet + y * scale, scale, scale);
      }
    }
  }
  const url = canvas.toDataURL('image/png');
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
}
