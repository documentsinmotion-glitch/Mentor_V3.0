/* Menyalin app/index.html ke www/index.html dan menyisipkan jembatan Android (native-shim.js). */
const fs = require('fs'), path = require('path');
const root = path.join(__dirname, '..');
const src = fs.readFileSync(path.join(root, 'app', 'index.html'), 'utf8');
const shim = fs.readFileSync(path.join(__dirname, 'native-shim.js'), 'utf8');
if (!/<head[^>]*>/i.test(src)) throw new Error('app/index.html tidak memiliki <head>');
const out = src.replace(/<head[^>]*>/i, m => m + '\n<script>' + shim + '</script>');
fs.mkdirSync(path.join(root, 'www'), { recursive: true });
fs.writeFileSync(path.join(root, 'www', 'index.html'), out);
console.log('www/index.html siap (' + Math.round(out.length / 1024) + ' KB)');
