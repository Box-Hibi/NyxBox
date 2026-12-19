// Run before Gradle with Node 20+ and Android NDK r27.
import {createHash} from 'node:crypto';
import {createReadStream,createWriteStream,existsSync,mkdirSync,renameSync,rmSync} from 'node:fs';
import {spawnSync} from 'node:child_process';
import {pipeline} from 'node:stream/promises';
import {fileURLToPath} from 'node:url';
import {join} from 'node:path';
process.chdir(fileURLToPath(new URL('../',import.meta.url)));
const root='app/local',native=root+'/vendor',assets=root+'/assets';
const hf='https://huggingface.co/',needle=hf+'Cactus-Compute/cactus/resolve/main/releases/4.1.0/android-';
const kokoro=hf+'onnx-community/Kokoro-82M-v1.0-ONNX/resolve/main/';
const ort='https://raw.githubusercontent.com/microsoft/onnxruntime/v1.22.0/';
const files=[
 [root+'/ort.aar','https://repo.maven.apache.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/1.22.0/onnxruntime-android-1.22.0.aar','04A4617A9C797CF49225595E45B5546081CB34C86AC817581141577D3B7DBFE2'],
 [assets+'/model.onnx',kokoro+'onnx/model_quantized.onnx','FBAE9257E1E05FFC727E951EF9B9C98418E6D79F1C9B6B13BD59F5C9028A1478'],
 [assets+'/heart.bin',kokoro+'voices/af_heart.bin','D583CCFF3CDCA2F7FAE535CB998AC07E9FCB90F09737B9A41FA2734EC44A8F0B'],
 [assets+'/alex.bin',kokoro+'voices/em_alex.bin','27809E9EAFDCBCFFF90A3016C697568676531DE2A2C39CEE29C96C7BD6B83E95'],
 [assets+'/dora.bin',kokoro+'voices/ef_dora.bin','F66EC66BD295ACB18372E37008533A9A3228483CCD294E7538D5D9294AC9A532'],
 [assets+'/kokoconfig.json',hf+'hexgrad/Kokoro-82M/raw/main/config.json','5ABB01E2403B072BF03D04FDE160443E209D7A0DAD49A423BE15196B9B43C17F'],
 [assets+'/needle3.cact',hf+'Cactus-Compute/needle3/resolve/main/needle3.cact','C9D915ECA282ED42D1A09B143B592ADB4CC6744FFE2D294ADF5CFC5548170C38'],
 [assets+'/cactus.txt',hf+'Cactus-Compute/needle3/raw/main/LICENSE','CFC7749B96F63BD31C3C42B5C471BF756814053E847C10F3EB003417BC523D30'],
 [assets+'/ortlicense.txt',ort+'LICENSE','2F07C72751AED99790B8A4869CF2311DF85A860B22DED05FA22803587A48922C'],
 [assets+'/ortnotice.txt',ort+'ThirdPartyNotices.txt','E9E90971A8E75A9A8AC0C6412E29C1202D079998389915AA485F46C816C3B4CC'],
 [native+'/cactus.h',needle+'arm64/cactus.h','9BE7EB25B1D89180495D04A0D2C27053F282DAC85ADD50CACC48D73302819D9D'],
 [native+'/libcactus.a',needle+'arm64/libcactus.a','BA543BB4305F7648120B97F7BE57E230FC5432A6EB7BC416817D1F2F78A1F5FB'],
 [native+'/armv7.a',needle+'armv7/libcactus.a','2B0C1BE04A662BA2F0F508C204B5B2DC1A9415947899FC92CDEEA5FA6DFEAA4E']
];
for(const dir of [native,assets])mkdirSync(dir,{recursive:true});
async function hash(path){
 const h=createHash('sha256');for await(const part of createReadStream(path))h.update(part);
 return h.digest('hex').toUpperCase();
}
for(const [file,url,expected] of files){
 if(existsSync(file)&&await hash(file)===expected)continue;
 const tmp=file+'.part';
 const res=await fetch(url);
 if(!res.ok)throw Error(file+' HTTP '+res.status);
 await pipeline(res.body,createWriteStream(tmp));
 if(await hash(tmp)!==expected){rmSync(tmp);throw Error('SHA-256 '+file);}
 renameSync(tmp,file); console.log(file);
}
if(!process.argv.includes('--verify-only')){
 const host={win32:'windows-x86_64',darwin:'darwin-x86_64',linux:'linux-x86_64'}[process.platform];
 const ndk=process.env.ANDROID_NDK_HOME||join(process.env.ANDROID_HOME,'ndk','27.0.12077973');
 const clang=join(ndk,'toolchains','llvm','prebuilt',host,'bin',process.platform==='win32'?'clang++.exe':'clang++');
 for(const [abi,target,lib] of [['arm64-v8a','aarch64-linux-android26','libcactus.a'],['armeabi-v7a','armv7a-linux-androideabi26','armv7.a']]){
  const dir=root+'/jni/'+abi;
  mkdirSync(dir,{recursive:true});
  const r=spawnSync(clang,['--target='+target,'-std=c++17','-shared','-static-libstdc++','-fPIC','-O2','-I'+native,'app/src/main/cpp/needle.cpp',native+'/'+lib,'-landroid','-llog','-lm','-Wl,--no-undefined','-Wl,-z,max-page-size=16384','-o',dir+'/libhibi.so'],{stdio:'inherit'});
  if(r.status!==0)throw r.error||Error('NDK '+abi);
 }
}
