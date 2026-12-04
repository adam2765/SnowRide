import sys
NIV={'VERT','BLEU','ROUGE','NOIR'}; TR={'TELESKI','TELESIEGE','TELECABINE','TELEPHERIQUE'}
TI={'SALLE_HORS_SAC','SANITAIRES','POSTE_SECOURS','AUTRE'}; ET={'ouverte','fermee'}
def valider(chemin):
    pts={}; pistes={}; arcs=[]; err=[]; warn=[]
    for no,l in enumerate(open(chemin,encoding='utf-8'),1):
        l=l.strip()
        if not l or l.startswith('#'): continue
        f=l.split(';'); k=f[0]
        def E(m): err.append(f'ligne {no}: {m}')
        try:
            if k=='DOMAINE': continue
            elif k=='POINT':
                assert len(f)==6
                if f[1] in pts: E('point en double')
                pts[f[1]]=int(f[3])
            elif k=='PISTE':
                assert len(f)==4
                if f[2] not in NIV: E('niveau inconnu')
                if f[3] not in ET: E('etat inconnu')
                pistes[f[1]]=f[2]
            elif k=='TRONCON':
                assert len(f)==6
                _,p,o,d,dist,dur=f; dist=int(dist); dur=int(dur)
                if p not in pistes: E('piste inconnue'); continue
                if o not in pts or d not in pts: E('point inconnu'); continue
                if o==d: E('boucle')
                if dist<=0 or dur<=0: E('distance ou duree <= 0')
                if pts[o]<pts[d]: E('troncon qui monte')
                if pts[o]==pts[d] and pistes[p]!='VERT': E('troncon plat hors piste verte')
                arcs.append((o,d,'P',pistes[p],dur,dist,None,'ouverte' if True else 0,p))
            elif k=='REMONTEE':
                assert len(f)==9
                _,nom,t,o,d,dist,dur,cap,et=f
                if t not in TR: E('type inconnu')
                if et not in ET: E('etat inconnu')
                if o not in pts or d not in pts: E('point inconnu'); continue
                if int(dist)<=0 or int(dur)<=0 or int(cap)<=0: E('distance, duree ou capacite <= 0')
                if pts[o]>=pts[d]: E('remontee qui ne monte pas')
                arcs.append((o,d,'R',t,int(dur),int(dist),int(cap),et,nom))
            elif k=='INFRA':
                assert len(f)==5
                if f[2] not in TI or f[3] not in pts or f[4] not in ET: E('infrastructure invalide')
            else: E('mot-cle inconnu')
        except (AssertionError,ValueError,IndexError): E('ligne mal formee')
    # etat des pistes : lu dans la ligne PISTE
    etat_piste={}
    for no,l in enumerate(open(chemin,encoding='utf-8'),1):
        f=l.strip().split(';')
        if f[0]=='PISTE': etat_piste[f[1]]=f[3]
    prat=[a for a in arcs if (a[7]=='ouverte' if a[2]=='R' else etat_piste.get(a[8])=='ouverte')]
    def fc(arcs_):
        def reach(adj,s,V):
            seen={s}; st=[s]
            while st:
                u=st.pop()
                for v in adj.get(u,[]):
                    if v not in seen: seen.add(v); st.append(v)
            return seen
        V=list(pts); fw={}; bw={}
        for a in arcs_: fw.setdefault(a[0],[]).append(a[1]); bw.setdefault(a[1],[]).append(a[0])
        s=V[0]
        return len(reach(fw,s,V))==len(V) and len(reach(bw,s,V))==len(V)
    if not pts: err.append('aucun point')
    fronts=[l for l in open(chemin,encoding='utf-8') if l.startswith('POINT;') and l.split(';')[4]=='oui']
    if pts and not fronts: warn.append('aucun front de neige')
    avec={a[8] for a in arcs if a[2]=='P'}
    for p in pistes:
        if p not in avec: warn.append('piste sans troncon : '+p)
    if pts and not fc(arcs): warn.append('domaine non fortement connexe (H15), meme tout ouvert')
    elif pts and not fc(prat): warn.append('non fortement connexe avec les arcs praticables')
    return len(pts),len(arcs),len(prat),err,warn
for c in sys.argv[1:]:
    n,m,p,e,w=valider(c); print(c,'points',n,'arcs',m,'praticables',p,'erreurs',e,'avertissements',w)
