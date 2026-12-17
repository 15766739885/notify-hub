import { createServer } from 'node:http';
import { readFile } from 'node:fs/promises';
import { extname } from 'node:path';

// Local preview only. The public directory can also be served by a static host.
const root = new URL('./public/', import.meta.url);
const types = {
  '.html': 'text/html',
  '.css': 'text/css',
  '.js': 'text/javascript'
};
const port = Number(process.env.PORT || 8182);

createServer(async (req, res) => {
  const path = req.url.split('?')[0];
  if (req.method !== 'GET' && req.method !== 'HEAD') {
    res.writeHead(405, { Allow: 'GET, HEAD' }).end();
    return;
  }
  const file = path === '/' ? '/index.html' : path;
  if (!/^\/(?:[\w-]+\/)*[\w-]+\.(?:html|css|js)$/.test(file)) {
    res.writeHead(404).end();
    return;
  }
  try {
    const content = await readFile(new URL(file.slice(1), root));
    res.writeHead(200, {
      'Content-Type': types[extname(file)] + '; charset=utf-8',
      'Cache-Control': 'no-store'
    });
    res.end(content);
  } catch (error) {
    res.writeHead(error.code === 'ENOENT' ? 404 : 500).end();
  }
}).listen(port, '127.0.0.1', () => {
  console.log('NotifyHub  http://127.0.0.1:' + port + '/');
});
