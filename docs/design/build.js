// Makes index.html, one file with everything in it, so it opens anywhere: node build.js
const fs = require('fs');
const read = f => fs.readFileSync(`${__dirname}/${f}`, 'utf8').replace(/^﻿/, '');
const font = fs.readFileSync(`${__dirname}/fonts/jakarta.ttf`).toString('base64');
const css = read('style.css').replace('url(fonts/jakarta.ttf)', () => `url(data:font/ttf;base64,${font})`);
const js = ['screens.js', 'flows.js', 'kit.js', 'app.js'].map(read).join('\n');
fs.writeFileSync(`${__dirname}/index.html`, `<!doctype html>
<html lang="en">
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>PaperVault screens</title>
<!-- Made by build.js. Edit screens.js, flows.js, kit.js, app.js or style.css instead. -->
<style>
${css}
</style>
<div id="app"></div>
<script>
${js.replace(/<\/script/gi, '<\\/script')}
</script>
</html>
`);
