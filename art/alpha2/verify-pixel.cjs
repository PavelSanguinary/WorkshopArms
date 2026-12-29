const {render,armor}=require('../alpha1/render.cjs'),fs=require('fs');
const sets=armor(process.argv[2],['guard','advanced','marine','terminator']);
for(const [i,set] of sets.entries()){
 const faces=set.flat(),tex=faces[0].tex;
 const colors=new Set();
 for(const {face} of faces){
 const [u,v]=[3,4].map(k=>face.map(p=>p[k]));
 for(let x=Math.min(...u);x<Math.max(...u);x++)for(let y=Math.min(...v);y<Math.max(...v);y++){
 const j=4*(x+y*256);
 if(x<0||y<0||x>=256||y>=128||tex.data[j+3]!==255)throw Error('UV hole');
 colors.add(tex.data.readUInt32BE(j));
 }
 }
 console.log(i,faces.length,'faces',colors.size,'colors');
 if(process.argv[3])for(const [suffix,angle] of [['front',-.36],['back',2.74]])fs.writeFileSync(process.argv[3]+'/'+suffix+i+'.png',render(faces,307,445,angle,.12));
}
