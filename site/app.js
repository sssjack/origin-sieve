'use strict';
// No third-party assets, network calls, or report persistence. Imported strings
// always enter the DOM via textContent or createTextNode, never HTML.
const I18N = {
en:{
 title:'OriginSieve · Spring Boot configuration provenance', skip:'Skip to content',nav:'Navigation',explorer:'Report explorer',quick:'Quickstart',language:'Language',
 eyebrow:'SPRING BOOT / CONFIGURATION PROVENANCE',h1a:'Same value.',h1b:'Different source.',lede:'A value diff can look clean while an environment variable quietly takes over. OriginSieve compares two launch descriptions and shows which property source actually won.',
 explore:'Explore the report',run:'Run the CLI',trace:'ORIGIN TRACE',property:'PROPERTY KEY',baseline:'BASELINE',candidate:'CANDIDATE',source:'Winning source',traceResult:'Source changed',traceNote:'The effective value stayed the same.',synthetic:'Illustrative trace · synthetic configuration',
 workbench:'INTERACTIVE WORKBENCH',explainer:'Inspect the example, or open a JSON comparison from your CLI.',open:'Open local JSON',reset:'Restore example',local:'Local only',comparison:'LAUNCH COMPARISON',filter:'Filter by property key',more:'Show more',privacy:'Files are read in this tab. No uploads, analytics, or report storage.',
 terminalLabel:'FROM THE TERMINAL',guideText:'Build from source, then compare the sample launches. The drift example intentionally exits with code 1: the value matches, but the expected source does not.',repo:'Source & documentation',shell:'SHELL',copy:'Copy',copied:'Copied',copyFail:'Select the command to copy it manually.',terminalFoot:'Run from the repository root. Open report.json above to inspect the result.',footer:'Configuration provenance for Spring Boot.',top:'Back to top',
 demoName:'Synthetic example',fileName:'Local report',demoTitle:'A hidden environment override',fileTitle:'Configuration comparison',demoHint:'The candidate sets demo.mode through an environment variable instead of the expected profile file. Expand the key to see what it overrode.',fileHint:'Expand a key to inspect the winning and shadowed sources. Values are not displayed.',unknownHint:'OriginSieve could not complete the comparison. This is not a clean result.',
 gateOK:'Policy passed',gateRULE_FAILED:'Policy failed',gateUNKNOWN:'Unknown result',all:'All keys',origins:'Source changes',values:'Value changes',failures:'Rule failures',empty:'No matching keys.',none:'No source',shadow:'Shadowed',rule:'Expected source',actual:'Actual',pass:'Pass',fail:'Fail',line:'line',
 UNCHANGED:'Unchanged',VALUE_CHANGED:'Value changed',SOURCE_CHANGED:'Source changed',VALUE_AND_SOURCE_CHANGED:'Value + source',ADDED:'Added',REMOVED:'Removed',ABSENT:'Absent in both',
 opening:'Reading local report…',opened:'Local report opened. It stays in this tab.',badJson:'This file is not valid JSON. Your current report was kept.',badSchema:'Unsupported report. Choose an OriginSieve schemaVersion 1 comparison, not a launch description.',tooBig:'This viewer accepts files up to 2 MiB and reports with at most 2,000 keys.',readError:'The file could not be read. Your current report was kept.',restored:'Example restored. The imported report has been cleared.',errorCode:'Diagnostic',side:'Launch',before:'Baseline',after:'Candidate',both:'Both',unknown:'Unknown',sampleError:'Comparison incomplete',clear:'No rows were produced.'
},
zh:{
 title:'OriginSieve · Spring Boot 配置来源追踪',skip:'跳到正文',nav:'导航',explorer:'报告查看器',quick:'快速开始',language:'语言',
 eyebrow:'SPRING BOOT / 配置来源追踪',h1a:'值没变。',h1b:'来源却变了。',lede:'配置值看起来完全相同，实际生效的却可能已从配置文件变成环境变量。OriginSieve 对比两份启动描述，告诉你每个配置项最终取自哪里。',
 explore:'查看示例报告',run:'运行命令行',trace:'来源追踪',property:'配置项',baseline:'基准启动',candidate:'对比启动',source:'生效来源',traceResult:'来源已变更',traceNote:'两次启动的生效值仍然相同。',synthetic:'示意追踪 · 使用虚构配置',
 workbench:'交互工作台',explainer:'展开示例查看覆盖关系，也可以打开命令行生成的 JSON 对比报告。',open:'打开本地 JSON',reset:'恢复示例',local:'仅在本地',comparison:'启动配置对比',filter:'按配置项名称筛选',more:'显示更多',privacy:'文件仅在当前标签页内读取，不上传，不做访问统计，也不保存报告。',
 terminalLabel:'在终端使用',guideText:'从源码构建工具，再对比两份示例启动配置。示例刻意制造了来源变更，退出码为 1：虽然生效值相同，但实际来源不符合规则。',repo:'源码与文档',shell:'终端',copy:'复制',copied:'已复制',copyFail:'请选中命令后手动复制。',terminalFoot:'在仓库根目录执行。将 report.json 在上方打开即可查看结果。',footer:'追踪 Spring Boot 配置的实际来源。',top:'返回顶部',
 demoName:'虚构示例',fileName:'本地报告',demoTitle:'一次不易察觉的环境变量覆盖',fileTitle:'配置对比',demoHint:'对比启动通过环境变量设置 demo.mode，而不是取自预期的 profile 文件。展开配置项即可看到被覆盖的来源。',fileHint:'展开配置项，查看生效和被覆盖的来源。此处不显示配置值。',unknownHint:'OriginSieve 无法完成本次对比，不能将此结果视为通过。',
 gateOK:'规则通过',gateRULE_FAILED:'规则未通过',gateUNKNOWN:'结果未知',all:'全部配置项',origins:'来源变化',values:'值变化',failures:'规则失败',empty:'没有匹配的配置项。',none:'无来源',shadow:'被覆盖的来源',rule:'预期来源',actual:'实际来源',pass:'通过',fail:'未通过',line:'行号',
 UNCHANGED:'未变化',VALUE_CHANGED:'值已变化',SOURCE_CHANGED:'来源已变化',VALUE_AND_SOURCE_CHANGED:'值与来源均变化',ADDED:'新增',REMOVED:'已移除',ABSENT:'两侧均不存在',
 opening:'正在读取本地报告…',opened:'已打开本地报告，数据仅存在于当前标签页。',badJson:'该文件不是有效的 JSON，仍显示原报告。',badSchema:'不支持此文件。请选择 OriginSieve schemaVersion 1 的对比报告，而不是启动描述文件。',tooBig:'查看器支持不超过 2 MiB 的文件，报告最多含 2,000 个配置项。',readError:'无法读取该文件，仍显示原报告。',restored:'已恢复示例，并清除导入的报告。',errorCode:'诊断代码',side:'启动范围',before:'基准启动',after:'对比启动',both:'两侧',unknown:'未知',sampleError:'对比未完成',clear:'未生成结果行。'
},
ja:{
 title:'OriginSieve · Spring Boot の設定元を追跡',skip:'本文へ移動',nav:'ナビゲーション',explorer:'レポートビューアー',quick:'クイックスタート',language:'言語',
 eyebrow:'SPRING BOOT / 設定元の追跡',h1a:'値は同じ。',h1b:'設定元は別。',lede:'設定値に差がなくても、環境変数が設定ファイルを上書きしていることがあります。OriginSieve は二つの起動設定を比較し、各プロパティの値がどこから来たかを示します。',
 explore:'レポートを見る',run:'CLI を試す',trace:'設定元の追跡',property:'プロパティキー',baseline:'比較元',candidate:'比較先',source:'有効な設定元',traceResult:'設定元が変更',traceNote:'有効な値は変わっていません。',synthetic:'図解 · 架空の設定を使用',
 workbench:'対話型ビューアー',explainer:'サンプルを確認するか、CLI が出力した JSON 比較レポートを開いてください。',open:'ローカルの JSON を開く',reset:'サンプルに戻す',local:'ローカルのみ',comparison:'起動設定の比較',filter:'プロパティキーで絞り込み',more:'さらに表示',privacy:'ファイルはこのタブ内で読み込みます。アップロード、アクセス解析、レポートの保存は行いません。',
 terminalLabel:'ターミナルで使う',guideText:'ソースからビルドし、サンプルの起動設定を比較します。この例では、値が同じでも設定元がルールと異なるため、意図的に終了コード 1 を返します。',repo:'ソースと使い方',shell:'シェル',copy:'コピー',copied:'コピーしました',copyFail:'コマンドを選択して手動でコピーしてください。',terminalFoot:'リポジトリのルートで実行します。生成した report.json を上で開くと結果を確認できます。',footer:'Spring Boot の設定元を追跡。',top:'ページの先頭へ',
 demoName:'架空のサンプル',fileName:'ローカルレポート',demoTitle:'環境変数による見えにくい上書き',fileTitle:'設定の比較',demoHint:'比較先では、demo.mode の値が想定したプロファイルファイルではなく環境変数から取得されています。キーを展開すると、上書きされた設定元が分かります。',fileHint:'キーを展開すると、有効な設定元と上書きされた設定元を確認できます。設定値は表示しません。',unknownHint:'OriginSieve は比較を完了できませんでした。この結果は合格を意味しません。',
 gateOK:'ルール適合',gateRULE_FAILED:'ルール違反',gateUNKNOWN:'判定不能',all:'すべてのキー',origins:'設定元の変更',values:'値の変更',failures:'ルール違反',empty:'該当するキーはありません。',none:'設定元なし',shadow:'上書きされた設定元',rule:'想定した設定元',actual:'実際の設定元',pass:'適合',fail:'違反',line:'行',
 UNCHANGED:'変更なし',VALUE_CHANGED:'値の変更',SOURCE_CHANGED:'設定元の変更',VALUE_AND_SOURCE_CHANGED:'値と設定元の変更',ADDED:'追加',REMOVED:'削除',ABSENT:'いずれにもなし',
 opening:'ローカルレポートを読み込み中…',opened:'ローカルレポートを開きました。このタブの外には送信されません。',badJson:'有効な JSON ではありません。現在のレポートを引き続き表示します。',badSchema:'対応していない形式です。起動設定ではなく、OriginSieve の schemaVersion 1 比較レポートを選択してください。',tooBig:'2 MiB 以下、プロパティキー 2,000 件以下のレポートを選択してください。',readError:'ファイルを読み込めません。現在のレポートを引き続き表示します。',restored:'サンプルに戻しました。読み込んだレポートは消去されました。',errorCode:'診断コード',side:'起動設定',before:'比較元',after:'比較先',both:'両方',unknown:'不明',sampleError:'比較未完了',clear:'行は出力されていません。'
}};
Object.assign(I18N.en,{downloads:'Downloads',releaseBand:'DISTRIBUTION',downloadLead:'Choose the package for your system from the published release assets.',releases:'GitHub Releases',win:'x64 · MSI installer',mac:'Apple Silicon or Intel · PKG',lin:'Debian / Ubuntu x64 · DEB',portable:'Portable JAR',jar:'Java runtime required',downloadNote:'Check the release assets and checksums before installing. Native installers are unsigned; macOS packages are not notarized.',doc:'document',input:'Input',comparisonSide:'Comparison'});
Object.assign(I18N.zh,{downloads:'下载',releaseBand:'安装包',downloadLead:'在 GitHub 发布页的附件中选择适合你系统的安装包。',releases:'前往发布页',win:'x64 · MSI 安装包',mac:'Apple 芯片或 Intel · PKG',lin:'Debian / Ubuntu x64 · DEB',portable:'便携 JAR',jar:'需要 Java 运行环境',downloadNote:'安装前请核对发布附件和校验和。原生安装包未签名，macOS 安装包未公证。',doc:'文档',input:'输入',comparisonSide:'对比'});
Object.assign(I18N.ja,{downloads:'ダウンロード',releaseBand:'配布パッケージ',downloadLead:'GitHub のリリースページで、お使いの環境に合う配布ファイルを選択してください。',releases:'リリースを見る',win:'x64 · MSI インストーラー',mac:'Apple シリコン / Intel · PKG',lin:'Debian / Ubuntu x64 · DEB',portable:'ポータブル JAR',jar:'Java ランタイムが必要',downloadNote:'インストール前に配布ファイルとチェックサムを確認してください。インストーラーは署名されておらず、macOS パッケージは公証を受けていません。',doc:'ドキュメント',input:'入力',comparisonSide:'比較'});
Object.assign(I18N.en,{exampleChoice:'Example case',caseDrift:'Source drift',casePass:'Rule passes',caseUnknown:'Missing input',passTitle:'A planned command-line override',passHint:'The CLI changes demo.batch-size, as expected. The watched source rule still passes. A passing policy does not mean that no values changed.',comparisons:'TOOL SELECTION',when:'When to use what',whenLead:'Choose the tool that can see the inputs you care about.',actuator:'Inspect the actual environment of a running application, including sources loaded by its own code.',editor:'Edit values across profiles in the IDE, then jump to the source file.',inspector:'Compare Config Server responses by label or profile and inspect their resolution tree.',own:'Check two explicit local launch descriptions before deployment. Fail CI if a watched key no longer comes from the expected source, even when the value matches.',limits:'For remote or custom property sources, verify the running application instead. The mobile site is a report viewer, not a native iOS application.'});
Object.assign(I18N.zh,{exampleChoice:'示例场景',caseDrift:'来源偏移',casePass:'规则通过',caseUnknown:'输入缺失',passTitle:'一次预期内的命令行覆盖',passHint:'命令行参数按预期更改 demo.batch-size，受监控的来源规则仍然通过。规则通过不代表所有配置值都没变。',comparisons:'工具选择',when:'什么场景适合用它？',whenLead:'工具能看到哪些输入，比功能清单更重要。',actuator:'查看运行中应用的真实环境，包括由业务代码加载的配置源。',editor:'在 IDE 中跨 profile 编辑配置值，并跳转到对应的源文件。',inspector:'比较不同标签或 profile 的 Config Server 响应，并查看解析树。',own:'部署前对比两份明确指定的本地启动描述。即使生效值未变，只要监控项不再取自预期来源，也可按规则让 CI 失败。',limits:'如果使用远程或自定义配置源，请以实际运行的应用为准。手机端提供网页报告查看器，没有原生 iOS 应用。'});
Object.assign(I18N.ja,{exampleChoice:'サンプルの種類',caseDrift:'設定元が変更',casePass:'ルールに適合',caseUnknown:'入力が不足',passTitle:'想定内のコマンドライン上書き',passHint:'想定どおり、コマンドライン引数で demo.batch-size が変更されています。監視対象の設定元はルールに適合しています。適合していても、すべての値が同じとは限りません。',comparisons:'ツールの選び方',when:'どのツールを使う？',whenLead:'確認したい入力を扱えるツールを選んでください。',actuator:'実行中のアプリの環境を調べます。アプリ独自のコードが読み込んだ設定元も対象です。',editor:'IDE 上で複数プロファイルの値を編集し、該当するソースファイルに移動します。',inspector:'ラベルやプロファイルごとの Config Server の応答を比較し、解決ツリーを調べます。',own:'デプロイ前に、明示した二つのローカル起動設定を比較します。有効な値が同じでも、監視キーの設定元が想定と異なれば CI を失敗させられます。',limits:'リモートまたは独自の設定元を使う場合は、実行中のアプリで検証してください。モバイル版はブラウザー用ビューアーで、ネイティブ iOS アプリではありません。'});
const $ = id => document.getElementById(id);
const el = (tag,content,cls) => { const n=document.createElement(tag); if(content!==undefined)n.textContent=content;if(cls)n.className=cls;return n; };
let exampleKey='drift';
const example=REPORT_EXAMPLES.drift;
const commands=['mvn -q -DskipTests package','java -jar target/origin-sieve.jar compare examples/before.json examples/drift.json > report.json'].join('\n');
const groups=['all','origins','values','failures'];
const states=['UNCHANGED','VALUE_CHANGED','SOURCE_CHANGED','VALUE_AND_SOURCE_CHANGED','ADDED','REMOVED','ABSENT'];
const includes=(key,valid)=> typeof key==='string' && valid.includes(key);
const record=v=>v!==null && typeof v==='object' && !Array.isArray(v);
const str=(v,max=2048)=>typeof v==='string' && v.length>0 && v.length<=max;
const fail=msg=>{throw new Error(msg)};
const goodSource=s=> record(s)&&str(s.source)&&(s.line==null||Number.isSafeInteger(s.line)&&s.line>0)&&(s.document==null||Number.isSafeInteger(s.document)&&s.document>=0);
const pickSource=({source,line,document})=>({source,line:line??null,document:document??null});
function pickSide(side){
 if(!record(side)||!('winner' in side)||side.winner!==null&&!goodSource(side.winner)||!Array.isArray(side.shadowed)||side.shadowed.length>512||!side.shadowed.every(goodSource))fail('badSchema');
 return {winner:side.winner&&pickSource(side.winner),shadowed:side.shadowed.map(pickSource)};
}
function validate(obj){
 if(!record(obj)||obj.schemaVersion!==1||!str(obj.engine,80)||!/^spring-boot\/[a-zA-Z0-9][a-zA-Z0-9.+-]*$/.test(obj.engine)||!includes(obj.result,['OK','RULE_FAILED','UNKNOWN']))fail('badSchema');
 if(obj.result==='UNKNOWN'){
   if(!str(obj.code,250)||(obj.rows!==undefined&&(!Array.isArray(obj.rows)||obj.rows.length)))fail('badSchema');
   return {engine:obj.engine,result:obj.result,code:obj.code,side:obj.side==='comparison'?'comparisonSide':includes(obj.side,['before','after','both','input'])?obj.side:'unknown',rows:[]};
 }
 if(!Array.isArray(obj.rows))fail('badSchema');if(obj.rows.length>2000)fail('tooBig');
 const seen=new Set();
 const rows=obj.rows.map(r=>{
  if(!record(r)||!str(r.key)||!includes(r.status,states)||typeof r.valueChanged!=='boolean'||typeof r.winnerChanged!=='boolean')fail('badSchema');
  if(seen.has(r.key))fail('badSchema');seen.add(r.key);
  const before=pickSide(r.before),after=pickSide(r.after),a=before.winner,b=after.winner;
  const sourceChanged=Boolean(a)!==Boolean(b)||(a&&b&&(a.source!==b.source||a.document!==b.document));
  const status=a==null?(b==null?'ABSENT':'ADDED'):(b==null?'REMOVED':r.valueChanged?(sourceChanged?'VALUE_AND_SOURCE_CHANGED':'VALUE_CHANGED'):(sourceChanged?'SOURCE_CHANGED':'UNCHANGED'));
  if(status!==r.status||Boolean(sourceChanged)!==r.winnerChanged||(!a||!b)&&r.valueChanged!==Boolean(a||b))fail('badSchema');
  let rule=null;
  if(r.rule!=null){
   if(!record(r.rule)||!str(r.rule.expected)||!(r.rule.actual===null||str(r.rule.actual))||!includes(r.rule.result,['PASS','FAIL']))fail('badSchema');
   if(r.rule.actual!==(b?.source??null)||(r.rule.result==='PASS')!==(r.rule.expected===r.rule.actual))fail('badSchema');
   rule={expected:r.rule.expected,actual:r.rule.actual,result:r.rule.result};
  }
  return {key:r.key,status:r.status,valueChanged:r.valueChanged,winnerChanged:r.winnerChanged,before,after,rule};
 });
 if((obj.result==='RULE_FAILED')!==rows.some(r=>r.rule?.result==='FAIL'))fail('badSchema');
 return {engine:obj.engine,result:obj.result,rows};
}
let lang='en',report=example,loaded=false,group='all',limit=35,loadToken=0,noticeKey='',noticeError=false,copyTimer;
const t=k=>I18N[lang][k]??I18N.en[k];
function announce(key,error=false){noticeKey=key;noticeError=error;const node=$('notice');node.hidden=!key;node.classList.toggle('error',error);node.textContent=key?t(key):''}
const matches=(r,k)=>k==='all'||k==='origins'&&r.winnerChanged||k==='values'&&r.valueChanged||k==='failures'&&r.rule?.result==='FAIL';
function srcLabel(s){return s?s.source+(s.document!==null&&s.document!==undefined?' · '+t('doc')+' '+s.document:'')+(s.line!==null&&s.line!==undefined?' · '+t('line')+' '+s.line:''):t('none')}
function lane(side,title){
 const box=el('div');box.append(el('b',t(title)),el('code',srcLabel(side.winner)));
 if(side.shadowed.length){box.append(el('p',t('shadow')));const list=el('ul');for(const s of side.shadowed)list.append(el('li',srcLabel(s)));box.append(list)}
 return box;
}
function drawRows(){
 const target=$('rows');const q=$('query').value.trim().toLowerCase();const rows=report.rows.filter(r=>matches(r,group)&&r.key.toLowerCase().includes(q));target.replaceChildren();
 for(const r of rows.slice(0,limit)){
  const d=el('details'),s=el('summary'),arrow=el('span','›','chev');arrow.setAttribute('aria-hidden','true');
  const kind=r.winnerChanged?'origin':r.valueChanged?'value':'';
  s.append(arrow,el('code',r.key),el('span',t(r.status),'status '+kind));d.append(s);
  const p=el('div',undefined,'row-detail'),lanes=el('div',undefined,'row-lanes');lanes.append(lane(r.before,'baseline'),lane(r.after,'candidate'));p.append(lanes);
  if(r.rule){const rule=el('p');rule.append(el('strong',t(r.rule.result==='PASS'?'pass':'fail')+' · '),document.createTextNode(t('rule')+': '),el('code',r.rule.expected),document.createTextNode(' · '+t('actual')+': '),el('code',r.rule.actual??t('none')));p.append(rule)}
  d.append(p);target.append(d);
 }
 if(!rows.length){target.append(el('p',t(report.result==='UNKNOWN'?'clear':'empty'),'empty'))}
 $('more').hidden=rows.length<=limit;
}
function draw(){
 $('engine-version').textContent=report.engine;
 $('report-name').textContent=t(loaded?'fileName':'demoName');$('reset').hidden=!loaded;$('example-picker').hidden=loaded;$('example-case').value=exampleKey;$('report-title').textContent=t(report.result==='UNKNOWN'?'sampleError':loaded?'fileTitle':exampleKey==='after'?'passTitle':'demoTitle');
 $('gate').textContent=t('gate'+report.result);$('gate').className='gate '+({OK:'pass',RULE_FAILED:'fail',UNKNOWN:'unknown'}[report.result]);
 $('report-hint').textContent=t(report.result==='UNKNOWN'?'unknownHint':loaded?'fileHint':exampleKey==='after'?'passHint':'demoHint');
 const metrics=$('metrics');metrics.replaceChildren();$('query').closest('label').hidden=report.result==='UNKNOWN';
 if(report.result==='UNKNOWN'){const p=el('p',undefined,'report-hint');p.append(document.createTextNode(t('errorCode')+': '),el('code',report.code),document.createTextNode(' · '+t('side')+': '+t(report.side)));metrics.append(p)}
 else{for(const k of groups){const count=report.rows.filter(r=>matches(r,k)).length;const b=el('button',undefined,'metric');b.type='button';b.setAttribute('aria-pressed',String(group===k));b.append(el('span',t(k)),el('b',String(count)));b.addEventListener('click',()=>{group=k;limit=35;for(const c of metrics.children)c.setAttribute('aria-pressed',String(c===b));drawRows()});metrics.append(b)}}
 drawRows();
}
function translate(){
 document.documentElement.lang={en:'en',zh:'zh-CN',ja:'ja'}[lang];document.title=t('title');document.querySelector('meta[name=description]').content=t('lede');
 for(const n of document.querySelectorAll('[data-t]'))n.textContent=t(n.dataset.t);
 for(const n of document.querySelectorAll('[data-attr]')){const [attr,key]=n.dataset.attr.split(':');n.setAttribute(attr,t(key))}
 $('language').value=lang;$('command').textContent=commands;announce(noticeKey,noticeError);draw();
}
const initial=new URLSearchParams(location.search).get('lang');if(['en','zh','ja'].includes(initial))lang=initial;
$('language').addEventListener('change',e=>{lang=e.target.value;translate();try{const url=new URL(location.href);url.searchParams.set('lang',lang);history.replaceState(null,'',url)}catch{/* Local file previews may restrict history. */}});
$('example-case').addEventListener('change',e=>{++loadToken;exampleKey=e.target.value;report=validate(REPORT_EXAMPLES[exampleKey]);group='all';limit=35;$('query').value='';announce('');draw()});
$('query').addEventListener('input',()=>{limit=35;drawRows()});$('more').addEventListener('click',()=>{limit+=35;drawRows()});
$('reset').addEventListener('click',()=>{++loadToken;exampleKey='drift';report=example;loaded=false;group='all';limit=35;$('query').value='';draw();announce('restored');$('report-file').focus()});
$('report-file').addEventListener('change',async e=>{
 const file=e.target.files?.[0];e.target.value='';if(!file)return;const tok=++loadToken;if(file.size>2*1024*1024){announce('tooBig',true);return}
 announce('opening');try{
  const bytes=new Uint8Array(await file.arrayBuffer());if(tok!==loadToken)return;
  // Windows PowerShell 5 may redirect native stdout to a UTF-16 file.
  const encoding=bytes[0]===255&&bytes[1]===254?'utf-16le':bytes[0]===254&&bytes[1]===255?'utf-16be':'utf-8';
  let data;try{data=JSON.parse(new TextDecoder(encoding,{fatal:true}).decode(bytes))}catch{fail('badJson')}
  const clean=validate(data);report=clean;loaded=true;group='all';limit=35;$('query').value='';draw();announce('opened');
 }catch(error){if(tok===loadToken)announce(includes(error?.message,['badJson','badSchema','tooBig'])?error.message:'readError',true)}
});
$('copy').addEventListener('click',async()=>{
 try{await navigator.clipboard.writeText(commands);$('copy').textContent=t('copied');clearTimeout(copyTimer);copyTimer=setTimeout(()=>{$('copy').textContent=t('copy')},2000)}
 catch{const r=document.createRange();r.selectNodeContents($('command'));const s=window.getSelection();s.removeAllRanges();s.addRange(r);$('copy').textContent=t('copyFail')}
});
translate();
