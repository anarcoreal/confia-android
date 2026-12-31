import{readFileSync,writeFileSync}from'node:fs';
const src=readFileSync(process.argv[2],'utf8')+'\nexport{MARCAS,CURTO};';
const m=await import('data:text/javascript;base64,'+Buffer.from(src).toString('base64'));
const l=[];for(const[id,[p,t,e,re,neg]]of Object.entries(m.S))l.push(['R',id,p,neg?1:0,t,e,re?re.source:''].join('\t'));
for(const[b,d]of Object.entries(m.MARCAS))l.push(['M',b,d.join(',')].join('\t'));
l.push('C\t'+m.CURTO.source);writeFileSync('app/src/main/assets/regras.tsv',l.join('\n')+'\n');console.log(l.length,'linhas');
