"use client";

import { useEffect, useMemo, useState } from "react";
import { supabase } from "@/lib/supabase";

type Player = { id:string; full_name:string; cpf?:string; phone?:string; photo_path:string|null; status?:string };
type Game = { id:string; title:string; scheduled_at:string; status:string };
type TeamRow = { game_id:string; game_title:string; scheduled_at:string; team_id:string; team_number:number; team_name:string; player_name:string };

function digits(v:string){return v.replace(/\D/g,"")}
function maskCPF(v:string){return digits(v).slice(0,11).replace(/(\d{3})(\d)/,"$1.$2").replace(/(\d{3})(\d)/,"$1.$2").replace(/(\d{3})(\d{1,2})$/,"$1-$2")}
function maskPhone(v:string){const d=digits(v).slice(0,11);return d.length>10?d.replace(/(\d{2})(\d{5})(\d{4})/,"($1) $2-$3"):d.replace(/(\d{2})(\d{4})(\d{0,4})/,"($1) $2-$3")}
function validCPF(value:string){const c=digits(value);if(c.length!==11||/^([0-9])\1+$/.test(c))return false;let s=0;for(let i=0;i<9;i++)s+=Number(c[i])*(10-i);let d=(s*10)%11;if(d===10)d=0;if(d!==Number(c[9]))return false;s=0;for(let i=0;i<10;i++)s+=Number(c[i])*(11-i);d=(s*10)%11;if(d===10)d=0;return d===Number(c[10])}
function dateLabel(value:string){return new Date(value).toLocaleString("pt-BR",{dateStyle:"short",timeStyle:"short"})}

export default function Home(){
 const [tab,setTab]=useState<"home"|"register"|"login"|"players"|"games"|"admin">("home");
 const [session,setSession]=useState<any>(null),[isAdmin,setIsAdmin]=useState(false),[loading,setLoading]=useState(true);
 const [name,setName]=useState(""),[cpf,setCpf]=useState(""),[birth,setBirth]=useState(""),[phone,setPhone]=useState(""),[photo,setPhoto]=useState<File|null>(null),[preview,setPreview]=useState("");
 const [email,setEmail]=useState(""),[password,setPassword]=useState("");
 const [players,setPlayers]=useState<Player[]>([]),[pending,setPending]=useState<Player[]>([]),[allPlayers,setAllPlayers]=useState<Player[]>([]),[games,setGames]=useState<Game[]>([]),[teams,setTeams]=useState<TeamRow[]>([]);
 const [message,setMessage]=useState(""),[error,setError]=useState(""),[busy,setBusy]=useState(false),[showSubmissionModal,setShowSubmissionModal]=useState(false),[deleteTarget,setDeleteTarget]=useState<Player|null>(null),[deletePassword,setDeletePassword]=useState("");
 const [signedPhotos,setSignedPhotos]=useState<Record<string,string>>({});
 const [gameTitle,setGameTitle]=useState(""),[gameDate,setGameDate]=useState(""),[perTeam,setPerTeam]=useState("7");

 useEffect(()=>{supabase.auth.getSession().then(({data})=>{setSession(data.session);setLoading(false)});const {data:{subscription}}=supabase.auth.onAuthStateChange((_e,s)=>{setSession(s);setTab(s?"players":"home")});return()=>subscription.unsubscribe()},[]);
 useEffect(()=>{if(session)loadDirectory();else{setPlayers([]);setPending([]);setIsAdmin(false)}},[session]);
 async function loadDirectory(){
   const {data:role}=await supabase.from("admin_roles").select("role").eq("user_id",session.user.id).maybeSingle();
   const admin=!!role;setIsAdmin(admin);
   const {data:approved}=await supabase.from("approved_players").select("id,full_name,photo_path").order("full_name");
   if(approved){setPlayers(approved as Player[]);await signPhotos(approved as Player[])}
   if(admin){const {data}=await supabase.from("players").select("id,full_name,cpf,phone,photo_path,status").order("created_at",{ascending:false});if(data){setAllPlayers(data as Player[]);setPending((data as Player[]).filter(p=>p.status==="pending"));await signPhotos(data as Player[])}}
   const {data:g}=await supabase.from("games").select("id,title,scheduled_at,status").in("status",admin?["draft","drawn","completed"]:["drawn","completed"]).order("scheduled_at",{ascending:false});
   if(g)setGames(g as Game[]);
   const {data:t}=await supabase.from("formed_teams").select("*").order("scheduled_at",{ascending:false});
   if(t)setTeams(t as TeamRow[]);
 }
 async function signPhotos(rows:Player[]){
   const paths=rows.map(p=>p.photo_path).filter((p):p is string=>!!p);
   if(!paths.length)return;
   const {data}=await supabase.storage.from("player-photos").createSignedUrls(paths,3600);
   if(data){const map:Record<string,string>={};data.forEach((item:any)=>{if(item.path&&item.signedUrl)map[item.path]=item.signedUrl});setSignedPhotos(old=>({...old,...map}))}
 }
 function clearNotices(){setMessage("");setError("")}
 async function register(e:React.FormEvent){
  e.preventDefault();clearNotices();
  if(!name.trim()||!birth||!validCPF(cpf)){setError("Confira o nome, a data de nascimento e o CPF.");return}
  if(!photo){setError("Envie uma foto para concluir a inscrição.");return}
  if(!["image/jpeg","image/png","image/webp"].includes(photo.type)||photo.size>5*1024*1024){setError("A foto deve ser JPG, PNG ou WebP e ter no máximo 5 MB.");return}
  setBusy(true);
  const id=crypto.randomUUID(),ext=photo.name.split(".").pop()?.toLowerCase()||"jpg",path=`inscricoes/${id}.${ext}`;
  const {error:upErr}=await supabase.storage.from("player-photos").upload(path,photo,{contentType:photo.type,upsert:false});
  if(upErr){setError("Não foi possível enviar a foto: "+upErr.message);setBusy(false);return}
  const {error:insErr}=await supabase.from("players").insert({full_name:name.trim(),cpf:digits(cpf),birth_date:birth,phone:digits(phone),photo_path:path,status:"pending"});
  if(insErr){await supabase.storage.from("player-photos").remove([path]);setError(insErr.message.includes("duplicate")?"Este CPF já possui cadastro.":"Não foi possível concluir o cadastro: "+insErr.message);setBusy(false);return}
  setMessage("");setName("");setCpf("");setBirth("");setPhone("");setPhoto(null);setPreview("");setBusy(false);setShowSubmissionModal(true);
 }
 async function login(e:React.FormEvent){e.preventDefault();clearNotices();setBusy(true);const {error}=await supabase.auth.signInWithPassword({email,password});if(error)setError("Não foi possível entrar. Confira e-mail e senha.");setBusy(false)}
 async function logout(){await supabase.auth.signOut();setTab("home");setEmail("");setPassword("")}
 async function review(id:string,status:"approved"|"rejected"){clearNotices();const {error}=await supabase.from("players").update({status,reviewed_at:new Date().toISOString(),reviewed_by:session.user.id}).eq("id",id);if(error){setError("Não foi possível atualizar a inscrição: "+error.message);return}setMessage(status==="approved"?"Jogador aprovado.":"Inscrição recusada.");await loadDirectory()}
 async function deletePlayer(){if(!deleteTarget)return;clearNotices();if(!deletePassword){setError("Informe sua senha de administrador para confirmar a exclusão.");return}if(!session?.user?.email){setError("Não foi possível confirmar a conta do administrador.");return}setBusy(true);const {data:reauth,error:authErr}=await supabase.auth.signInWithPassword({email:session.user.email,password:deletePassword});if(authErr||reauth.user?.id!==session.user.id){setError("Senha incorreta. O jogador não foi excluído.");setDeletePassword("");setBusy(false);return}const target=deleteTarget;const {error:delErr}=await supabase.from("players").delete().eq("id",target.id);if(delErr){setError("Não foi possível excluir o jogador: "+delErr.message);setDeletePassword("");setBusy(false);setDeleteTarget(null);return}if(target.photo_path){const {error:photoErr}=await supabase.storage.from("player-photos").remove([target.photo_path]);if(photoErr)setMessage("Jogador excluído. Não foi possível remover a foto armazenada; ela poderá ser removida depois.")}if(!message)setMessage("Cadastro do jogador excluído.");setDeleteTarget(null);setDeletePassword("");setBusy(false);await loadDirectory()}
 async function drawGame(gameId:string){
  clearNotices();setBusy(true);
  const {data,error}=await supabase.rpc("draw_game_teams",{p_game_id:gameId});
  if(error){setError("Não foi possível sortear os times: "+error.message);setBusy(false);return}
  setMessage(`Sorteio concluído: ${data.players} jogadores distribuídos em ${data.teams} times.`);
  await loadDirectory();setBusy(false);
 }
 async function createGame(e:React.FormEvent){e.preventDefault();clearNotices();const {data,error}=await supabase.from("games").insert({title:gameTitle,scheduled_at:new Date(gameDate).toISOString(),players_per_team:Number(perTeam),status:"draft",created_by:session.user.id}).select().single();if(error){setError(error.message);return}setMessage("Jogo criado. A formação dos times pode ser feita na etapa de sorteio.");setGameTitle("");setGameDate("");await loadDirectory()}
 const teamGroups=useMemo(()=>{const m=new Map<string,TeamRow[]>();teams.forEach(t=>m.set(t.game_id,[...(m.get(t.game_id)||[]),t]));return [...m.entries()]},[teams]);
 if(loading)return <main><div className="empty">Carregando...</div></main>;
 return <main>
  <header className="top"><div className="brand"><div className="ball">⚽</div><div><h1>Futebol da Polícia Penal</h1><p>Atletas • Jogos • Equipes</p></div></div>{session?<button className="secondary" onClick={logout}>Sair</button>:<button onClick={()=>setTab("login")}>Entrar</button>}</header>
  <section className="hero"><div className="eyebrow">Esporte e integração</div><h2>O futebol começa<br/>com a nossa equipe.</h2><p>Cadastre-se para participar dos jogos, acompanhe as equipes formadas e fique por dentro das próximas partidas.</p></section>
  <nav className="tabs">
   <button className={tab==="home"?"tab active":"tab"} onClick={()=>setTab("home")}>Início</button>
   {!session&&<button className={tab==="register"?"tab active":"tab"} onClick={()=>setTab("register")}>Inscrever-se</button>}
   {session&&<><button className={tab==="players"?"tab active":"tab"} onClick={()=>setTab("players")}>Jogadores</button><button className={tab==="games"?"tab active":"tab"} onClick={()=>setTab("games")}>Jogos e times</button>{isAdmin&&<button className={tab==="admin"?"tab active":"tab"} onClick={()=>setTab("admin")}>Administração</button>}</>}
  </nav>
  {message&&<p className="success">{message}</p>}{error&&<p className="error">{error}</p>}
  {tab==="home"&&<section className="panel"><h3>Bem-vindo!</h3><p className="muted">Para participar, faça sua inscrição e envie uma foto. Depois da aprovação, entre para visualizar os jogadores e as equipes.</p><div className="actions"><button onClick={()=>setTab(session?"players":"register")}>{session?"Ver jogadores":"Fazer inscrição"}</button><button className="secondary" onClick={()=>setTab("login")}>Acesso de administrador</button></div></section>}
  {tab==="register"&&!session&&<section className="panel"><h3>Cadastro de jogador</h3><form onSubmit={register}>
   <div className="field"><label>Nome completo</label><input value={name} onChange={e=>setName(e.target.value)} required maxLength={120} placeholder="Seu nome completo"/></div>
   <div className="grid"><div className="field"><label>CPF</label><input value={cpf} onChange={e=>setCpf(maskCPF(e.target.value))} required inputMode="numeric" placeholder="000.000.000-00"/></div><div className="field"><label>Data de nascimento</label><input type="date" value={birth} onChange={e=>setBirth(e.target.value)} required/></div></div>
   <div className="field"><label>Telefone / WhatsApp</label><input value={phone} onChange={e=>setPhone(maskPhone(e.target.value))} inputMode="tel" placeholder="(00) 00000-0000"/></div>
   <div className="field"><label>Foto do jogador</label><div className="photo-options"><label className="photo-option"><span>📁 Escolher da galeria</span><input type="file" accept="image/jpeg,image/png,image/webp" onChange={e=>{const f=e.target.files?.[0]||null;if(f){setPhoto(f);setPreview(URL.createObjectURL(f))}}} required={!photo}/></label><label className="photo-option"><span>📷 Tirar foto agora</span><input type="file" accept="image/*" capture="environment" onChange={e=>{const f=e.target.files?.[0]||null;if(f){setPhoto(f);setPreview(URL.createObjectURL(f))}}} required={!photo}/></label></div><span className="hint">Escolha uma imagem existente ou use a câmera traseira do celular. JPG, PNG ou WebP • até 5 MB.</span></div>
   {preview&&<img className="preview" src={preview} alt="Prévia da foto"/>}
   <div className="actions"><button disabled={busy}>{busy?"Enviando...":"Enviar inscrição"}</button></div>
  </form></section>}
  {tab==="login"&&!session&&<section className="panel"><h3>Entrar</h3><form onSubmit={login}><div className="field"><label>E-mail</label><input type="email" value={email} onChange={e=>setEmail(e.target.value)} required autoComplete="username"/></div><div className="field"><label>Senha</label><input type="password" value={password} onChange={e=>setPassword(e.target.value)} required autoComplete="current-password"/></div><button disabled={busy}>{busy?"Entrando...":"Entrar"}</button></form><p className="hint">Acesso administrativo. O acesso individual dos jogadores será habilitado em uma próxima etapa.</p></section>}
  {tab==="players"&&session&&<section className="panel"><div className="row"><h3>Jogadores aprovados</h3><span className="status">{players.length} atletas</span></div>{players.length===0?<div className="empty">Nenhum jogador aprovado disponível.</div>:<div className="cards">{players.map(p=><article className="player" key={p.id}>{p.photo_path&&signedPhotos[p.photo_path]?<img src={signedPhotos[p.photo_path]} alt={p.full_name}/>:<div className="placeholder">⚽</div>}<div className="player-info"><strong>{p.full_name}</strong><span className="status">Aprovado</span></div></article>)}</div>}</section>}
  {tab==="admin"&&session&&isAdmin&&<section className="panel"><div className="row"><h3>Gerenciar jogadores</h3><span className="status">{allPlayers.length} cadastros</span></div>{allPlayers.length===0?<div className="empty">Ainda não há jogadores cadastrados.</div>:allPlayers.map(p=><div className="row admin-player" key={p.id}><div style={{display:"flex",alignItems:"center",gap:12,minWidth:0}}>{p.photo_path&&signedPhotos[p.photo_path]?<img className="preview" src={signedPhotos[p.photo_path]} alt={"Foto de "+p.full_name}/>:<div className="preview placeholder">⚽</div>}<div><strong>{p.full_name}</strong><div className="hint">CPF: {p.cpf?maskCPF(p.cpf):"—"} • {p.phone||"Sem telefone"}</div><span className={"status "+(p.status==="approved"?"approved":p.status==="rejected"?"rejected":"")}>{p.status==="approved"?"Aprovado":p.status==="rejected"?"Recusado":"Pendente"}</span></div></div><div className="actions">{p.status==="pending"&&<><button onClick={()=>review(p.id,"approved")}>Aprovar</button><button className="secondary" onClick={()=>review(p.id,"rejected")}>Recusar</button></>}<button className="danger" onClick={()=>{setDeletePassword("");clearNotices();setDeleteTarget(p)}}>Excluir</button></div></div>)}</section>}
  {tab==="games"&&session&&<><section className="panel"><h3>Próximos jogos</h3>{games.length===0?<div className="empty">Ainda não há jogos publicados.</div>:games.map(g=><div className="row" key={g.id}><div><strong>{g.title}</strong><div className="hint">{dateLabel(g.scheduled_at)}</div></div><div className="actions"><span className="status">{g.status==="drawn"?"Times formados":g.status==="completed"?"Concluído":"Agendado"}</span>{isAdmin&&g.status!=="completed"&&<button disabled={busy} onClick={()=>drawGame(g.id)}>{g.status==="drawn"?"Refazer sorteio":"Sortear times"}</button>}</div></div>)}</section><section className="panel"><h3>Times formados</h3>{teamGroups.length===0?<div className="empty">Os times aparecerão aqui depois do sorteio.</div>:teamGroups.map(([id,rows])=><div key={id} style={{marginBottom:18}}><strong>{rows[0].game_title} • {dateLabel(rows[0].scheduled_at)}</strong><div className="grid">{[...new Map(rows.map(r=>[r.team_id,r])).values()].map(t=><div className="panel" key={t.team_id}><strong>{t.team_name}</strong><p className="hint">{rows.filter(r=>r.team_id===t.team_id).map(r=>r.player_name).join(" • ")}</p></div>)}</div></div>)}</section></>}
  {tab==="admin"&&session&&isAdmin&&<section className="panel"><h3>Criar jogo</h3><form onSubmit={createGame}><div className="field"><label>Nome do jogo</label><input value={gameTitle} onChange={e=>setGameTitle(e.target.value)} required placeholder="Ex.: Futebol de sábado"/></div><div className="grid"><div className="field"><label>Data e hora</label><input type="datetime-local" value={gameDate} onChange={e=>setGameDate(e.target.value)} required/></div><div className="field"><label>Jogadores por time</label><input type="number" min="1" max="30" value={perTeam} onChange={e=>setPerTeam(e.target.value)} required/></div></div><button>Criar jogo</button></form></section>}
  {showSubmissionModal&&<div className="modal-backdrop" role="presentation"><section className="notice-modal" role="dialog" aria-modal="true" aria-labelledby="submission-title"><div className="notice-icon">✓</div><h2 id="submission-title">Inscrição enviada para análise!</h2><p>Seu cadastro foi recebido com sucesso. Agora, a equipe responsável vai conferir suas informações e sua foto.</p><p className="notice-highlight">Atenção: sua participação só estará confirmada depois da aprovação do administrador.</p><button className="modal-button" onClick={()=>{setShowSubmissionModal(false);setTab("home")}}>Entendi</button></section></div>}\n  {deleteTarget&&<div className="modal-backdrop" role="presentation"><section className="notice-modal delete-modal" role="dialog" aria-modal="true" aria-labelledby="delete-title"><div className="notice-icon delete-icon">!</div><h2 id="delete-title">Excluir cadastro?</h2><p>Tem certeza de que deseja excluir <strong>{deleteTarget.full_name}</strong>? Essa ação removerá o cadastro e não poderá ser desfeita.</p><div className="field"><label>Confirme sua senha de administrador</label><input type="password" value={deletePassword} onChange={e=>setDeletePassword(e.target.value)} autoComplete="current-password" required placeholder="Digite novamente sua senha"/></div><div className="actions modal-actions"><button className="secondary" disabled={busy} onClick={()=>{setDeleteTarget(null);setDeletePassword("");clearNotices()}}>Cancelar</button><button className="danger" disabled={busy} onClick={deletePlayer}>{busy?"Excluindo...":"Sim, excluir"}</button></div></section></div>}\n  <footer>Futebol da Polícia Penal • Plataforma de integração esportiva</footer>
 </main>
}