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
        ('¡Hola! Soy Hibi. ¿Qué tal va el día? Tú acomódate, que yo pongo la música.', 'Hey, I’m Hibi. I’ve got the music covered.'),
        ('Qué bueno que llegaste. A ver cuántas reconoces desde el primer acorde.', 'You’re listening to Hibi Radio. Let’s get started.'),
        ('¡Ey! Qué gusto tenerte por aquí. Empecemos con una que me tiene tarareando el coro.', 'So glad you’re here. Turn this one up.'),
        ('Me quedé pensando con cuál empezar. ¿Y sabes qué? Mejor que te lo cuenten los primeros segundos.', 'I found a good one to start with. See what you think.'),
        ('Tú sigue con lo tuyo. Yo pongo la música y si se te antoja otra, aquí estoy.', 'Make yourself comfortable. I’ll take care of the mix.'),
        ('A ver, sube un poquito el volumen. La primera se merece una entrada en grande.', 'Hibi here. I’ve got a surprise for you.'),
    ],
    'request': [
        ('¡Esa sí! Me gusta cómo piensas. Aquí tienes la que pediste.', 'Found it. Here we go!'),
        ('Bueno, hoy estamos a tu ritmo. Te dejo con tu elección.', 'This one’s for you.'),
        ('¡Claro que sí! Hacemos un huequito en la mezcla y va la tuya.', 'Absolutely. Here’s your request.'),
        ('¿Sabes qué? Esta nos viene de maravilla. Disfrútala.', 'Nice pick. Have a listen.'),
        ('Me leíste la mente. Dejamos el resto para después. Ahora va tu pedido.', 'One just for you. Here it comes.'),
    ],
    'next': [
        ('Oye, no te vayas todavía. Escucha cómo empieza esta.', 'Now listen to the way this one starts.'),
        ('Voy a mover un poquito el ritmo. Tú dime si nos quedamos por aquí.', 'Let’s switch up the rhythm.'),
        ('A ver si la reconoces antes de que empiece a cantar. Te doy cinco segundos.', 'See if you recognize this one.'),
        ('Tengo una para ti. Y si se te pega el coro, la culpa es mía.', 'I’ve got another one for you.'),
        ('Seguimos en Radio Hibi. Tú y yo, y un ratito más de buena música.', 'You’re still with Hibi Radio.'),
        ('Espera, escucha cómo arranca esta. Ya me dirás si te dan ganas de repetirla.', 'Give this one a listen.'),
        ('Hay canciones que se reconocen con los ojos cerrados. A mí me pasa con esta.', 'I love the way this track comes in.'),
        ('¿Te quedaste con ganas de otra? Qué bien, porque todavía hay más.', 'Here comes the next one.'),
        ('Esta va por ti. Te dejo disfrutarla y en un ratito nos volvemos a escuchar.', 'I’ll let this one play. Enjoy.'),
        ('¿Sigues por ahí? Yo ya estoy lista para la siguiente. ¡Vamos!', 'Still with me? Let’s go!'),
        ('Voy a probar algo diferente. Si te gusta, guárdala para después.', 'I’ve got something different up next.'),
        ('Respira un segundo. Ya viene la siguiente y quiero que la escuches desde el principio.', 'Stick around. Listen to what’s next.'),
        ('Bueno, me callo un ratito. Que esta se presenta solita.', 'All right. Let the music play.'),
        ('Esta es de las que te hacen olvidar lo que estabas haciendo. A ver qué te parece.', 'This one goes out to you.'),
        ('Me encanta encontrar algo inesperado en medio de la mezcla. Vamos a ver qué sale.', 'Listen to this. Tell me what you think.'),
        ('Por aquí todavía queda música para rato. ¿Seguimos? Dale, vamos con otra.', 'We’ve got plenty more music to come.'),
    ],
    'mid': [
        ('¿Cómo va esa mezcla? Te dejo seguir con la canción. Solo pasé a hacerte compañía.', 'Hibi here. I’ll let you enjoy this part.'),
        ('Si esta te gusta, toca el corazón. Así la vas a tener a mano para otro día.', 'If you like it, tap the heart to save it.'),
        ('¿Tienes una canción dando vueltas en la cabeza? Toca el micrófono y me la pides.', 'You can ask for a song any time.'),
        ('Aquí sigo contigo. Soy Hibi, y ya estoy pensando en la que viene.', 'Right here with you. Hibi Radio.'),
        ('Gracias por compartir este rato conmigo. Ahora sí, volvamos a la música.', 'Thanks for tuning in. Let’s keep going.'),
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
        part=part.strip().lstrip('¿¡')
        if not part:continue
        if part in '.,!?':out+=part+' ';continue
        p=subprocess.check_output(['espeak-ng','-q','--ipa','-v','es-419' if lang=='es' else 'en-us',part],text=True)
        p=p.strip().replace('g','ɡ').replace('ɾ̥','ɾ').replace('ɚ','əɹ').replace('ɝ','ɜɹ').replace('r̝','r')
        if lang=='en':
            for a,b in [('eɪ','A'),('aɪ','I'),('aʊ','W'),('ɔɪ','Y'),('oʊ','O'),('tʃ','ʧ'),('dʒ','ʤ')]:p=p.replace(a,b)
        else:
            p=p.replace('tʃ','ʧ').replace('θ','s').replace('ʝ','j').replace('ɟ','j')
        out+=''.join(x for x in p if x in vocab)
    return out.strip()

manifest={}
for language in ('es','en'):
    manifest[language]={}
    w=np.array(([.40]*128+[.12]*128) if language=='es' else ([.87]*128+[.96]*128),np.float32)
    for group,lines in SCRIPT.items():
        clips=manifest[language][group]=[]
        for i,pair in enumerate(lines):
            text=pair[language=='en']
            # Keep each intonation unit intact. Give questions and exclamations a different cadence.
            segments=[]
            for j,sentence in enumerate(re.split(r'(?<=[.!?])\s+',text)):
                ipa=phones(sentence,language)
                assert 1<len(ipa)<240, (text,ipa)
                codes=[vocab[c] for c in ipa]
                n=len(codes)
                style=styles['dora'][n]*(1-w)+styles['heart'][n]*w
                pace=(1.038 if sentence.endswith('!') else .963 if sentence.endswith('?') else .991)+.009*((i+j)%4)
                pcm=session.run(None,{'input_ids':np.array([[0,*codes,0]],np.int64),'style':style[None,:],
                                     'speed':np.array([pace],np.float32)})[0].flatten()
                assert 1800<len(pcm)<270000 and np.isfinite(pcm).all() and abs(pcm).max()<4,(text,ipa,len(pcm))
                nz=np.where(abs(pcm)>.006)[0]
                pcm=pcm[max(0,nz[0]-800):nz[-1]+1250].copy()
                pcm[:100]*=np.linspace(0,1,100)
                pcm[-220:]*=np.linspace(1,0,220)
                segments.extend((pcm,np.zeros(4800 if sentence.endswith('?') else 2600)))
            audio=np.concatenate(segments)
            audio*=min(.95/np.max(abs(audio)),.14/max(.001,np.std(audio)))
            write(OUT/f'{language}-{group}-{i}.wav',audio)
            clips.append(text)
        print('BANK',language,group,len(clips),flush=True)
(OUT/'index.json').write_text(json.dumps(manifest,ensure_ascii=False),encoding='utf-8')
