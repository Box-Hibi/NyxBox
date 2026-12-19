"""Pre-render Pulso's radio links with the same local model as Android."""
from pathlib import Path
import json, subprocess, wave, re
import numpy as np
import onnxruntime as ort

DATA = Path(__file__).resolve().parents[1] / 'app/local/assets'
OUT = DATA / 'air'
OUT.mkdir(exist_ok=True)
SCRIPT = {
    'start': [
        ('¡Hola! Soy Hibi. Hoy la música corre por mi cuenta.', 'Hey, I’m Hibi. I’ve got the music covered.'),
        ('Estás en Radio Hibi. ¿Listo? Vamos allá.', 'You’re listening to Hibi Radio. Let’s get started.'),
        ('¡Qué gusto tenerte aquí! Dale volumen a esta.', 'So glad you’re here. Turn this one up.'),
        ('Ya tengo la primera. A ver qué te parece.', 'I found a good one to start with. See what you think.'),
        ('Tú ponte cómodo. Yo me encargo de la mezcla.', 'Make yourself comfortable. I’ll take care of the mix.'),
        ('Aquí Hibi. Hoy quiero sorprenderte con la primera.', 'Hibi here. I’ve got a surprise for you.'),
    ],
    'request': [
        ('La encontré. ¡Ahí va!', 'Found it. Here we go!'),
        ('Esto es para ti. Dale.', 'This one’s for you.'),
        ('Claro que sí. Vamos con tu pedido.', 'Absolutely. Here’s your request.'),
        ('¡Buena elección! Escucha esto.', 'Nice pick. Have a listen.'),
        ('Una a tu gusto. Ahí te va.', 'One just for you. Here it comes.'),
    ],
    'next': [
        ('Y ahora, escucha cómo empieza esta.', 'Now listen to the way this one starts.'),
        ('Vamos a cambiar un poquito el ritmo.', 'Let’s switch up the rhythm.'),
        ('A ver si reconoces esta.', 'See if you recognize this one.'),
        ('Tengo otra para ti. ¡Dale!', 'I’ve got another one for you.'),
        ('Seguimos en Radio Hibi.', 'You’re still with Hibi Radio.'),
        ('Oye, ponle atención a esta.', 'Give this one a listen.'),
        ('A mí me encanta cómo entra esta canción.', 'I love the way this track comes in.'),
        ('Vamos con la siguiente.', 'Here comes the next one.'),
        ('Te dejo con esta. Disfrútala.', 'I’ll let this one play. Enjoy.'),
        ('¿Me sigues? ¡Vamos allá!', 'Still with me? Let’s go!'),
        ('Para la que sigue, tengo algo diferente.', 'I’ve got something different up next.'),
        ('No te vayas. Mira lo que viene.', 'Stick around. Listen to what’s next.'),
        ('Ahora sí. Que suene la música.', 'All right. Let the music play.'),
        ('Esta va por ti.', 'This one goes out to you.'),
        ('Escucha esto. Luego me cuentas.', 'Listen to this. Tell me what you think.'),
        ('Por aquí, todavía queda mucha música.', 'We’ve got plenty more music to come.'),
    ],
    'mid': [
        ('Estás con Hibi. Te dejo disfrutar esta parte.', 'Hibi here. I’ll let you enjoy this part.'),
        ('Si te gusta, toca el corazón para guardarla.', 'If you like it, tap the heart to save it.'),
        ('Puedes pedirme otra cuando quieras.', 'You can ask for a song any time.'),
        ('Aquí, contigo. Radio Hibi.', 'Right here with you. Hibi Radio.'),
        ('Gracias por escucharme. Seguimos.', 'Thanks for tuning in. Let’s keep going.'),
    ]
}

def write(path, pcm):
    assert np.isfinite(pcm).all() and np.std(pcm)>.002
    with wave.open(str(path),'wb') as w:
        w.setparams((1,2,24000,0,'NONE','NONE'))
        w.writeframes(np.rint(np.clip(pcm,-1,1)*32767).astype('<i2').tobytes())

for name,tones in [('open',[554,830]),('close',[740,494])]:
    pcm=np.zeros(5280)
    for k,hz in enumerate(tones):
        t=np.arange(3500)/24000
        pcm[k*1700:k*1700+len(t)]+=.16*np.sin(2*np.pi*hz*t)*np.sin(np.pi*t/t[-1])**2*np.exp(-t*10)
    write(OUT/(name+'.wav'),pcm)

o=ort.SessionOptions()
o.intra_op_num_threads=2
o.inter_op_num_threads=1
o.graph_optimization_level=ort.GraphOptimizationLevel.ORT_ENABLE_BASIC
session=ort.InferenceSession(str(Path('/tmp/kokoro-render.onnx') if Path('/tmp/kokoro-render.onnx').is_file() else DATA/'model.onnx'),sess_options=o,providers=['CPUExecutionProvider'])
styles={k:np.fromfile(DATA/(k+'.bin'),dtype='<f4').reshape(-1,256) for k in ('dora','heart')}
vocab=json.loads((DATA/'kokoconfig.json').read_text())['vocab']
def phones(text,lang):
    spoken=text.replace('Hibi','Ibi' if lang=='es' else 'Heebee').replace('’',"'")
    out=''
    for part in re.split(r'([.,!?])',spoken):
        part=part.strip()
        if not part:continue
        if part in '.,!?':out+=part+' ';continue
        p=subprocess.check_output(['espeak-ng','-q','--ipa','-v','es-419' if lang=='es' else 'en-us',part],text=True)
        p=p.strip().replace('g','ɡ').replace('ɾ̥','ɾ').replace('ɚ','əɹ').replace('ɝ','ɜɹ').replace('r̝','r')
        if lang=='en':
            for a,b in [('eɪ','A'),('aɪ','I'),('aʊ','W'),('ɔɪ','Y'),('oʊ','O'),('tʃ','ʧ'),('dʒ','ʤ')]:p=p.replace(a,b)
        out+=''.join(x for x in p if x in vocab)
    return out.strip()

manifest={}
for language in ('es','en'):
    manifest[language]={}
    w=np.array(([.58]*128+[.30]*128) if language=='es' else ([.87]*128+[.96]*128),np.float32)
    for group,lines in SCRIPT.items():
        clips=manifest[language][group]=[]
        for i,pair in enumerate(lines):
            text=pair[language=='en']
            ipa=phones(text,language)
            assert 4<len(ipa)<240, (text,ipa)
            codes=[vocab[c] for c in ipa]
            n=len(codes)
            style=styles['dora'][n]*(1-w)+styles['heart'][n]*w
            audio=session.run(None,{'input_ids':np.array([[0,*codes,0]],np.int64),'style':style[None,:],
                                     'speed':np.array([1.052+.012*(i%3)],np.float32)})[0].flatten()
            assert 5500<len(audio)<230000 and np.isfinite(audio).all() and abs(audio).max()<4, (text,ipa,audio.min(),audio.max(),len(audio))
            nz=np.where(abs(audio)>.009)[0]
            audio=audio[max(0,nz[0]-800):nz[-1]+2200]
            write(OUT/f'{language}-{group}-{i}.wav',audio)
            clips.append(text)
        print('BANK',language,group,len(clips),flush=True)
(OUT/'index.json').write_text(json.dumps(manifest,ensure_ascii=False),encoding='utf-8')
