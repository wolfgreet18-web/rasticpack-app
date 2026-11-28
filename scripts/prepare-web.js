// Copies html2canvas/jsPDF from node_modules into www/lib and rewrites CDN URLs to local files.
const fs = require('fs'), path = require('path');
const root = path.join(__dirname, '..');
const lib = path.join(root, 'www', 'lib');
fs.mkdirSync(lib, { recursive: true });
fs.copyFileSync(require.resolve('html2canvas/dist/html2canvas.min.js'), path.join(lib, 'html2canvas.min.js'));
fs.copyFileSync(require.resolve('jspdf/dist/jspdf.umd.min.js'), path.join(lib, 'jspdf.umd.min.js'));
const f = path.join(root, 'www', 'index.html');
let s = fs.readFileSync(f, 'utf8');
s = s.replace(/https:\/\/cdnjs\.cloudflare\.com\/ajax\/libs\/html2canvas\/1\.4\.1\/html2canvas\.min\.js/g, 'lib/html2canvas.min.js')
     .replace(/https:\/\/cdnjs\.cloudflare\.com\/ajax\/libs\/jspdf\/2\.5\.1\/jspdf\.umd\.min\.js/g, 'lib/jspdf.umd.min.js');
fs.writeFileSync(f, s);
console.log('web prepared');
