(function(){let e=document.createElement(`link`).relList;if(e&&e.supports&&e.supports(`modulepreload`))return;for(let e of document.querySelectorAll(`link[rel="modulepreload"]`))t(e);new MutationObserver(e=>{for(let n of e)if(n.type===`childList`)for(let e of n.addedNodes)e.tagName===`LINK`&&e.rel===`modulepreload`&&t(e)}).observe(document,{childList:!0,subtree:!0});function t(e){var t;if(e.ep)return;e.ep=!0;let n=(t={},e.integrity&&(t.integrity=e.integrity),e.referrerPolicy&&(t.referrerPolicy=e.referrerPolicy),t.credentials=e.crossOrigin===`use-credentials`?`include`:e.crossOrigin===`anonymous`?`omit`:`same-origin`,t);fetch(e.href,n)}})();function e(e,t,n){let r=e/255,i=t/255,a=n/255,o=Math.max(r,i,a),s=Math.min(r,i,a),c=(o+s)/2,l=0,u=0;if(o!==s){let e=o-s;switch(u=c>.5?e/(2-o-s):e/(o+s),o){case r:l=(i-a)/e+(i<a?6:0);break;case i:l=(a-r)/e+2;break;default:l=(r-i)/e+4}l/=6}return[l,u,c]}function t(e,t,n){if(t===0){let e=Math.round(n*255);return[e,e,e]}let r=(e,t,n)=>{let r=n;return r<0&&(r+=1),r>1&&--r,r<1/6?e+(t-e)*6*r:r<.5?t:r<2/3?e+(t-e)*(2/3-r)*6:e},i=n<.5?n*(1+t):n+t-n*t,a=2*n-i;return[Math.round(r(a,i,e+1/3)*255),Math.round(r(a,i,e)*255),Math.round(r(a,i,e-1/3)*255)]}function n(n){let[r,i,a]=e(n[0],n[1],n[2]);return t(r,Math.min(.84,Math.max(.56,i*1.15)),Math.min(.74,Math.max(.62,a)))}function r(e){let t=String(e||``).replace(`#`,``).trim();if(t.length!==6)return[56,189,248];let n=parseInt(t.slice(0,2),16),r=parseInt(t.slice(2,4),16),i=parseInt(t.slice(4,6),16);return[n,r,i].some(e=>Number.isNaN(e))?[56,189,248]:[n,r,i]}function i(t,r){try{let i=document.createElement(`canvas`);i.width=72,i.height=40;let a=i.getContext(`2d`,{willReadFrequently:!0});if(!a)return{dominantRgb:r,accentRgb:n(r)};a.drawImage(t,0,0,72,40);let{data:o}=a.getImageData(0,0,72,40),s=Array.from({length:24},()=>({weight:0,rSum:0,gSum:0,bSum:0}));for(let t=0;t<o.length;t+=4){let n=o[t],r=o[t+1],i=o[t+2];if(o[t+3]<200)continue;let[a,c,l]=e(n,r,i);if(l<.16||l>.85||c<.14)continue;let u=Math.min(23,Math.floor(a*24)),d=(.4+c*1.6)*(1-Math.abs(l-.52));s[u].weight+=d,s[u].rSum+=n*d,s[u].gSum+=r*d,s[u].bSum+=i*d}let c=s[0];for(let e of s)e.weight>c.weight&&(c=e);if(c.weight<=0)return{dominantRgb:r,accentRgb:n(r)};let l=[Math.round(c.rSum/c.weight),Math.round(c.gSum/c.weight),Math.round(c.bSum/c.weight)];return{dominantRgb:l,accentRgb:n(l)}}catch{return{dominantRgb:r,accentRgb:n(r)}}}function a(e,t){let n=[22,28,42];return[Math.round(n[0]*(1-t)+e[0]*t),Math.round(n[1]*(1-t)+e[1]*t),Math.round(n[2]*(1-t)+e[2]*t)]}function o(e,t,n=1){let r=document.documentElement,i=Number(n),o=Math.max(0,Math.min(2,Number.isFinite(i)?i:1)),s=a(e,.12*o),c=a(e,.15*o),l=a(e,.18*o);r.style.setProperty(`--accent-rgb`,`${t[0]}, ${t[1]}, ${t[2]}`),r.style.setProperty(`--accent-color`,`rgb(${t[0]}, ${t[1]}, ${t[2]})`),r.style.setProperty(`--dominant-rgb`,`${e[0]}, ${e[1]}, ${e[2]}`),r.style.setProperty(`--card-glass-rgb`,`${s[0]}, ${s[1]}, ${s[2]}`),r.style.setProperty(`--card-glass-bg`,`rgba(${s[0]}, ${s[1]}, ${s[2]}, var(--card-bg-alpha, 0.78))`),r.style.setProperty(`--ticker-glass-rgb`,`${c[0]}, ${c[1]}, ${c[2]}`),r.style.setProperty(`--row-divider`,`rgba(${Math.min(255,l[0]+68)}, ${Math.min(255,l[1]+74)}, ${Math.min(255,l[2]+84)}, 0.65)`)}var s=[{id:`desert-sunrise`,name:`شروق وادي أريحا`,location:`جبال أريحا والبحر الميت`,url:`src/assets/images/wallpaper_desert_sunrise_1796509235907.jpg`,fallbackAccent:[224,158,72]},{id:`emerald-valley`,name:`وادي الزيتون الضبابي`,location:`تلال المتوسط الخضراء`,url:`src/assets/images/wallpaper_emerald_valley_1796509235868.jpg`,fallbackAccent:[110,186,134]},{id:`twilight-coast`,name:`شفق الساحل الأزرق`,location:`منحدرات البحر المتوسط`,url:`src/assets/images/wallpaper_twilight_coast_1796509236364.jpg`,fallbackAccent:[88,168,228]},{id:`alpine-dusk`,name:`غسق البحيرة الجبلية`,location:`قمم المرتفعات عند الغروب`,url:`src/assets/images/wallpaper_alpine_dusk_1796509236632.jpg`,fallbackAccent:[212,128,146]}],c={jericho:{id:`jericho`,name:`أريحا`,prayers:[{id:`fajr`,name:`الفجر`,adhan:`5:04 ص`,iqama:`5:24 ص`,minutes:304,iqamaDelay:20},{id:`sunrise`,name:`الشروق`,adhan:`6:23 ص`,iqama:`—`,minutes:383,iqamaDelay:0},{id:`dhuhr`,name:`الظهر`,adhan:`11:36 ص`,iqama:`11:51 ص`,minutes:696,iqamaDelay:15},{id:`asr`,name:`العصر`,adhan:`2:15 م`,iqama:`2:35 م`,minutes:855,iqamaDelay:20},{id:`maghrib`,name:`المغرب`,adhan:`4:33 م`,iqama:`4:43 م`,minutes:993,iqamaDelay:10},{id:`isha`,name:`العشاء`,adhan:`5:56 م`,iqama:`6:11 م`,minutes:1076,iqamaDelay:15}],weather:{currentTemp:19,feelsLike:17,condition:`غائم`,icon:`cloudy`,high:19,low:14,humidity:66,windSpeed:17,hourly:[{time:`3 م`,temp:18,rain:5,icon:`cloudy`},{time:`4 م`,temp:18,rain:3,icon:`cloudy`},{time:`5 م`,temp:17,rain:3,icon:`partly`},{time:`6 م`,temp:17,rain:0,icon:`partly`},{time:`7 م`,temp:15,rain:0,icon:`night`},{time:`8 م`,temp:15,rain:0,icon:`night`},{time:`9 م`,temp:15,rain:3,icon:`night`},{time:`10 م`,temp:15,rain:5,icon:`cloudy`},{time:`11 م`,temp:15,rain:3,icon:`cloudy`},{time:`12 ص`,temp:14,rain:0,icon:`night`},{time:`1 ص`,temp:14,rain:5,icon:`night`},{time:`2 ص`,temp:15,rain:5,icon:`night`}],fiveDay:[{day:`اليوم`,condition:`غائم`,icon:`cloudy`,high:19,low:14,rain:`18%`,sun:`6:23 ص / 4:33 م`},{day:`غداً`,condition:`مطر خفيف`,icon:`rain`,high:18,low:14,rain:`45%`,sun:`6:24 ص / 4:33 م`},{day:`الاثنين`,condition:`غائم جزئياً`,icon:`partly`,high:19,low:14,rain:`23%`,sun:`6:24 ص / 4:33 م`},{day:`الثلاثاء`,condition:`زخات متفرقة`,icon:`rain`,high:16,low:10,rain:`25%`,sun:`6:25 ص / 4:33 م`},{day:`الأربعاء`,condition:`مشمس لطيف`,icon:`sun`,high:21,low:13,rain:`5%`,sun:`6:26 ص / 4:34 م`}]}},jerusalem:{id:`jerusalem`,name:`القدس`,prayers:[{id:`fajr`,name:`الفجر`,adhan:`5:06 ص`,iqama:`5:26 ص`,minutes:306,iqamaDelay:20},{id:`sunrise`,name:`الشروق`,adhan:`6:25 ص`,iqama:`—`,minutes:385,iqamaDelay:0},{id:`dhuhr`,name:`الظهر`,adhan:`11:38 ص`,iqama:`11:53 ص`,minutes:698,iqamaDelay:15},{id:`asr`,name:`العصر`,adhan:`2:16 م`,iqama:`2:36 م`,minutes:856,iqamaDelay:20},{id:`maghrib`,name:`المغرب`,adhan:`4:34 م`,iqama:`4:44 م`,minutes:994,iqamaDelay:10},{id:`isha`,name:`العشاء`,adhan:`5:57 م`,iqama:`6:12 م`,minutes:1077,iqamaDelay:15}],weather:{currentTemp:14,feelsLike:12,condition:`غائم بارد`,icon:`cloudy`,high:15,low:9,humidity:72,windSpeed:21,hourly:[{time:`3 م`,temp:14,rain:10,icon:`cloudy`},{time:`4 م`,temp:13,rain:15,icon:`cloudy`},{time:`5 م`,temp:12,rain:10,icon:`partly`},{time:`6 م`,temp:11,rain:5,icon:`night`},{time:`7 م`,temp:11,rain:5,icon:`night`},{time:`8 م`,temp:10,rain:0,icon:`night`},{time:`9 م`,temp:10,rain:0,icon:`night`},{time:`10 م`,temp:10,rain:5,icon:`cloudy`},{time:`11 م`,temp:9,rain:10,icon:`cloudy`},{time:`12 ص`,temp:9,rain:10,icon:`night`},{time:`1 ص`,temp:9,rain:5,icon:`night`},{time:`2 ص`,temp:9,rain:5,icon:`night`}],fiveDay:[{day:`اليوم`,condition:`غائم بارد`,icon:`cloudy`,high:15,low:9,rain:`22%`,sun:`6:25 ص / 4:34 م`},{day:`غداً`,condition:`أمطار متفرقة`,icon:`rain`,high:13,low:8,rain:`60%`,sun:`6:26 ص / 4:34 م`},{day:`الاثنين`,condition:`غائم جزئياً`,icon:`partly`,high:14,low:9,rain:`20%`,sun:`6:26 ص / 4:34 م`},{day:`الثلاثاء`,condition:`ماطر أحياناً`,icon:`rain`,high:12,low:7,rain:`50%`,sun:`6:27 ص / 4:34 م`},{day:`الأربعاء`,condition:`صافٍ وبارد`,icon:`sun`,high:16,low:9,rain:`5%`,sun:`6:28 ص / 4:35 م`}]}},ramallah:{id:`ramallah`,name:`رام الله`,prayers:[{id:`fajr`,name:`الفجر`,adhan:`5:06 ص`,iqama:`5:26 ص`,minutes:306,iqamaDelay:20},{id:`sunrise`,name:`الشروق`,adhan:`6:25 ص`,iqama:`—`,minutes:385,iqamaDelay:0},{id:`dhuhr`,name:`الظهر`,adhan:`11:38 ص`,iqama:`11:53 ص`,minutes:698,iqamaDelay:15},{id:`asr`,name:`العصر`,adhan:`2:15 م`,iqama:`2:35 م`,minutes:855,iqamaDelay:20},{id:`maghrib`,name:`المغرب`,adhan:`4:33 م`,iqama:`4:43 م`,minutes:993,iqamaDelay:10},{id:`isha`,name:`العشاء`,adhan:`5:56 م`,iqama:`6:11 م`,minutes:1076,iqamaDelay:15}],weather:{currentTemp:13,feelsLike:11,condition:`ضباب خفيف`,icon:`cloudy`,high:14,low:8,humidity:78,windSpeed:24,hourly:[{time:`3 م`,temp:13,rain:15,icon:`cloudy`},{time:`4 م`,temp:12,rain:20,icon:`cloudy`},{time:`5 م`,temp:11,rain:15,icon:`partly`},{time:`6 م`,temp:10,rain:10,icon:`night`},{time:`7 م`,temp:10,rain:5,icon:`night`},{time:`8 م`,temp:9,rain:5,icon:`night`},{time:`9 م`,temp:9,rain:5,icon:`night`},{time:`10 م`,temp:9,rain:10,icon:`cloudy`},{time:`11 م`,temp:8,rain:10,icon:`cloudy`},{time:`12 ص`,temp:8,rain:10,icon:`night`},{time:`1 ص`,temp:8,rain:5,icon:`night`},{time:`2 ص`,temp:8,rain:5,icon:`night`}],fiveDay:[{day:`اليوم`,condition:`ضباب خفيف`,icon:`cloudy`,high:14,low:8,rain:`25%`,sun:`6:25 ص / 4:33 م`},{day:`غداً`,condition:`أمطار متقطعة`,icon:`rain`,high:12,low:7,rain:`65%`,sun:`6:26 ص / 4:33 م`},{day:`الاثنين`,condition:`غائم جزئياً`,icon:`partly`,high:14,low:8,rain:`20%`,sun:`6:26 ص / 4:33 م`},{day:`الثلاثاء`,condition:`بارد وماطر`,icon:`rain`,high:11,low:6,rain:`55%`,sun:`6:27 ص / 4:33 م`},{day:`الأربعاء`,condition:`مشمس لطيف`,icon:`sun`,high:15,low:8,rain:`10%`,sun:`6:28 ص / 4:34 م`}]}},gaza:{id:`gaza`,name:`غزة`,prayers:[{id:`fajr`,name:`الفجر`,adhan:`5:08 ص`,iqama:`5:28 ص`,minutes:308,iqamaDelay:20},{id:`sunrise`,name:`الشروق`,adhan:`6:26 ص`,iqama:`—`,minutes:386,iqamaDelay:0},{id:`dhuhr`,name:`الظهر`,adhan:`11:40 ص`,iqama:`11:55 ص`,minutes:700,iqamaDelay:15},{id:`asr`,name:`العصر`,adhan:`2:19 م`,iqama:`2:39 م`,minutes:859,iqamaDelay:20},{id:`maghrib`,name:`المغرب`,adhan:`4:37 م`,iqama:`4:47 م`,minutes:997,iqamaDelay:10},{id:`isha`,name:`العشاء`,adhan:`6:00 م`,iqama:`6:15 م`,minutes:1080,iqamaDelay:15}],weather:{currentTemp:20,feelsLike:19,condition:`غائم جزئياً`,icon:`partly`,high:21,low:15,humidity:68,windSpeed:19,hourly:[{time:`3 م`,temp:20,rain:10,icon:`partly`},{time:`4 م`,temp:19,rain:10,icon:`cloudy`},{time:`5 م`,temp:18,rain:5,icon:`partly`},{time:`6 م`,temp:18,rain:5,icon:`night`},{time:`7 م`,temp:17,rain:0,icon:`night`},{time:`8 م`,temp:17,rain:0,icon:`night`},{time:`9 م`,temp:16,rain:5,icon:`night`},{time:`10 م`,temp:16,rain:5,icon:`cloudy`},{time:`11 م`,temp:16,rain:10,icon:`cloudy`},{time:`12 ص`,temp:15,rain:10,icon:`night`},{time:`1 ص`,temp:15,rain:5,icon:`night`},{time:`2 ص`,temp:15,rain:5,icon:`night`}],fiveDay:[{day:`اليوم`,condition:`غائم جزئياً`,icon:`partly`,high:21,low:15,rain:`15%`,sun:`6:26 ص / 4:37 م`},{day:`غداً`,condition:`زخات خفيفة`,icon:`rain`,high:20,low:14,rain:`40%`,sun:`6:27 ص / 4:37 م`},{day:`الاثنين`,condition:`معتدل وغائم`,icon:`cloudy`,high:21,low:15,rain:`20%`,sun:`6:27 ص / 4:37 م`},{day:`الثلاثاء`,condition:`مطر متفرق`,icon:`rain`,high:19,low:13,rain:`35%`,sun:`6:28 ص / 4:37 م`},{day:`الأربعاء`,condition:`مشمس ودافئ`,icon:`sun`,high:22,low:14,rain:`5%`,sun:`6:29 ص / 4:38 م`}]}}},l=[{id:`sports`,label:`أخبار الرياضة`,items:[{headline:`ريال مدريد يمدد عقد فالفيردي حتى يونيو 2031 لتعزيز خط الوسط`,source:`ريال مدريد · كووورة`,time:`منذ ساعتين`,readTime:`دقيقتان`,summary:`أعلن نادي ريال مدريد توصله لاتفاق رسمي مع نجم خط الوسط الأوروغوياني فيديريكو فالفيردي لتمديد عقده طويل الأمد حتى صيف عام 2031، مع تحسين القيمة التعاقدية وتثبيت الشرط الجزائي ضمن خطة الحفاظ على ركائز الفريق الشابة.`,bullets:[`العقد الجديد يمتد لستة مواسم إضافية ويضع اللاعب ضمن قادة الفريق المستقبليين.`,`فالفيردي خاض جميع مباريات الموسم الحالي أساسياً بمعدل جري هو الأعلى في الليغا.`,`الجهاز الفني يعوّل على جاهزيته البدنية قبل مواجهة أتلتيك بلباو المرتقبة.`]},{headline:`برشلونة يحقق فوزاً عريضاً في الجولة الخامسة عشرة وينفرد بالصدارة`,source:`بي إن سبورتس`,time:`منذ 4 ساعات`,readTime:`3 دقائق`,summary:`واصل برشلونة سلسلة انتصاراته في الدوري الإسباني بعد تفوقه بثلاثية نظيفة في ملعبه، ليرفع رصيده إلى 42 نقطة مع أداء هجومي متوازن اعتمد على الضغط العالي وتبادل المراكز بين الأجنحة.`,bullets:[`الفريق سجل 11 هدفاً في آخر 4 مباريات محلية دون استقبال أهداف في الشوط الثاني.`,`تألق لافت لخط الوسط في استعادة الكرة خلال الثلث الهجومي.`]},{headline:`صلاح يقود ليفربول للابتعاد في قمة الدوري الإنجليزي قبل جولة منتصف الأسبوع`,source:`سكاي سبورتس عربية`,time:`منذ 6 ساعات`,readTime:`دقيقتان`,summary:`سجل النجم المصري محمد صلاح هدفاً وصنع آخر ليحسم ليفربول مواجهة صعبة خارج الديار، مؤكداً صدارته لجدول المساهمين التهديفيين هذا الموسم.`,bullets:[`صلاح وصل إلى 24 مساهمة تهديفية في المسابقة المحلية حتى الآن.`,`ليفربول يستعد لخوض اختبار أوروبي حاسم منتصف الأسبوع المقبل.`]}]},{id:`palestine`,label:`أخبار فلسطين`,items:[{headline:`انطلاق موسم قطف الحمضيات والتمور في أريحا والأغوار وسط إقبال على الأسواق المحلية`,source:`وفا · الاقتصاد المحلي`,time:`منذ ساعة`,readTime:`دقيقتان`,summary:`شهدت بساتين أريحا والأغوار حركة زراعية نشطة مع ذروة موسم الحمضيات والتمور، وسط مطالبات بدعم المزارعين وتوسيع قنوات التصدير المباشر للأسواق العربية والإقليمية.`,bullets:[`جودة المحاصيل هذا الموسم مرتفعة بفضل اعتدال درجات الحرارة في الأغوار.`,`تنظيم معارض تسويقية أسبوعية لدعم المنتجات الزراعية الوطنية.`]},{headline:`مشاريع الطاقة الشمسية في الضفة تتوسع لتغطية احتياجات البلديات والمدارس`,source:`الأيام · طاقة وتنمية`,time:`منذ 3 ساعات`,readTime:`3 دقائق`,summary:`أنهت عدة هيئات محلية تركيب منظومات طاقة شمسية جديدة على أسطح المدارس والمرافق العامة بهدف خفض فاتورة الكهرباء وتحقيق استدامة تشغيلية خلال ساعات الذروة.`,bullets:[`المشروع يغطي 18 مرفقاً تعليمياً وصحياً في المرحلة الأولى.`,`تقديرات بتوفير نحو 35% من تكاليف الطاقة السنوية للمجالس البلدية.`]},{headline:`الأرصاد الجوية: أجواء غائمة وماطرة على فترات خلال اليومين القادمين وانخفاض ملموس ليلاً`,source:`الأرصاد الفلسطينية`,time:`منذ 5 ساعات`,readTime:`دقيقة واحدة`,summary:`تتأثر البلاد بمنخفض جوي مصحوب بكتلة هوائية باردة نسبياً، مع فرص لهطول أمطار متفرقة على المناطق الشمالية والوسطى ورياح غربية معتدلة تنشط أحياناً.`,bullets:[`درجات الحرارة في أريحا والأغوار تتراوح نهاراً حول 18°–19° مئوية.`,`دعوات لتوخي الحذر على الطرق الجبلية أثناء تشكل الضباب الليلي.`]}]},{id:`tech`,label:`أخبار التقنية`,items:[{headline:`تحديثات جديدة لمنظومات التلفاز الذكي تركز على استجابة الأوامر الصوتية العربية`,source:`عالم التقنية`,time:`منذ ساعتين`,readTime:`3 دقائق`,summary:`كشفت شركات تطوير واجهات التلفاز الذكي عن محركات معالجة محلية أسرع للأوامر الصوتية باللهجات العربية، مما يقلص زمن الاستجابة ويوفر بحثاً فورياً داخل التطبيقات.`,bullets:[`تحسن دقة التعرف الصوتي بنسبة 28% في البيئات المنزلية.`,`دعم أوسع للتنقل عبر جهاز التحكم التقليدي وواجهات التباين العالي.`]},{headline:`معالجات الشاشات الجديدة ترفع كفاءة التباين التلقائي وتخفض استهلاك الطاقة`,source:`البوابة العربية للأخبار التقنية`,time:`منذ 5 ساعات`,readTime:`دقيقتان`,summary:`أعلنت شركات تصنيع الشاشات عن جيل جديد من وحدات المعالجة الضوئية القادرة على موازنة السطوع حسب إضاءة الغرفة دون التأثير على دقة الألوان السينمائية.`,bullets:[`انخفاض استهلاك الطاقة بنسبة 22% في وضع المشاهدة الليلية.`,`حماية أفضل للعين عند المشاهدة الممتدة في الغرف المظلمة.`]},{headline:`انتشار شبكات Wi-Fi 7 يرفع سرعات البث المنزلي بدقة 4K و8K دون تقطيع`,source:`تك عربي`,time:`منذ 7 ساعات`,readTime:`دقيقتان`,summary:`بدأت أجهزة التوجيه المنزلية الداعمة لمعيار Wi-Fi 7 بالوصول إلى شرائح أوسع من المستخدمين، ما يتيح بثاً مستقراً لعدة شاشات عالية الدقة في وقت واحد.`,bullets:[`زمن تأخير منخفض للغاية يدعم تطبيقات الألعاب السحابية على التلفاز.`,`تبديل ذكي تلقائي بين الترددات لتفادي الازدحام اللاسلكي.`]}]},{id:`world`,label:`أخبار العالم`,items:[{headline:`الأسواق العالمية تترقب بيانات التضخم وسط استقرار نسبي في أسعار الذهب والطاقة`,source:`الجزيرة اقتصاد`,time:`منذ ساعة`,readTime:`3 دقائق`,summary:`سجلت تداولات نهاية الأسبوع تحركات حذرة في المؤشرات الرئيسية مع ترقب المستثمرين لقرارات البنوك المركزية المقبلة بشأن أسعار الفائدة، بينما حافظ الذهب على مستوياته فوق 2640 دولاراً للأونصة.`,bullets:[`المستثمرون يراقبون تقارير النمو والتوظيف الصادرة مطلع الأسبوع.`,`استقرار نسبي في أسعار خام برنت قرب 72.40 دولاراً للبرميل.`]},{headline:`توقعات نمو قياسي لقطاع السياحة الشتوية في الوجهات الدافئة بالشرق الأوسط`,source:`العربي الجديد`,time:`منذ 4 ساعات`,readTime:`دقيقتان`,summary:`أشارت تقارير السفر الدولية إلى ارتفاع حجوزات الشتاء نحو المدن والمناطق ذات المناخ المعتدل، مدفوعة بزيادة الرحلات المباشرة والبرامج الثقافية والتراثية.`,bullets:[`نمو بنسبة 14% في الإقبال على الوجهات الأثرية والبيئية.`,`تحسن في خدمات النقل الرقمي والحجز المسبق.`]},{headline:`مبادرات دولية جديدة لتوسيع الربط الكهربائي النظيف وتقليل الفاقد في الشبكات`,source:`رويترز عربي`,time:`منذ 8 ساعات`,readTime:`دقيقتان`,summary:`اتفق عدد من الدول على تسريع مشاريع الربط الشبكي للطاقة المتجددة بهدف تبادل الفائض الكهربائي خلال فترات الذروة الموسمية وتعزيز أمن الإمدادات.`,bullets:[`تخصيص تمويلات لدراسة كابلات نقل عالية الجهد ومنخفضة الفاقد.`,`إطلاق المنصات الرقمية لمراقبة الأحمال بالزمن الحقيقي.`]}]}],u={laliga:{id:`laliga`,name:`ترتيب الدوري الإسباني`,standings:[{rank:1,team:`برشلونة`,played:15,won:13,draw:3,lost:0,gd:`+28`,points:42},{rank:2,team:`ريال مدريد`,played:15,won:11,draw:3,lost:1,gd:`+21`,points:36},{rank:3,team:`أتلتيكو مدريد`,played:15,won:10,draw:4,lost:1,gd:`+17`,points:34},{rank:4,team:`ريال بيتيس`,played:14,won:8,draw:3,lost:3,gd:`+9`,points:27},{rank:5,team:`إشبيلية`,played:14,won:6,draw:4,lost:4,gd:`+3`,points:22},{rank:6,team:`فياريال`,played:14,won:6,draw:3,lost:5,gd:`+2`,points:21},{rank:7,team:`أتلتيك بلباو`,played:14,won:5,draw:5,lost:4,gd:`+4`,points:20},{rank:8,team:`ريال سوسيداد`,played:14,won:5,draw:4,lost:5,gd:`+1`,points:19},{rank:9,team:`جيرونا`,played:14,won:5,draw:3,lost:6,gd:`-2`,points:18},{rank:10,team:`أوساسونا`,played:14,won:4,draw:5,lost:5,gd:`-3`,points:17}]},epl:{id:`epl`,name:`ترتيب الدوري الإنجليزي`,standings:[{rank:1,team:`ليفربول`,played:14,won:11,draw:2,lost:1,gd:`+20`,points:35},{rank:2,team:`تشيلسي`,played:14,won:8,draw:4,lost:2,gd:`+16`,points:28},{rank:3,team:`أرسنال`,played:14,won:8,draw:4,lost:2,gd:`+14`,points:28},{rank:4,team:`مانشستر سيتي`,played:14,won:8,draw:2,lost:4,gd:`+7`,points:26},{rank:5,team:`برايتون`,played:14,won:6,draw:5,lost:3,gd:`+4`,points:23},{rank:6,team:`نوتينغهام فورست`,played:14,won:6,draw:4,lost:4,gd:`+2`,points:22},{rank:7,team:`أستون فيلا`,played:14,won:6,draw:4,lost:4,gd:`0`,points:22},{rank:8,team:`نيوكاسل يونايتد`,played:14,won:5,draw:5,lost:4,gd:`+1`,points:20}]}},d=[{id:`m1`,home:`أتلتيك بلباو`,away:`ريال مدريد`,league:`الدوري الإسباني · الجولة 16`,status:`قادمة`,displayTime:`الأحد · 5:15 م`,scoreOrTime:`الأحد 5:15 م`,channel:`beIN Sports 1`,commentator:`حفيظ دراجي`,stadium:`سان ماميس`},{id:`m2`,home:`برشلونة`,away:`ريال بيتيس`,league:`الدوري الإسباني · الجولة 16`,status:`مباشر`,displayTime:`الآن · الشوط الثاني (68')`,scoreOrTime:`2 - 1`,channel:`beIN Sports 3`,commentator:`عصام الشوالي`,stadium:`مونتجويك الأولمبي`},{id:`m3`,home:`ليفربول`,away:`إيفرتون`,league:`الدوري الإنجليزي`,status:`قادمة`,displayTime:`غداً · 2:30 م`,scoreOrTime:`غداً 2:30 م`,channel:`beIN Sports 1`,commentator:`خليل البلوشي`,stadium:`غوديسون بارك`},{id:`m4`,home:`مانشستر سيتي`,away:`أرسنال`,league:`الدوري الإنجليزي`,status:`قادمة`,displayTime:`الاثنين · 9:45 م`,scoreOrTime:`الاثنين 9:45 م`,channel:`beIN Sports 2`,commentator:`علي سعيد الكعبي`,stadium:`ملعب الاتحاد`},{id:`m5`,home:`أتلتيكو مدريد`,away:`إشبيلية`,league:`الدوري الإسباني · الجولة 16`,status:`قادمة`,displayTime:`الأحد · 10:00 م`,scoreOrTime:`الأحد 10:00 م`,channel:`beIN Sports 3`,commentator:`عامر الخوذيري`,stadium:`سيفيتاس ميتروبوليتانو`},{id:`m6`,home:`منتخب فلسطين (الفدائي)`,away:`منتخب الأردن (النشامى)`,league:`تصفيات كأس العالم 2026`,status:`قادمة`,displayTime:`الخميس · 6:00 م`,scoreOrTime:`الخميس 6:00 م`,channel:`beIN Sports 6 · الكأس HD`,commentator:`باسم الزير`,stadium:`استاد عمان الدولي`},{id:`m7`,home:`الهلال`,away:`النصر`,league:`دوري روشن السعودي · ديربي الرياض`,status:`قادمة`,displayTime:`الجمعة · 8:30 م`,scoreOrTime:`الجمعة 8:30 م`,channel:`SSC 1 HD`,commentator:`فارس عوض`,stadium:`المملكة أرينا`},{id:`m8`,home:`الأهلي المصري`,away:`الزمالك`,league:`الدوري المصري الممتاز · القمة`,status:`قادمة`,displayTime:`السبت · 7:00 م`,scoreOrTime:`السبت 7:00 م`,channel:`أون تايم سبورتس 1`,commentator:`مدحت شلبي`,stadium:`استاد القاهرة الدولي`},{id:`m9`,home:`جبل المكبر`,away:`شباب الخليل`,league:`دوري المحترفين الفلسطيني`,status:`قادمة`,displayTime:`الجمعة · 4:00 م`,scoreOrTime:`الجمعة 4:00 م`,channel:`فلسطين الرياضية`,commentator:`إيهاب أبو مرخية`,stadium:`استاد فيصل الحسيني`}],f={PS:{national:{name:`منتخب فلسطين (الفدائي)`,coach:`مكرم دبدوب`,stadium:`استاد فيصل الحسيني الدولي`,captain:`مصعب البطاط`,league:`تصفيات كأس العالم 2026 وآسيا`,confederation:`الاتحاد الآسيوي لكرة القدم (AFC)`,emblem:`🇵🇸`},clubs:[`شباب الخليل`,`جبل المكبر`,`هلال القدس`,`أهلي الخليل`,`شباب الظاهرية`,`شباب رفح`,`خدمات رفح`,`مركز شباب بلاطة`,`ثقافي طولكرم`,`ترجي واد النيص`]},SA:{national:{name:`منتخب السعودية (الأخضر)`,coach:`هيرفي رينارد`,stadium:`مدينة الملك عبد الله الرياضية (الجوهرة)`,captain:`سالم الدوسري`,league:`تصفيات كأس العالم 2026 وآسيا`,confederation:`الاتحاد الآسيوي لكرة القدم (AFC)`,emblem:`🇸🇦`},clubs:[`الهلال`,`النصر`,`الاتحاد`,`الأهلي السعودي`,`الشباب السعودي`,`الاتفاق`,`التعاون`,`القادسية السعودي`]},EG:{national:{name:`منتخب مصر (الفراعنة)`,coach:`حسام حسن`,stadium:`استاد القاهرة الدولي`,captain:`محمد صلاح`,league:`تصفيات كأس العالم 2026 وأمم أفريقيا`,confederation:`الاتحاد الأفريقي لكرة القدم (CAF)`,emblem:`🇪🇬`},clubs:[`الأهلي المصري`,`الزمالك`,`بيراميدز`,`المصري البورسعيدي`,`الإسماعيلي`,`الاتحاد السكندري`,`سيراميكا كليوباترا`]},JO:{national:{name:`منتخب الأردن (النشامى)`,coach:`جمال سلامي`,stadium:`ستاد عمان الدولي`,captain:`موسى التعمري`,league:`تصفيات كأس العالم 2026 وآسيا`,confederation:`الاتحاد الآسيوي لكرة القدم (AFC)`,emblem:`🇯🇴`},clubs:[`الوحدات`,`الفيصلي الأردني`,`الحسين إربد`,`الرمثا`,`شباب الأردن`,`الأهلي الأردني`]},MA:{national:{name:`منتخب المغرب (أسود الأطلس)`,coach:`وليد الركراكي`,stadium:`مركب محمد الخامس / الأمير مولاي عبد الله`,captain:`أشرف حكيمي`,league:`تصفيات كأس العالم 2026 وكأس أفريقيا`,confederation:`الاتحاد الأفريقي لكرة القدم (CAF)`,emblem:`🇲🇦`},clubs:[`الرجاء الرياضي`,`الوداد الرياضي`,`الجيش الملكي`,`نهضة بركان`,`اتحاد طنجة`,`الفتح الرباطي`]},DZ:{national:{name:`منتخب الجزائر (محاربو الصحراء)`,coach:`فلاديمير بيتكوفيتش`,stadium:`ملعب نيلسون مانديلا / 5 جويلية`,captain:`رياض محرز`,league:`تصفيات كأس العالم 2026 وكأس أفريقيا`,confederation:`الاتحاد الأفريقي لكرة القدم (CAF)`,emblem:`🇩🇿`},clubs:[`مولودية الجزائر`,`شباب بلوزداد`,`اتحاد العاصمة`,`شبيبة القبائل`,`وفاق سطيف`,`شباب قسنطينة`]},TN:{national:{name:`منتخب تونس (نسور قرطاج)`,coach:`قيس اليعقوبي`,stadium:`الملعب الأولمبي حمادي العقربي برادس`,captain:`يوسف المساكني`,league:`تصفيات كأس العالم 2026 وكأس أفريقيا`,confederation:`الاتحاد الأفريقي لكرة القدم (CAF)`,emblem:`🇹🇳`},clubs:[`الترجي الرياضي التونسي`,`النادي الإفريقي`,`النجم الرياضي الساحلي`,`النادي الرياضي الصفاقسي`,`الاتحاد المنستيري`]},IQ:{national:{name:`منتخب العراق (أسود الرافدين)`,coach:`خيسوس كاساس`,stadium:`ملعب البصرة الدولي (جذع النخلة)`,captain:`أيمن حسين`,league:`تصفيات كأس العالم 2026 وآسيا`,confederation:`الاتحاد الآسيوي لكرة القدم (AFC)`,emblem:`🇮🇶`},clubs:[`الزوراء`,`القوة الجوية`,`الشرطة العراقي`,`الطلبة`,`أربيل`,`النجف`]},AE:{national:{name:`منتخب الإمارات (الأبيض)`,coach:`باولو بينتو`,stadium:`استاد هزاع بن زايد`,captain:`علي مبخوت`,league:`تصفيات كأس العالم 2026 ودوري المحترفين`,confederation:`الاتحاد الآسيوي لكرة القدم (AFC)`,emblem:`🇦🇪`},clubs:[`العين`,`الوصل`,`شباب الأهلي دبي`,`الوحدة الإماراتي`,`الجزيرة`,`الشارقة`]},QA:{national:{name:`منتخب قطر (العنابي)`,coach:`تينتين ماركيز`,stadium:`استاد خليفة الدولي / لوسيل`,captain:`أكرم عفيف`,league:`تصفيات كأس العالم 2026 ودوري نجوم قطر`,confederation:`الاتحاد الآسيوي لكرة القدم (AFC)`,emblem:`🇶🇦`},clubs:[`السد`,`الدحيل`,`الريان`,`العربي القطري`,`الغرافة`,`الوكرة`]},KW:{national:{name:`منتخب الكويت (الأزرق)`,coach:`خوان أنطونيو بيتزي`,stadium:`استاد جابر الأحمد الدولي`,captain:`فهد الهاجري`,league:`تصفيات كأس العالم 2026 والدوري الكويتي`,confederation:`الاتحاد الآسيوي لكرة القدم (AFC)`,emblem:`🇰🇼`},clubs:[`القادسية الكويتي`,`الكويت`,`العربي الكويتي`,`السالمية`,`كاظمة`]}},p=[`ريال مدريد`,`برشلونة`,`أتلتيكو مدريد`,`ليفربول`,`مانشستر سيتي`,`أرسنال`,`مانشستر يونايتد`,`تشيلسي`,`بايرن ميونخ`,`بوروسيا دورتموند`,`باير ليفركوزن`,`باريس سان جيرمان`,`إنتر ميلان`,`ميلان`,`يوفنتوس`],m=[`منتخب الأرجنتين`,`منتخب البرازيل`,`منتخب فرنسا`,`منتخب إسبانيا`,`منتخب ألمانيا`,`منتخب إنجلترا`,`منتخب البرتغال`,`منتخب هولندا`,`منتخب إيطاليا`,`منتخب كرواتيا`,`منتخب اليابان`,`منتخب المغرب (أسود الأطلس)`],h=[{id:`laliga`,name:`الدوري الإسباني (LaLiga)`,country:`إسبانيا`},{id:`epl`,name:`الدوري الإنجليزي الممتاز (Premier League)`,country:`إنجلترا`},{id:`ucl`,name:`دوري أبطال أوروبا (UEFA Champions League)`,country:`أوروبا`},{id:`saudi`,name:`دوري روشن السعودي للمحترفين`,country:`السعودية`},{id:`egypt`,name:`الدوري المصري الممتاز`,country:`مصر`},{id:`palestine`,name:`دوري المحترفين الفلسطيني`,country:`فلسطين`},{id:`worldcup`,name:`تصفيات وبطولة كأس العالم 2026`,country:`دولي`}];function g(e,t=`PS`){let n=String(e||`ريال مدريد`).trim(),r={"ريال مدريد":{name:`ريال مدريد`,nickname:`الميرنغي · النادي الملكي`,type:`نادي عالمي`,country:`إسبانيا`,league:`الدوري الإسباني (LaLiga)`,stadium:`سانتياغو برنابيو · مدريد (85,000 متفرج)`,coach:`كارلو أنشيلوتي`,captain:`لوكا مودريتش · فيديريكو فالفيردي`,colors:`الأبيض الملكي الكلاسيكي`,honors:`15 دوري أبطال أوروبا (رقم قياسي) · 36 دوري إسباني · 5 كأس العالم للأندية`,form:[`فوز`,`فوز`,`تعادل`,`فوز`,`فوز`],rankText:`المركز 2 · 36 نقطة (فارق +21)`,nextMatch:{opponent:`أتلتيك بلباو`,competition:`الدوري الإسباني · الجولة 16`,date:`الأحد · 5:15 م`,stadium:`سان ماميس (بلباو)`,channel:`beIN Sports 1 HD`,commentator:`حفيظ دراجي`,countdown:`بعد 5 ساعات`},recentHeadline:`ريال مدريد يمدد عقد فالفيردي حتى يونيو 2031 ويعزز ثبات خط الوسط قبل مواجهة بلباو.`},برشلونة:{name:`برشلونة`,nickname:`البلوغرانا · العملاق الكتالوني`,type:`نادي عالمي`,country:`إسبانيا`,league:`الدوري الإسباني (LaLiga)`,stadium:`سبوتيفاي كامب نو / مونتجويك الأولمبي`,coach:`هانزي فليك`,captain:`مارك أندريه تير شتيغن · روبرت ليفاندوفسكي`,colors:`الأزرق والأحمر الكتالوني`,honors:`5 دوري أبطال أوروبا · 27 دوري إسباني · 31 كأس ملك إسبانيا`,form:[`فوز`,`فوز`,`فوز`,`فوز`,`تعادل`],rankText:`المركز 1 · متصدر الدوري بـ 42 نقطة (فارق +28)`,nextMatch:{opponent:`ريال بيتيس`,competition:`الدوري الإسباني · الجولة 16`,date:`الآن · الشوط الثاني (68')`,stadium:`مونتجويك الأولمبي`,channel:`beIN Sports 3 HD`,commentator:`عصام الشوالي`,countdown:`جارية الآن (2 - 1)`},recentHeadline:`برشلونة ينفرد بصدارة الليغا بعروض هجومية كاسحة وتألق لافت للأجنحة الشابة.`},ليفربول:{name:`ليفربول`,nickname:`الريدز (The Reds)`,type:`نادي عالمي`,country:`إنجلترا`,league:`الدوري الإنجليزي الممتاز (Premier League)`,stadium:`أنفيلد رود · ليفربول (61,000 متفرج)`,coach:`أرني سلوت`,captain:`فيرجيل فان دايك · محمد صلاح`,colors:`الأحمر الكامل`,honors:`6 دوري أبطال أوروبا · 19 دوري إنجليزي ممتاز`,form:[`فوز`,`فوز`,`فوز`,`تعادل`,`فوز`],rankText:`المركز 1 · متصدر البريميرليغ بـ 35 نقطة`,nextMatch:{opponent:`إيفرتون (ديربي الميرسيسايد)`,competition:`الدوري الإنجليزي الممتاز`,date:`غداً · 2:30 م`,stadium:`غوديسون بارك`,channel:`beIN Sports 1 HD`,commentator:`خليل البلوشي`,countdown:`غداً ظهراً`},recentHeadline:`محمد صلاح يواصل كتابة التاريخ مع ليفربول ويقود الفريق للابتعاد بالقمة الإنجليزية.`},"مانشستر سيتي":{name:`مانشستر سيتي`,nickname:`السيتيزنز (The Citizens)`,type:`نادي عالمي`,country:`إنجلترا`,league:`الدوري الإنجليزي الممتاز (Premier League)`,stadium:`استاد الاتحاد · مانشستر (53,400 متفرج)`,coach:`بيب غوارديولا`,captain:`كيفين دي بروين · إرلينغ هالاند`,colors:`السماوي والأبيض`,honors:`1 دوري أبطال أوروبا · 10 دوري إنجليزي · السداسية التاريخية`,form:[`فوز`,`خسارة`,`تعادل`,`فوز`,`فوز`],rankText:`المركز 4 · 26 نقطة`,nextMatch:{opponent:`أرسنال`,competition:`الدوري الإنجليزي الممتاز`,date:`الاثنين · 9:45 م`,stadium:`استاد الاتحاد`,channel:`beIN Sports 2 HD`,commentator:`علي سعيد الكعبي`,countdown:`بعد يومين`},recentHeadline:`غوارديولا يجدد التزامه مع السيتي ويعيد ضبط منظومة الضغط العالي قبل قمة أرسنال.`},أرسنال:{name:`أرسنال`,nickname:`الغانرز (The Gunners)`,type:`نادي عالمي`,country:`إنجلترا`,league:`الدوري الإنجليزي الممتاز (Premier League)`,stadium:`استاد الإمارات · لندن (60,700 متفرج)`,coach:`ميكيل أرتيتا`,captain:`مارتن أوديغارد · بوكايو ساكا`,colors:`الأحمر والأبيض`,honors:`13 دوري إنجليزي · 14 كأس الاتحاد الإنجليزي`,form:[`فوز`,`تعادل`,`فوز`,`فوز`,`خسارة`],rankText:`المركز 3 · 28 نقطة`,nextMatch:{opponent:`مانشستر سيتي`,competition:`الدوري الإنجليزي الممتاز`,date:`الاثنين · 9:45 م`,stadium:`استاد الاتحاد`,channel:`beIN Sports 2 HD`,commentator:`علي سعيد الكعبي`,countdown:`بعد يومين`},recentHeadline:`أرسنال يستعيد صلابته الدفاعية ويستعد لموقعة قمة الترتيب خارج الديار.`},الهلال:{name:`الهلال`,nickname:`الزعيم · الموج الأزرق`,type:`نادي محلي / عربي`,country:`المملكة العربية السعودية`,league:`دوري روشن السعودي للمحترفين`,stadium:`المملكة أرينا · الرياض (26,000 متفرج)`,coach:`جورجي جيسوس`,captain:`سالم الدوسري · روبن نيفيز`,colors:`الأزرق والأبيض الملكي`,honors:`4 دوري أبطال آسيا · 19 دوري سعودي للمحترفين`,form:[`فوز`,`فوز`,`فوز`,`فوز`,`فوز`],rankText:`المركز 1 · متصدر دوري روشن بالعلامة الكاملة`,nextMatch:{opponent:`النصر (ديربي الرياض الكبير)`,competition:`دوري روشن السعودي`,date:`الجمعة · 8:30 م`,stadium:`المملكة أرينا (الرياض)`,channel:`SSC 1 HD · ثمانية`,commentator:`فارس عوض`,countdown:`الجمعة القادمة`},recentHeadline:`الهلال يواصل سلسلة انتصاراته التاريخية ويستعد لديربي الرياض بكامل عناصره الأساسية.`},النصر:{name:`النصر`,nickname:`العالمي · فارس نجد`,type:`نادي محلي / عربي`,country:`المملكة العربية السعودية`,league:`دوري روشن السعودي للمحترفين`,stadium:`الأول بارك · الرياض (25,000 متفرج)`,coach:`ستيفانو بيولي`,captain:`كريستيانو رونالدو`,colors:`الأصفر والأزرق الناري`,honors:`9 دوري سعودي · 1 بطولة الأندية العربية · بطل السوبر الآسيوي`,form:[`فوز`,`فوز`,`تعادل`,`فوز`,`خسارة`],rankText:`المركز 2 · 32 نقطة`,nextMatch:{opponent:`الهلال`,competition:`دوري روشن السعودي`,date:`الجمعة · 8:30 م`,stadium:`المملكة أرينا`,channel:`SSC 1 HD`,commentator:`فارس عوض`,countdown:`الجمعة القادمة`},recentHeadline:`كريستيانو رونالدو يقود تدريبات النصر بحماس مضاعف لتقليص الفارق في صدارة الدوري.`},"الأهلي المصري":{name:`الأهلي المصري`,nickname:`نادي القرن الأفريقي · المارد الأحمر`,type:`نادي محلي / عربي`,country:`مصر`,league:`الدوري المصري الممتاز · دوري أبطال أفريقيا`,stadium:`استاد القاهرة الدولي (75,000 متفرج)`,coach:`مارسيل كولر`,captain:`محمد الشناوي · رامي ربيعة`,colors:`الأحمر الكامل والشورت الأبيض`,honors:`12 دوري أبطال أفريقيا (رقم قياسي) · 44 دوري مصري ممتاز · 4 برونزية مونديال الأندية`,form:[`فوز`,`فوز`,`فوز`,`تعادل`,`فوز`],rankText:`متصدر المجموعة في أفريقيا ومنافس قمة الدوري`,nextMatch:{opponent:`الزمالك (ديربي القاهرة التاريخي)`,competition:`الدوري المصري الممتاز`,date:`السبت · 7:00 م`,stadium:`استاد القاهرة الدولي`,channel:`أون تايم سبورتس 1 HD`,commentator:`مدحت شلبي`,countdown:`السبت المقبل`},recentHeadline:`الأهلي يعزز رقمه القياسي القاري ويستعد لموقعة القمة المصرية بجاهزية بدنية كاملة.`},الزمالك:{name:`الزمالك`,nickname:`الفارس الأبيض · مدرسة الفن والهندسة`,type:`نادي محلي / عربي`,country:`مصر`,league:`الدوري المصري الممتاز · كأس الكونفدرالية`,stadium:`استاد القاهرة الدولي`,coach:`جوزيه غوميز`,captain:`محمود عبد الرازق (شيكابالا) · زيزو`,colors:`الأبيض الملكي بخطين حُمر`,honors:`5 دوري أبطال أفريقيا · 2 كأس الكونفدرالية الأفريقية · 14 دوري مصري`,form:[`فوز`,`تعادل`,`فوز`,`خسارة`,`فوز`],rankText:`المركز 3 · 27 نقطة`,nextMatch:{opponent:`الأهلي المصري`,competition:`الدوري المصري الممتاز`,date:`السبت · 7:00 م`,stadium:`استاد القاهرة الدولي`,channel:`أون تايم سبورتس 1 HD`,commentator:`مدحت شلبي`,countdown:`السبت المقبل`},recentHeadline:`الزمالك يرفع نسق التحضيرات التكتيكية لمواجهة القمة بعد انتصار قاري ثمين.`},"منتخب فلسطين (الفدائي)":{name:`منتخب فلسطين (الفدائي)`,nickname:`الفدائي · أسود كنعان`,type:`منتخب وطني`,country:`فلسطين`,league:`تصفيات كأس العالم 2026 وآسيا`,stadium:`استاد فيصل الحسيني الدولي (الرام · القدس)`,coach:`مكرم دبدوب`,captain:`مصعب البطاط · عدي الدباغ`,colors:`الأحمر والأسود والأبيض والأخضر`,honors:`بلوغ الدور الحاسم لتصفيات المونديال 2026 · ثمن نهائي كأس آسيا 2023 التاريخي`,form:[`تعادل`,`فوز`,`تعادل`,`خسارة`,`فوز`],rankText:`منافسة قوية في المرحلة الثالثة والحاسمة لتصفيات آسيا للمونديال`,nextMatch:{opponent:`منتخب الأردن (النشامى)`,competition:`تصفيات كأس العالم 2026 · المرحلة الحاسمة`,date:`الخميس · 6:00 م`,stadium:`ستاد عمان الدولي`,channel:`beIN Sports 6 HD · قناة الكأس`,commentator:`باسم الزير`,countdown:`الخميس القادم`},recentHeadline:`الفدائي الفلسطيني يواصل معسكره التدريبي بروح معنوية عالية للمضي قدماً في حلم المونديال.`},"منتخب الأرجنتين":{name:`منتخب الأرجنتين`,nickname:`الألبيسيليستي (La Albiceleste)`,type:`منتخب بطل العالم`,country:`الأرجنتين`,league:`تصفيات أمريكا الجنوبية لكأس العالم 2026`,stadium:`المونومنتال · بوينس آيرس`,coach:`ليونيل سكالوني`,captain:`ليونيل ميسي`,colors:`الأزرق السماوي والأبيض المخطط`,honors:`3 كأس العالم (1978, 1986, 2022) · 16 كوبا أمريكا`,form:[`فوز`,`فوز`,`خسارة`,`فوز`,`فوز`],rankText:`المركز 1 عالمياً في تصنيف فيفا ومتصدر تصفيات أمريكا الجنوبية`,nextMatch:{opponent:`منتخب البرازيل (سوبر كلاسيكو العالم)`,competition:`تصفيات كأس العالم 2026`,date:`الأسبوع القادم · 2:30 ص`,stadium:`المونومنتال`,channel:`beIN Sports 1 HD`,commentator:`علي محمد علي`,countdown:`قريباً`},recentHeadline:`ميسي يقود كتيبة التانغو للمحافظة على صدارة تصفيات المونديال بثبات تكتيكي رفيع.`},"جبل المكبر":{name:`جبل المكبر`,nickname:`نسور الجبل`,type:`نادي محلي`,country:`فلسطين`,league:`دوري المحترفين الفلسطيني`,stadium:`استاد فيصل الحسيني الدولي`,coach:`سمير عيسى`,captain:`زيد قنبر`,colors:`الأحمر والأبيض`,honors:`بطل دوري المحترفين الفلسطيني · بطل كأس ياسر عرفات`,form:[`فوز`,`فوز`,`تعادل`,`فوز`,`فوز`],rankText:`حامل اللقب ومنافس دائم على درع المحترفين`,nextMatch:{opponent:`شباب الخليل (كلاسيكو المحترفين)`,competition:`دوري المحترفين الفلسطيني`,date:`الجمعة · 4:00 م`,stadium:`استاد فيصل الحسيني`,channel:`فلسطين الرياضية`,commentator:`إيهاب أبو مرخية`,countdown:`الجمعة 4:00 م`},recentHeadline:`نسور الجبل يواصلون تدريباتهم البدنية المكثفة للمحافظة على أداء الصدارة.`},"شباب الخليل":{name:`شباب الخليل`,nickname:`عميد الأندية الفلسطينية`,type:`نادي محلي`,country:`فلسطين`,league:`دوري المحترفين الفلسطيني`,stadium:`استاد الحسين بن علي · الخليل`,coach:`وليد فارس`,captain:`تامر صيام`,colors:`الأبيض والأسود`,honors:`بطل دوري المحترفين الفلسطيني لمرات عديدة · بطل كأس فلسطين`,form:[`فوز`,`تعادل`,`فوز`,`فوز`,`تعادل`],rankText:`وصيف الترتيب بـ 31 نقطة`,nextMatch:{opponent:`جبل المكبر`,competition:`دوري المحترفين الفلسطيني`,date:`الجمعة · 4:00 م`,stadium:`استاد فيصل الحسيني`,channel:`فلسطين الرياضية`,commentator:`إيهاب أبو مرخية`,countdown:`الجمعة 4:00 م`},recentHeadline:`عميد الأندية يثبت تشكيلته الأساسية وسط مؤازرة جماهيرية واسعة في الخليل.`}};if(r[n])return r[n];let i=n.startsWith(`منتخب`);return{name:n,nickname:i?`ممثل الوطن في المحافل القارية والدولية`:`أحد أعرق أندية كرة القدم`,type:i?`منتخب وطني`:`نادي رياضي`,country:i?n.replace(`منتخب`,``).trim():`دولي ومحلي`,league:i?`تصفيات كأس العالم والبطولات القارية`:`الدوري المحلي والبطولات الإقليمية`,stadium:`الملعب الرئيسي المعتمد`,coach:`الجهاز الفني الوطني`,captain:`قائد الفريق ونجم التشكيلة`,colors:`الألوان الرسمية والشعار التاريخي`,honors:`سجل حافل بالبطولات والمشاركات الجماهيرية العريقة`,form:[`فوز`,`فوز`,`تعادل`,`فوز`,`خسارة`],rankText:`أداء مستقر في جدول الترتيب العام`,nextMatch:{opponent:i?`المباراة الدولية القادمة`:`المنافس في الجولة القادمة`,competition:i?`تصفيات كأس العالم 2026`:`المنافسة الرسمية القادمة`,date:`نهاية الأسبوع · 6:00 م`,stadium:`الملعب الرسمي`,channel:`البث الرياضي المباشر`,commentator:`معلق الجولة`,countdown:`قريباً`},recentHeadline:`متابعة مستمرة لآخر أخبار واستعدادات ${n} وجدول مبارياته المحدث.`}}var _=[{verse:`﴿وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ ۚ إِنَّ اللَّهَ بَالِغُ أَمْرِهِ ۚ قَدْ جَعَلَ اللَّهُ لِكُلِّ شَيْءٍ قَدْرًا﴾`,surah:`سورة الطلاق · الآية 3`,tafsir:`من يثق بالله ويفوّض أمره إليه في جلب ما ينفعه ودفع ما يضره، فإن الله كافيه وناصره، والله نافذ قضاؤه وقد جعل لكل شدة أجلاً ومخرجاً بتقدير وحكمة.`,hadith:`«عَجَبًا لِأَمْرِ الْمُؤْمِنِ، إِنَّ أَمْرَهُ كُلَّهُ خَيْرٌ، وَلَيْسَ ذَاكَ لِأَحَدٍ إِلَّا لِلْمُؤْمِنِ؛ إِنْ أَصَابَتْهُ سَرَّاءُ شَكَرَ فَكَانَ خَيْرًا لَهُ، وَإِنْ أَصَابَتْهُ ضَرَّاءُ صَبَرَ فَكَانَ خَيْرًا لَهُ».`,hadithSource:`رواه مسلم · صحيح مسلم`,hadithSharh:`يُبيّن النبي ﷺ أن المؤمن يتقلّب بين نعمتين عظيمتين: الشكر عند الرخاء والصبر عند البلاء، وكلاهما يرفع درجته ويجلب له الخير في الدنيا والآخرة.`},{verse:`﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا﴾`,surah:`سورة الشرح · الآيتان 5-6`,tafsir:`بشارة ربانية مؤكدة بأن كل ضيق وشدة يصحبها تيسير وفرج من الله، ولن يغلب عسر واحد يسرين متعاقبين، مما يبعث الطمأنينة والأمل في نفس المؤمن.`,hadith:`«مَا يُصِيبُ الْمُسْلِمَ مِنْ نَصَبٍ وَلَا وَصَبٍ وَلَا هَمٍّ وَلَا حَزَنٍ وَلَا أَذًى وَلَا غَمٍّ، حَتَّى الشَّوْكَةِ يُشَاكُهَا، إِلَّا كَفَّرَ اللَّهُ بِهَا مِنْ خَطَايَاهُ».`,hadithSource:`متفق عليه · البخاري ومسلم`,hadithSharh:`كل ما يلاقي المسلم من تعب أو مرض أو همّ يحتسبه عند الله يكون سبباً في تطهير نفسه ورفعة درجاته ومغفرة ذنوبه.`},{verse:`﴿رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ﴾`,surah:`سورة البقرة · الآية 201`,tafsir:`من أجمع الأدعية القرآنية التي كان يكثر منها النبي ﷺ؛ يجمع سؤال العافية والرزق الطيب والعلم النافع في الدنيا، والرضا والجنة والنجاة في الآخرة.`,hadith:`«خَيْرُ النَّاسِ أَنْفَعُهُمْ لِلنَّاسِ، وَأَحَبُّ الْأَعْمَالِ إِلَى اللَّهِ سُرُورٌ تُدْخِلُهُ عَلَى مُسْلِمٍ».`,hadithSource:`رواه الطبراني وحسّنه الألباني`,hadithSharh:`قيمة الإنسان الحقيقية في أثره الإيجابي وبذله الخير لمن حوله، فإدخال الفرح وتفريج الكربات من أحب القربات إلى الله تعالى.`}],v=[{id:`dhikr-1`,text:`سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ`,count:10,note:`كلمتان خفيفتان على اللسان ثقيلتان في الميزان`},{id:`dhikr-2`,text:`أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ الَّذِي لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ وَأَتُوبُ إِلَيْهِ`,count:3,note:`سيد الاستغفار وراحة القلب`},{id:`dhikr-3`,text:`اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي`,count:1,note:`سيد الاستغفار · يُقال صباحاً ومساءً`},{id:`dhikr-4`,text:`بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ`,count:3,note:`حصنٌ من كل سوء بإذن الله`},{id:`dhikr-5`,text:`حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ`,count:6,note:`من قالها كفاه الله ما أهمّه من أمر الدنيا والآخرة`}],y=[{id:`youtube`,name:`YouTube`,category:`بث ومحتوى`,bg:`linear-gradient(135deg, #f8fafc 0%, #e2e8f0 100%)`,color:`#dc2626`,glowRgb:`239, 68, 68`,badgeText:`YouTube`,iconType:`youtube`},{id:`shahid`,name:`شاهد VIP`,category:`بث ومحتوى`,bg:`linear-gradient(135deg, #0b2942 0%, #0d9488 100%)`,color:`#ffffff`,glowRgb:`20, 184, 166`,badgeText:`SHAHID`,iconType:`play`},{id:`bein`,name:`beIN CONNECT`,category:`أخبار ورياضة`,bg:`linear-gradient(135deg, #2e1065 0%, #6d28d9 100%)`,color:`#ffffff`,glowRgb:`139, 92, 246`,badgeText:`beIN`,iconType:`trophy`},{id:`playtorrio`,name:`PlayTorrio`,category:`بث ومحتوى`,bg:`linear-gradient(135deg, #172554 0%, #1d4ed8 100%)`,color:`#ffffff`,glowRgb:`59, 130, 246`,badgeText:`PlayTorrio`,iconType:`playCircle`},{id:`reezn`,name:`Reezn`,category:`بث ومحتوى`,bg:`linear-gradient(135deg, #18181b 0%, #27272a 100%)`,color:`#ef4444`,glowRgb:`239, 68, 68`,badgeText:`Reezn`,iconType:`film`},{id:`moviebox`,name:`MovieBox`,category:`بث ومحتوى`,bg:`linear-gradient(135deg, #f1f5f9 0%, #cbd5e1 100%)`,color:`#0f172a`,glowRgb:`148, 163, 184`,badgeText:`MovieBox`,iconType:`clapper`},{id:`quran-tv`,name:`القرآن الكريم`,category:`قرآن وأدوات`,bg:`linear-gradient(135deg, #064e3b 0%, #047857 100%)`,color:`#ecfdf5`,glowRgb:`16, 185, 129`,badgeText:`القرآن`,iconType:`book`},{id:`aljazeera`,name:`الجزيرة مباشر`,category:`أخبار ورياضة`,bg:`linear-gradient(135deg, #451a03 0%, #b45309 100%)`,color:`#fef3c7`,glowRgb:`245, 158, 11`,badgeText:`الجزيرة`,iconType:`globe`},{id:`netflix`,name:`Netflix`,category:`أفلام ومسلسلات`,bg:`linear-gradient(135deg, #450a0a 0%, #b91c1c 100%)`,color:`#ffffff`,glowRgb:`220, 38, 38`,badgeText:`Netflix`,iconType:`film`},{id:`spotify`,name:`Spotify`,category:`صوتيات وبودكاست`,bg:`linear-gradient(135deg, #052e16 0%, #15803d 100%)`,color:`#dcfce7`,glowRgb:`34, 197, 94`,badgeText:`Spotify`,iconType:`music`},{id:`iptv-pro`,name:`IPTV Smart`,category:`قنوات وبث`,bg:`linear-gradient(135deg, #0f172a 0%, #0284c7 100%)`,color:`#e0f2fe`,glowRgb:`14, 165, 233`,badgeText:`IPTV`,iconType:`tv`},{id:`disney-plus`,name:`Disney+`,category:`أفلام وعائلة`,bg:`linear-gradient(135deg, #0c1445 0%, #1d4ed8 100%)`,color:`#e0e7ff`,glowRgb:`96, 165, 250`,badgeText:`Disney+`,iconType:`playCircle`}],b=[`youtube`,`shahid`,`bein`,`playtorrio`,`reezn`,`moviebox`,`quran-tv`,`aljazeera`],x=[{code:`ILS`,name:`الشيكل`,shortName:`شيكل`,symbol:`₪`},{code:`USD`,name:`الدولار الأمريكي`,shortName:`دولار`,symbol:`$`},{code:`EUR`,name:`اليورو`,shortName:`يورو`,symbol:`€`},{code:`GBP`,name:`الجنيه الإسترليني`,shortName:`إسترليني`,symbol:`£`},{code:`JOD`,name:`الدينار الأردني`,shortName:`دينار أردني`,symbol:`د.أ`},{code:`SAR`,name:`الريال السعودي`,shortName:`ريال سعودي`,symbol:`ر.س`},{code:`AED`,name:`الدرهم الإماراتي`,shortName:`درهم إماراتي`,symbol:`د.إ`},{code:`KWD`,name:`الدينار الكويتي`,shortName:`دينار كويتي`,symbol:`د.ك`},{code:`EGP`,name:`الجنيه المصري`,shortName:`جنيه مصري`,symbol:`ج.م`},{code:`QAR`,name:`الريال القطري`,shortName:`ريال قطري`,symbol:`ر.ق`},{code:`BHD`,name:`الدينار البحريني`,shortName:`دينار بحريني`,symbol:`د.ب`},{code:`OMR`,name:`الريال العُماني`,shortName:`ريال عُماني`,symbol:`ر.ع`},{code:`TRY`,name:`الليرة التركية`,shortName:`ليرة تركية`,symbol:`₺`},{code:`CHF`,name:`الفرنك السويسري`,shortName:`فرنك سويسري`,symbol:`ف.س`},{code:`CAD`,name:`الدولار الكندي`,shortName:`دولار كندي`,symbol:`د.ك.د`},{code:`JPY`,name:`الين الياباني`,shortName:`ين ياباني`,symbol:`¥`},{code:`MAD`,name:`الدرهم المغربي`,shortName:`درهم مغربي`,symbol:`د.م`},{code:`TND`,name:`الدينار التونسي`,shortName:`دينار تونسي`,symbol:`د.ت`},{code:`DZD`,name:`الدينار الجزائري`,shortName:`دينار جزائري`,symbol:`د.ج`},{code:`IQD`,name:`الدينار العراقي`,shortName:`دينار عراقي`,symbol:`د.ع`},{code:`LBP`,name:`الليرة اللبنانية`,shortName:`ليرة لبنانية`,symbol:`ل.ل`},{code:`SYP`,name:`الليرة السورية`,shortName:`ليرة سورية`,symbol:`ل.س`},{code:`YER`,name:`الريال اليمني`,shortName:`ريال يمني`,symbol:`ر.ي`},{code:`SDG`,name:`الجنيه السوداني`,shortName:`جنيه سوداني`,symbol:`ج.س`},{code:`LYD`,name:`الدينار الليبي`,shortName:`دينار ليبي`,symbol:`د.ل`}],ee=[{id:`cmd-gold`,kind:`commodity`,symbolKey:`gold`,label:`الذهب (أونصة)`,value:`$2,648`,delta:`+0.62%`,trend:`up`},{id:`cmd-silver`,kind:`commodity`,symbolKey:`silver`,label:`الفضة (أونصة)`,value:`$31.40`,delta:`+0.48%`,trend:`up`},{id:`cmd-brent`,kind:`commodity`,symbolKey:`brent`,label:`نفط برنت`,value:`$72.40`,delta:`-0.45%`,trend:`down`},{id:`cmd-btc`,kind:`commodity`,symbolKey:`bitcoin`,label:`بيتكوين`,value:`$98,420`,delta:`+1.85%`,trend:`up`},{id:`cmd-eth`,kind:`commodity`,symbolKey:`ethereum`,label:`إيثيريوم`,value:`$3,840`,delta:`+1.20%`,trend:`up`},{id:`cmd-sp500`,kind:`commodity`,symbolKey:`sp500`,label:`مؤشر إس آند بي 500`,value:`6,075`,delta:`+0.32%`,trend:`up`},{id:`cmd-nasdaq`,kind:`commodity`,symbolKey:`nasdaq`,label:`مؤشر ناسداك 100`,value:`19,704`,delta:`+0.54%`,trend:`up`}];function te(e,t,n,r=[`USD`,`JOD`,`EUR`,`SAR`,`EGP`,`AED`,`KWD`,`QAR`,`TRY`]){let i=x.find(t=>t.code===e),a=t||i?.shortName||e,o=n||i?.symbol||e,s=[];for(let t of r){if(t===e)continue;let n=x.find(e=>e.code===t)?.shortName||t;s.push({id:`fx-${t}-${e}`,kind:`forex`,base:t,quote:e,label:`${n} / ${a}`,symbol:o,isAutoLocal:!0})}return s}var S=[{id:`fx-USD-ILS`,kind:`forex`,base:`USD`,quote:`ILS`,label:`دولار / شيكل`,symbol:`₪`,value:`3.64 ₪`,delta:`مباشر`,trend:`up`},{id:`fx-JOD-ILS`,kind:`forex`,base:`JOD`,quote:`ILS`,label:`دينار أردني / شيكل`,symbol:`₪`,value:`5.13 ₪`,delta:`مباشر`,trend:`up`},{id:`fx-EUR-ILS`,kind:`forex`,base:`EUR`,quote:`ILS`,label:`يورو / شيكل`,symbol:`₪`,value:`3.86 ₪`,delta:`مباشر`,trend:`down`},{id:`fx-SAR-ILS`,kind:`forex`,base:`SAR`,quote:`ILS`,label:`ريال سعودي / شيكل`,symbol:`₪`,value:`0.97 ₪`,delta:`مباشر`,trend:`up`},{id:`fx-EGP-ILS`,kind:`forex`,base:`EGP`,quote:`ILS`,label:`جنيه مصري / شيكل`,symbol:`₪`,value:`0.07 ₪`,delta:`مباشر`,trend:`up`},{id:`fx-AED-ILS`,kind:`forex`,base:`AED`,quote:`ILS`,label:`درهم إماراتي / شيكل`,symbol:`₪`,value:`0.99 ₪`,delta:`مباشر`,trend:`up`},{id:`fx-KWD-ILS`,kind:`forex`,base:`KWD`,quote:`ILS`,label:`دينار كويتي / شيكل`,symbol:`₪`,value:`11.84 ₪`,delta:`مباشر`,trend:`up`},{id:`fx-QAR-ILS`,kind:`forex`,base:`QAR`,quote:`ILS`,label:`ريال قطري / شيكل`,symbol:`₪`,value:`1.00 ₪`,delta:`مباشر`,trend:`up`},{id:`fx-TRY-ILS`,kind:`forex`,base:`TRY`,quote:`ILS`,label:`ليرة تركية / شيكل`,symbol:`₪`,value:`0.10 ₪`,delta:`مباشر`,trend:`down`},{id:`cmd-gold`,kind:`commodity`,symbolKey:`gold`,label:`الذهب (أونصة)`,value:`$2,648`,delta:`+0.62%`,trend:`up`},{id:`cmd-silver`,kind:`commodity`,symbolKey:`silver`,label:`الفضة (أونصة)`,value:`$31.40`,delta:`+0.48%`,trend:`up`},{id:`cmd-brent`,kind:`commodity`,symbolKey:`brent`,label:`نفط برنت`,value:`$72.40`,delta:`-0.45%`,trend:`down`}],ne=[`ريال مدريد يمدد عقد فالفيردي حتى يونيو 2031`,`موسم قطف الحمضيات والتمور يشهد إنتاجاً قياسياً في أريحا`,`توقعات بأمطار متفرقة غداً وانخفاض طفيف على درجات الحرارة`,`رمضان المبارك يهل علينا بعد 65 يوماً بإذن الله`],re=[{number:1,name:`الفاتحة`,ayahCount:7,revelation:`مكية`,juz:1},{number:2,name:`البقرة`,ayahCount:286,revelation:`مدنية`,juz:1},{number:3,name:`آل عمران`,ayahCount:200,revelation:`مدنية`,juz:3},{number:4,name:`النساء`,ayahCount:176,revelation:`مدنية`,juz:4},{number:5,name:`المائدة`,ayahCount:120,revelation:`مدنية`,juz:6},{number:6,name:`الأنعام`,ayahCount:165,revelation:`مكية`,juz:7},{number:7,name:`الأعراف`,ayahCount:206,revelation:`مكية`,juz:8},{number:8,name:`الأنفال`,ayahCount:75,revelation:`مدنية`,juz:9},{number:9,name:`التوبة`,ayahCount:129,revelation:`مدنية`,juz:10},{number:10,name:`يونس`,ayahCount:109,revelation:`مكية`,juz:11},{number:11,name:`هود`,ayahCount:123,revelation:`مكية`,juz:11},{number:12,name:`يوسف`,ayahCount:111,revelation:`مكية`,juz:12},{number:13,name:`الرعد`,ayahCount:43,revelation:`مدنية`,juz:13},{number:14,name:`إبراهيم`,ayahCount:52,revelation:`مكية`,juz:13},{number:15,name:`الحجر`,ayahCount:99,revelation:`مكية`,juz:14},{number:16,name:`النحل`,ayahCount:128,revelation:`مكية`,juz:14},{number:17,name:`الإسراء`,ayahCount:111,revelation:`مكية`,juz:15},{number:18,name:`الكهف`,ayahCount:110,revelation:`مكية`,juz:15},{number:19,name:`مريم`,ayahCount:98,revelation:`مكية`,juz:16},{number:20,name:`طه`,ayahCount:135,revelation:`مكية`,juz:16},{number:21,name:`الأنبياء`,ayahCount:112,revelation:`مكية`,juz:17},{number:22,name:`الحج`,ayahCount:78,revelation:`مدنية`,juz:17},{number:23,name:`المؤمنون`,ayahCount:118,revelation:`مكية`,juz:18},{number:24,name:`النور`,ayahCount:64,revelation:`مدنية`,juz:18},{number:25,name:`الفرقان`,ayahCount:77,revelation:`مكية`,juz:18},{number:26,name:`الشعراء`,ayahCount:227,revelation:`مكية`,juz:19},{number:27,name:`النمل`,ayahCount:93,revelation:`مكية`,juz:19},{number:28,name:`القصص`,ayahCount:88,revelation:`مكية`,juz:20},{number:29,name:`العنكبوت`,ayahCount:69,revelation:`مكية`,juz:20},{number:30,name:`الروم`,ayahCount:60,revelation:`مكية`,juz:21},{number:31,name:`لقمان`,ayahCount:34,revelation:`مكية`,juz:21},{number:32,name:`السجدة`,ayahCount:30,revelation:`مكية`,juz:21},{number:33,name:`الأحزاب`,ayahCount:73,revelation:`مدنية`,juz:21},{number:34,name:`سبأ`,ayahCount:54,revelation:`مكية`,juz:22},{number:35,name:`فاطر`,ayahCount:45,revelation:`مكية`,juz:22},{number:36,name:`يس`,ayahCount:83,revelation:`مكية`,juz:22},{number:37,name:`الصافات`,ayahCount:182,revelation:`مكية`,juz:23},{number:38,name:`ص`,ayahCount:88,revelation:`مكية`,juz:23},{number:39,name:`الزمر`,ayahCount:75,revelation:`مكية`,juz:23},{number:40,name:`غافر`,ayahCount:85,revelation:`مكية`,juz:24},{number:41,name:`فصلت`,ayahCount:54,revelation:`مكية`,juz:24},{number:42,name:`الشورى`,ayahCount:53,revelation:`مكية`,juz:25},{number:43,name:`الزخرف`,ayahCount:89,revelation:`مكية`,juz:25},{number:44,name:`الدخان`,ayahCount:59,revelation:`مكية`,juz:25},{number:45,name:`الجاثية`,ayahCount:37,revelation:`مكية`,juz:25},{number:46,name:`الأحقاف`,ayahCount:35,revelation:`مكية`,juz:26},{number:47,name:`محمد`,ayahCount:38,revelation:`مدنية`,juz:26},{number:48,name:`الفتح`,ayahCount:29,revelation:`مدنية`,juz:26},{number:49,name:`الحجرات`,ayahCount:18,revelation:`مدنية`,juz:26},{number:50,name:`ق`,ayahCount:45,revelation:`مكية`,juz:26},{number:51,name:`الذاريات`,ayahCount:60,revelation:`مكية`,juz:26},{number:52,name:`الطور`,ayahCount:49,revelation:`مكية`,juz:27},{number:53,name:`النجم`,ayahCount:62,revelation:`مكية`,juz:27},{number:54,name:`القمر`,ayahCount:55,revelation:`مكية`,juz:27},{number:55,name:`الرحمن`,ayahCount:78,revelation:`مدنية`,juz:27},{number:56,name:`الواقعة`,ayahCount:96,revelation:`مكية`,juz:27},{number:57,name:`الحديد`,ayahCount:29,revelation:`مدنية`,juz:27},{number:58,name:`المجادلة`,ayahCount:22,revelation:`مدنية`,juz:28},{number:59,name:`الحشر`,ayahCount:24,revelation:`مدنية`,juz:28},{number:60,name:`الممتحنة`,ayahCount:13,revelation:`مدنية`,juz:28},{number:61,name:`الصف`,ayahCount:14,revelation:`مدنية`,juz:28},{number:62,name:`الجمعة`,ayahCount:11,revelation:`مدنية`,juz:28},{number:63,name:`المنافقون`,ayahCount:11,revelation:`مدنية`,juz:28},{number:64,name:`التغابن`,ayahCount:18,revelation:`مدنية`,juz:28},{number:65,name:`الطلاق`,ayahCount:12,revelation:`مدنية`,juz:28},{number:66,name:`التحريم`,ayahCount:12,revelation:`مدنية`,juz:28},{number:67,name:`الملك`,ayahCount:30,revelation:`مكية`,juz:29},{number:68,name:`القلم`,ayahCount:52,revelation:`مكية`,juz:29},{number:69,name:`الحاقة`,ayahCount:52,revelation:`مكية`,juz:29},{number:70,name:`المعارج`,ayahCount:44,revelation:`مكية`,juz:29},{number:71,name:`نوح`,ayahCount:28,revelation:`مكية`,juz:29},{number:72,name:`الجن`,ayahCount:28,revelation:`مكية`,juz:29},{number:73,name:`المزمل`,ayahCount:20,revelation:`مكية`,juz:29},{number:74,name:`المدثر`,ayahCount:56,revelation:`مكية`,juz:29},{number:75,name:`القيامة`,ayahCount:40,revelation:`مكية`,juz:29},{number:76,name:`الإنسان`,ayahCount:31,revelation:`مدنية`,juz:29},{number:77,name:`المرسلات`,ayahCount:50,revelation:`مكية`,juz:29},{number:78,name:`النبأ`,ayahCount:40,revelation:`مكية`,juz:30},{number:79,name:`النازعات`,ayahCount:46,revelation:`مكية`,juz:30},{number:80,name:`عبس`,ayahCount:42,revelation:`مكية`,juz:30},{number:81,name:`التكوير`,ayahCount:29,revelation:`مكية`,juz:30},{number:82,name:`الانفطار`,ayahCount:19,revelation:`مكية`,juz:30},{number:83,name:`المطففين`,ayahCount:36,revelation:`مكية`,juz:30},{number:84,name:`الانشقاق`,ayahCount:25,revelation:`مكية`,juz:30},{number:85,name:`البروج`,ayahCount:22,revelation:`مكية`,juz:30},{number:86,name:`الطارق`,ayahCount:17,revelation:`مكية`,juz:30},{number:87,name:`الأعلى`,ayahCount:19,revelation:`مكية`,juz:30},{number:88,name:`الغاشية`,ayahCount:26,revelation:`مكية`,juz:30},{number:89,name:`الفجر`,ayahCount:30,revelation:`مكية`,juz:30},{number:90,name:`البلد`,ayahCount:20,revelation:`مكية`,juz:30},{number:91,name:`الشمس`,ayahCount:15,revelation:`مكية`,juz:30},{number:92,name:`الليل`,ayahCount:21,revelation:`مكية`,juz:30},{number:93,name:`الضحى`,ayahCount:11,revelation:`مكية`,juz:30},{number:94,name:`الشرح`,ayahCount:8,revelation:`مكية`,juz:30},{number:95,name:`التين`,ayahCount:8,revelation:`مكية`,juz:30},{number:96,name:`العلق`,ayahCount:19,revelation:`مكية`,juz:30},{number:97,name:`القدر`,ayahCount:5,revelation:`مكية`,juz:30},{number:98,name:`البينة`,ayahCount:8,revelation:`مدنية`,juz:30},{number:99,name:`الزلزلة`,ayahCount:8,revelation:`مدنية`,juz:30},{number:100,name:`العاديات`,ayahCount:11,revelation:`مكية`,juz:30},{number:101,name:`القارعة`,ayahCount:11,revelation:`مكية`,juz:30},{number:102,name:`التكاثر`,ayahCount:8,revelation:`مكية`,juz:30},{number:103,name:`العصر`,ayahCount:3,revelation:`مكية`,juz:30},{number:104,name:`الهمزة`,ayahCount:9,revelation:`مكية`,juz:30},{number:105,name:`الفيل`,ayahCount:5,revelation:`مكية`,juz:30},{number:106,name:`قريش`,ayahCount:4,revelation:`مكية`,juz:30},{number:107,name:`الماعون`,ayahCount:7,revelation:`مكية`,juz:30},{number:108,name:`الكوثر`,ayahCount:3,revelation:`مكية`,juz:30},{number:109,name:`الكافرون`,ayahCount:6,revelation:`مكية`,juz:30},{number:110,name:`النصر`,ayahCount:3,revelation:`مدنية`,juz:30},{number:111,name:`المسد`,ayahCount:5,revelation:`مكية`,juz:30},{number:112,name:`الإخلاص`,ayahCount:4,revelation:`مكية`,juz:30},{number:113,name:`الفلق`,ayahCount:5,revelation:`مكية`,juz:30},{number:114,name:`الناس`,ayahCount:6,revelation:`مكية`,juz:30}],C=[{id:`alafasy`,name:`مشاري راشد العفاسي`,style:`حفص عن عاصم`,baseUrl:`https://server8.mp3quran.net/afs`},{id:`maher`,name:`ماهر المعيقلي`,style:`تلاوة الحرم المكي`,baseUrl:`https://server12.mp3quran.net/maher`},{id:`basit`,name:`عبد الباسط عبد الصمد`,style:`المصحف المرتل`,baseUrl:`https://server7.mp3quran.net/basit`},{id:`basit_mjwd`,name:`عبد الباسط (مجود)`,style:`المصحف المجود`,baseUrl:`https://server7.mp3quran.net/basit/Almusshaf-Al-Mojawwad`},{id:`husary`,name:`محمود خليل الحصري`,style:`تلاوة تعليمية متقنة`,baseUrl:`https://server13.mp3quran.net/husr`},{id:`minshawi`,name:`محمد صديق المنشاوي`,style:`تلاوة خاشعة`,baseUrl:`https://server10.mp3quran.net/minsh`},{id:`dosari`,name:`ياسر الدوسري`,style:`إمام المسجد الحرام`,baseUrl:`https://server11.mp3quran.net/yasser`},{id:`sudais`,name:`عبد الرحمن السديس`,style:`تلاوة الحرم المكي`,baseUrl:`https://server11.mp3quran.net/sds`},{id:`shuraim`,name:`سعود الشريم`,style:`تلاوة الحرم المكي`,baseUrl:`https://server7.mp3quran.net/shur`},{id:`qatami`,name:`ناصر القطامي`,style:`حفص عن عاصم`,baseUrl:`https://server6.mp3quran.net/qtm`},{id:`ajmi`,name:`أحمد بن علي العجمي`,style:`حفص عن عاصم`,baseUrl:`https://server10.mp3quran.net/ajm`},{id:`ghamdi`,name:`سعد الغامدي`,style:`المصحف المرتل`,baseUrl:`https://server7.mp3quran.net/s_gmd`}],ie=[{number:1,name:`سورة الفاتحة`,type:`مكية · 7 آيات`,juz:1,bismillah:!1,ayahs:[{n:1,text:`بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ`,tafsir:`أبتدئ قراءة القرآن باسم الله مستعيناً به؛ اللهِ المعبود بحق، الرحمن ذي الرحمة الواسعة، الرحيم بعباده المؤمنين.`},{n:2,text:`الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ`,tafsir:`الثناء الكامل لله وحده، فهو الخالق المربي لجميع المخلوقات بنعمه.`},{n:3,text:`الرَّحْمَٰنِ الرَّحِيمِ`,tafsir:`ذي الرحمة العامة التي شملت جميع الخلق، والرحمة الخاصة بالمؤمنين.`},{n:4,text:`مَالِكِ يَوْمِ الدِّينِ`,tafsir:`المتفرد بالملك والحكم في يوم الحساب والجزاء الذي يُدان فيه العباد بأعمالهم.`},{n:5,text:`إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ`,tafsir:`نخصّك وحدك بالعبادة والطاعة، وبك وحدك نستعين في أمورنا كلها.`},{n:6,text:`اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ`,tafsir:`دلّنا وأرشدنا وثبّتنا على الطريق الواضح الموصل إلى رضوانك وجنتك، وهو الإسلام.`},{n:7,text:`صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ`,tafsir:`طريق النبيين والصديقين والشهداء والصالحين، لا طريق من علموا الحق وعاندوه، ولا من تاهوا عن الهدى بغير علم.`}]},{number:67,name:`سورة الملك`,type:`مكية · 30 آية`,juz:29,bismillah:!0,ayahs:[{n:1,text:`تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ`,tafsir:`عظُم خير الله وبركته الذي بيده ملك السماوات والأرض، وهو قادر على كل شيء.`},{n:2,text:`الَّذِي خَلَقَ الْمَوْتَ وَالْحَيَاةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا ۚ وَهُوَ الْعَزِيزُ الْغَفُورُ`,tafsir:`أوجد الحياة والموت ليختبركم أيّكم أخلص وأصوب عملاً، وهو العزيز الغفور للتائبين.`},{n:3,text:`الَّذِي خَلَقَ سَبْعَ سَمَاوَاتٍ طِبَاقًا ۖ مَّا تَرَىٰ فِي خَلْقِ الرَّحْمَٰنِ مِن تَفَاوُتٍ ۖ فَارْجِعِ الْبَصَرَ هَلْ تَرَىٰ مِن فُطُورٍ`,tafsir:`خلق سبع سماوات متطابقة متناسقة لا خلل فيها ولا شقوق.`},{n:4,text:`ثُمَّ ارْجِعِ الْبَصَرَ كَرَّتَيْنِ يَنقَلِبْ إِلَيْكَ الْبَصَرُ خَاسِئًا وَهُوَ حَسِيرٌ`,tafsir:`مهما تأملت مجدداً فسيعود بصرك كليلاً عاجزاً عن إيجاد أي نقص.`},{n:5,text:`وَلَقَدْ زَيَّنَّا السَّمَاءَ الدُّنْيَا بِمَصَابِيحَ وَجَعَلْنَاهَا رُجُومًا لِّلشَّيَاطِينِ ۖ وَأَعْتَدْنَا لَهُمْ عَذَابَ السَّعِيرِ`,tafsir:`زيّنا السماء القريبة بالنجوم المضيئة وجعلنا شهبها رُجوماً لمسترق السمع من الشياطين.`}]},{number:18,name:`سورة الكهف`,type:`مكية · 110 آية`,juz:15,bismillah:!0,ayahs:[{n:1,text:`الْحَمْدُ لِلَّهِ الَّذِي أَنزَلَ عَلَىٰ عَبْدِهِ الْكِتَابَ وَلَمْ يَجْعَل لَّهُ عِوَجًا`,tafsir:`الحمد لله الذي أنزل القرآن على عبده محمد ﷺ مستقيماً لا تناقض فيه ولا انحراف.`},{n:2,text:`قَيِّمًا لِّيُنذِرَ بَأْسًا شَدِيدًا مِّن لَّدُنْهُ وَيُبَشِّرَ الْمُؤْمِنِينَ الَّذِينَ يَعْمَلُونَ الصَّالِحَاتِ أَنَّ لَهُمْ أَجْرًا حَسَنًا`,tafsir:`كتاباً قيّماً ينذر المكذبين بعذاب شديد ويبشر المؤمنين العاملين بالثواب العظيم.`},{n:3,text:`مَّاكِثِينَ فِيهِ أَبَدًا`,tafsir:`مقيمين في ذلك النعيم الأبدي الذي لا يزول.`},{n:10,text:`إِذْ أَوَى الْفِتْيَةُ إِلَى الْكَهْفِ فَقَالُوا رَبَّنَا آتِنَا مِن لَّدُنكَ رَحْمَةً وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدًا`,tafsir:`حين لجأ الفتية المؤمنون إلى الغار فراراً بدينهم داعين ربهم بالرحمة والهداية.`}]},{number:112,name:`سورة الإخلاص`,type:`مكية · 4 آيات`,juz:30,bismillah:!0,ayahs:[{n:1,text:`قُلْ هُوَ اللَّهُ أَحَدٌ`,tafsir:`قل أيها النبي: الله هو المتفرد بالألوهية والربوبية والأسماء الحسنى لا شريك له.`},{n:2,text:`اللَّهُ الصَّمَدُ`,tafsir:`السيد الكامل الذي تقصده الخلائق كلها في حوائجها، والغني عن كل ما سواه.`},{n:3,text:`لَمْ يَلِدْ وَلَمْ يُولَدْ`,tafsir:`تنزّه سبحانه عن أن يكون له ولد أو والد.`},{n:4,text:`وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ`,tafsir:`ليس له مثيل ولا نظير ولا مكافئ في ذاته أو صفاته.`}]},{number:113,name:`سورة الفلق`,type:`مكية · 5 آيات`,juz:30,bismillah:!0,ayahs:[{n:1,text:`قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ`,tafsir:`قل ألتجئ وأعتصم برب الصبح الذي يفلق ظلمة الليل بضيائه.`},{n:2,text:`مِن شَرِّ مَا خَلَقَ`,tafsir:`من أذى كل المخلوقات وشرورها.`},{n:3,text:`وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ`,tafsir:`ومن شر الليل المظلم وما ينتشر فيه من المؤذيات.`},{n:4,text:`وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ`,tafsir:`ومن شر السواحر اللاتي ينفثن في عقد الخيوط للأذى.`},{n:5,text:`وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ`,tafsir:`ومن شر الحاسد الذي يتمنى زوال النعمة عن غيره إذا أظهر حسده.`}]},{number:114,name:`سورة الناس`,type:`مكية · 6 آيات`,juz:30,bismillah:!0,ayahs:[{n:1,text:`قُلْ أَعُوذُ بِرَبِّ النَّاسِ`,tafsir:`أعتصم برب الناس ومربيهم ومدبر شؤونهم.`},{n:2,text:`مَلِكِ النَّاسِ`,tafsir:`مالك الناس المتصرف فيهم بقوته وحكمته.`},{n:3,text:`إِلَٰهِ النَّاسِ`,tafsir:`معبود الناس الحق الذي لا إله غيره.`},{n:4,text:`مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ`,tafsir:`من شر الشيطان الموسوس الذي يختفي إذا ذُكر الله.`},{n:5,text:`الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ`,tafsir:`الذي يلقي الشكوك والمعاصي في قلوب الناس.`},{n:6,text:`مِنَ الْجِنَّةِ وَالنَّاسِ`,tafsir:`سواء أكان هذا الموسوس من شياطين الجن أم من شياطين الإنس.`}]}],ae=[{id:`h-niyyah`,topic:`النية والإخلاص`,sourceGroup:`متفق عليه`,title:`الأعمال بالنيات وإخلاص القصد`,hadith:`«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى، فَمَنْ كَانَتْ هِجْرَتُهُ إِلَى اللَّهِ وَرَسُولِهِ فَهِجْرَتُهُ إِلَى اللَّهِ وَرَسُولِهِ، وَمَنْ كَانَتْ هِجْرَتُهُ لِدُنْيَا يُصِيبُهَا أَوِ امْرَأَةٍ يَنْكِحُهَا فَهِجْرَتُهُ إِلَى مَا هَاجَرَ إِلَيْهِ»`,source:`متفق عليه`,narrator:`عمر بن الخطاب رضي الله عنه · رواه البخاري ومسلم`,sharh:`هذا الحديث أصل عظيم من أصول الإسلام؛ إذ يبيّن أن صلاح الأعمال وقبولها وثوابها مدارُه على إخلاص النية لله تعالى، وأن العادات اليومية المباحة تنقلب بالنية الصالحة إلى عبادات مأجورة، كما أن من عمل لغير الله حُرم بركة عمله.`,benefits:[`استحضار النية الخالصة قبل الشروع في كل عمل ديني أو دنيوي.`,`تفاوت الأجر بين الناس على العمل الواحد يكون بقدر ما في قلوبهم من الصدق.`]},{id:`h-jibreel`,topic:`الإيمان والإحسان`,sourceGroup:`البخاري`,title:`الإحسان ومراقبة الله في العمل`,hadith:`«الإِحْسَانُ أَنْ تَعْبُدَ اللَّهَ كَأَنَّكَ تَرَاهُ، فَإِنْ لَمْ تَكُنْ تَرَاهُ فَإِنَّهُ يَرَاكَ»`,source:`رواه البخاري`,narrator:`أبو هريرة رضي الله عنه · متفق عليه في حديث جبريل`,sharh:`يُرسّخ هذا الحديث أسمى مقامات الإيمان، وهو استحضار مراقبة الله تعالى في السر والعلن، مما يدفع المسلم إلى إتقان عباداته ومعاملاته وأداء الأمانة على أكمل وجه.`,benefits:[`مراقبة الله في الخلوات تصون القلب والجوارح عن الزلل.`,`الإحسان يجمع بين إخلاص العبادة وإتقان العمل للناس.`]},{id:`h-sabr`,topic:`الصبر والشكر`,sourceGroup:`مسلم`,title:`شكر السراء والصبر عند الضراء`,hadith:`«عَجَبًا لِأَمْرِ الْمُؤْمِنِ، إِنَّ أَمْرَهُ كُلَّهُ خَيْرٌ، وَلَيْسَ ذَاكَ لِأَحَدٍ إِلَّا لِلْمُؤْمِنِ؛ إِنْ أَصَابَتْهُ سَرَّاءُ شَكَرَ فَكَانَ خَيْرًا لَهُ، وَإِنْ أَصَابَتْهُ ضَرَّاءُ صَبَرَ فَكَانَ خَيْرًا لَهُ»`,source:`رواه مسلم`,narrator:`صهيب الرومي رضي الله عنه · صحيح مسلم`,sharh:`يُبيّن النبي ﷺ أن المؤمن يتقلّب بين نعمتين عظيمتين: الشكر عند الرخاء والصبر عند البلاء، وكلاهما يرفع درجته ويجلب له السكينة والطمأنينة في الدنيا والآخرة.`,benefits:[`المؤمن رابح في جميع أحواله بالرضا والتوكل على الله.`,`الشكر قيد النعم، والصبر مفتاح الفرج ومكفّر للذنوب.`]},{id:`h-rifq`,topic:`الأخلاق والرفق`,sourceGroup:`مسلم`,title:`فضل الرفق ولين الجانب`,hadith:`«إِنَّ الرِّفْقَ لَا يَكُونُ فِي شَيْءٍ إِلَّا زَانَهُ، وَلَا يُنْزَعُ مِنْ شَيْءٍ إِلَّا شَانَهُ»`,source:`رواه مسلم`,narrator:`أم المؤمنين عائشة رضي الله عنها · صحيح مسلم`,sharh:`أمر النبي ﷺ بالتلطّف والرفق في التعامل مع الأهل والأبناء والناس كافة، لأن الرفق يفتح القلوب ويصلح الأمور ويُجمل الأفعال، بينما الشدة والعجلة تفسدان المقصود وتنفران النفوس.`,benefits:[`الرفق في البيت والعمل والدعوة يثمر محبة وألفة ونجاحاً.`,`التروي وضبط النفس علامة قوة وحكمة في المؤمن.`]},{id:`h-smile`,topic:`الأخلاق والرفق`,sourceGroup:`السنن`,title:`الابتسامة والكلمة الطيبة صدقة`,hadith:`«تَبَسُّمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ، وَأَمْرُكَ بِالمَعْرُوفِ وَنَهْيُكَ عَنِ المُنْكَرِ صَدَقَةٌ، وَإِرْشَادُكَ الرَّجُلَ فِي أَرْضِ الضَّلَالِ لَكَ صَدَقَةٌ»`,source:`رواه الترمذي`,narrator:`أبو ذر الغفاري رضي الله عنه · صححه الألباني`,sharh:`أبواب الخير في الإسلام واسعة لا تقتصر على إنفاق المال؛ فالبشاشة والابتسامة الصادقة وإرشاد التائه وإعانة المحتاج كلها صدقات يثاب عليها المسلم كل يوم.`,benefits:[`إشاعة المودة والابتسامة في الأسرة والمجتمع عبادة مأجورة.`,`تيسير سبل الصدقة لجميع الناس على اختلاف قدراتهم.`]},{id:`h-quran-best`,topic:`القرآن والعلم`,sourceGroup:`البخاري`,title:`فضل تعلم القرآن وتعليمه`,hadith:`«خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ»`,source:`رواه البخاري`,narrator:`عثمان بن عفان رضي الله عنه · صحيح البخاري`,sharh:`يُعلي الحديث من شأن أهل القرآن تعلّماً وتلاوةً وتدبراً وتعليماً للغير، فخيرية الأمة مرتبطة بحفظ كتاب الله والعمل بهداء وتبليغه للأجيال.`,benefits:[`المداومة على ورد يومي من كتاب الله يرفع الهمة ويشرح الصدر.`,`تعليم الأبناء والمحيطين آيات القرآن من أعظم الصدقات الجارية.`]},{id:`h-kalimatan`,topic:`الذكر والدعاء`,sourceGroup:`متفق عليه`,title:`كلمتان خفيفتان على اللسان ثقيلتان في الميزان`,hadith:`«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ»`,source:`متفق عليه`,narrator:`أبو هريرة رضي الله عنه · رواه البخاري ومسلم`,sharh:`بشّر النبي ﷺ أمته بذكر يسير الجهد عظيم الأجر يملأ ميزان الحسنات، ويجمع بين تنزيه الله عن كل نقص وحمده على كل كمال ونعمة.`,benefits:[`استغلال أوقات الفراغ والانتظار بالتسبيح والتحميد.`,`عظم فضل الله وسعة رحمته في مضاعفة أجور الذكر اليسير.`]},{id:`h-brotherhood`,topic:`التكافل وصلة الرحم`,sourceGroup:`متفق عليه`,title:`كمال الإيمان بمحبة الخير للناس`,hadith:`«لَا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لِأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ»`,source:`متفق عليه`,narrator:`أنس بن مالك رضي الله عنه · رواه البخاري ومسلم`,sharh:`يدل الحديث على أن سلامة الصدر من الحسد والبغضاء ومحبة الخير لإخوانك المسلمين كما تحبه لنفسك من أركان كمال الإيمان واستقامة المجتمع.`,benefits:[`تطهير القلب من الأنانية والحسد وزرع المودة الاجتماعية.`,`الصدق في النصح والدعاء بظهر الغيب للمؤمنين.`]},{id:`h-parents`,topic:`التكافل وصلة الرحم`,sourceGroup:`متفق عليه`,title:`أحق الناس بحسن الصحبة وبر الوالدين`,hadith:`جَاءَ رَجُلٌ إِلَى رَسُولِ اللَّهِ ﷺ فَقَالَ: يَا رَسُولَ اللَّهِ، مَنْ أَحَقُّ النَّاسِ بِحُسْنِ صَحَابَتِي؟ قَالَ: «أُمُّكَ» قَالَ: ثُمَّ مَنْ؟ قَالَ: «ثُمَّ أُمُّكَ» قَالَ: ثُمَّ مَنْ؟ قَالَ: «ثُمَّ أُمُّكَ» قَالَ: ثُمَّ مَنْ؟ قَالَ: «ثُمَّ أَبُوكَ»`,source:`متفق عليه`,narrator:`أبو هريرة رضي الله عنه · رواه البخاري ومسلم`,sharh:`تكرير الوصية بالأم ثلاثاً ثم بالأب يؤكد عظم حق الوالدين وتقديم برّهما والإحسان إليهما بالقول اللين والخدمة والدعاء قبل سائر الناس.`,benefits:[`الأم لها النصيب الأوفى من الرعاية والحنان لعظم تعبها.`,`بر الوالدين من أسباب سعة الرزق وتفريج الكربات.`]},{id:`h-rahim`,topic:`التكافل وصلة الرحم`,sourceGroup:`البخاري`,title:`صلة الرحم وبركة العمر والرزق`,hadith:`«مَنْ أَحَبَّ أَنْ يُبْسَطَ لَهُ فِي رِزْقِهِ، وَيُنْسَأَ لَهُ فِي أَثَرِهِ، فَلْيَصِلْ رَحِمَهُ»`,source:`رواه البخاري`,narrator:`أنس بن مالك رضي الله عنه · صحيح البخاري`,sharh:`يُرشد النبي ﷺ إلى أن تفقد الأقارب بالسؤال والزيارة والإحسان يجلب البركة في الرزق ويمدّ في أثر الإنسان الطيب في حياته وبعد مماته.`,benefits:[`المبادرة بالسؤال عن الأهل والأقارب ولو باتصال هاتفي لطيف.`,`الجمع بين الأجر الأخروي والبركة الدنيوية بصلة الرحم.`]},{id:`h-hayaa`,topic:`الأخلاق والرفق`,sourceGroup:`متفق عليه`,title:`الحياء لا يأتي إلا بخير`,hadith:`«الْحَيَاءُ لَا يَأْتِي إِلَّا بِخَيْرٍ»`,source:`متفق عليه`,narrator:`عمران بن حصين رضي الله عنه · رواه البخاري ومسلم`,sharh:`الحياء خُلق رفيع يبعث على فعل الجميل وترك القبيح، ويحجز صاحبه عن الوقوع في الفواحش وسوء الأدب مع الخالق والمخلوقين.`,benefits:[`تربية النفس والأبناء على الحشمة وحفظ اللسان.`,`الحياء الحقيقي يثمر شرف النفس والوقار.`]},{id:`h-good-word`,topic:`الأخلاق والرفق`,sourceGroup:`متفق عليه`,title:`السكوت عن الفضول أو قول الخير`,hadith:`«مَنْ كَانَ يُؤْمِنُ بِاللَّهِ وَالْيَوْمِ الآخِرِ فَلْيَقُلْ خَيْرًا أَوْ لِيَصْمُتْ»`,source:`متفق عليه`,narrator:`أبو هريرة رضي الله عنه · رواه البخاري ومسلم`,sharh:`قاعدة ذهبية في حفظ اللسان؛ فالمؤمن يزن كلامه قبل النطق به، فإن كان خيراً نفعاً وإصلاحاً تكلّم وأُجر، وإلا أمسك لسانه وسَلِم.`,benefits:[`ضبط اللسان عند الغضب وفي المجالس يمنع الخصومات.`,`الكلمة الطيبة صدقة وتقرب القلوب.`]},{id:`h-strong-believer`,topic:`النية والإخلاص`,sourceGroup:`مسلم`,title:`المؤمن القوي والهمة العالية`,hadith:`«الْمُؤْمِنُ الْقَوِيُّ خَيْرٌ وَأَحَبُّ إِلَى اللَّهِ مِنَ الْمُؤْمِنِ الضَّعِيفِ، وَفِي كُلٍّ خَيْرٌ، احْرِصْ عَلَى مَا يَنْفَعُكَ، وَاسْتَعِنْ بِاللَّهِ وَلَا تَعْجِزْ»`,source:`رواه مسلم`,narrator:`أبو هريرة رضي الله عنه · صحيح مسلم`,sharh:`يجمع الحديث بين الأخذ بالأسباب النافعة والتوكل الصادق على الله، ويُحذّر من التواكل والندم على الماضي بترديد كلمة «لو»، بل يثق المؤمن بقدر الله ويمضي قدماً.`,benefits:[`الجمع بين التخطيط العملي النافع والاستعانة بالله.`,`تجنب الندم والجزع عند فوات أمر، والإيمان بحسن تدبير الله.`]},{id:`h-relief`,topic:`التكافل وصلة الرحم`,sourceGroup:`مسلم`,title:`تفريج الكربات وعون المحتاجين`,hadith:`«مَنْ نَفَّسَ عَنْ مُؤْمِنٍ كُرْبَةً مِنْ كُرَبِ الدُّنْيَا نَفَّسَ اللَّهُ عَنْهُ كُرْبَةً مِنْ كُرَبِ يَوْمِ الْقِيَامَةِ، وَمَنْ يَسَّرَ عَلَى مُعْسِرٍ يَسَّرَ اللَّهُ عَلَيْهِ فِي الدُّنْيَا وَالآخِرَةِ، وَاللَّهُ فِي عَوْنِ الْعَبْدِ مَا كَانَ الْعَبْدُ فِي عَوْنِ أَخِيهِ»`,source:`رواه مسلم`,narrator:`أبو هريرة رضي الله عنه · صحيح مسلم`,sharh:`الجزاء من جنس العمل؛ فمن سعى في قضاء حوائج الناس والتخفيف عن المعسرين والمكروبين تكفّل الله بتفريج همومه وتيسير أمره في الدنيا والآخرة.`,benefits:[`المبادرة لمساعدة الجيران والمحتاجين بالمال أو الجاه أو المشورة.`,`ثقة المسلم بأن عون الله يلازمه ما دام نافعاً لغيره.`]},{id:`h-knowledge-path`,topic:`القرآن والعلم`,sourceGroup:`مسلم`,title:`تسهيل طريق العلم إلى الجنة`,hadith:`«مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا، سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ»`,source:`رواه مسلم`,narrator:`أبو هريرة رضي الله عنه · صحيح مسلم`,sharh:`طلب العلم النافع عبادة جليلة ترفع الدرجات وتيسّر للمؤمن طريق الهداية إلى الجنة، ويشمل ذلك حضور مجالس العلم والقراءة والتعلّم النافع.`,benefits:[`تخصيص وقت يومي للتفقه في الدين وتعلم ما ينفع الناس.`,`الإخلاص في طلب العلم يثمر خشيةً لله وتواضعاً.`]},{id:`h-dhikr-life`,topic:`الذكر والدعاء`,sourceGroup:`البخاري`,title:`مثل الذي يذكر ربه والذي لا يذكره`,hadith:`«مَثَلُ الَّذِي يَذْكُرُ رَبَّهُ وَالَّذِي لَا يَذْكُرُ رَبَّهُ، مَثَلُ الْحَيِّ وَالْمَيِّتِ»`,source:`رواه البخاري`,narrator:`أبو موسى الأشعري رضي الله عنه · صحيح البخاري`,sharh:`القلوب تحيا بذكر الله وتطمئن به كما تحيا الأبدان بالروح، ومن غفل عن ذكر الله قسا قلبه وصار كالجسد الخالي من الحياة المعنوية.`,benefits:[`المحافظة على أذكار الصباح والمساء وأدبار الصلوات.`,`الذكر الدائم حصن حصين للقلب من القلق والفتور.`]},{id:`h-istighfar`,topic:`الذكر والدعاء`,sourceGroup:`السنن`,title:`سيد الاستغفار وطلب المغفرة`,hadith:`«سَيِّدُ الاِسْتِغْفَارِ أَنْ تَقُولَ: اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ»`,source:`رواه البخاري`,narrator:`شداد بن أوس رضي الله عنه · صحيح البخاري`,sharh:`جمع هذا الدعاء النبوي العظيم أركان التوبة والعبودية: الإقرار بتوحيد الله، والاعتراف بنعمه، والإقرار بالتقصير، والرجاء الكامل في مغفرته ورحمته.`,benefits:[`من قاله موقناً به في الصباح أو المساء نال وعد الله العظيم بالجنة.`,`الاعتراف بنعم الله مع الاستغفار أبلغ طريق لقبول التوبة.`]},{id:`h-taqwa`,topic:`الإيمان والإحسان`,sourceGroup:`السنن`,title:`تقوى الله وحسن الخلق`,hadith:`«اتَّقِ اللَّهِ حَيْثُمَا كُنْتَ، وَأَتْبِعِ السَّيِّئَةَ الْحَسَنَةَ تَمْحُهَا، وَخَالِقِ النَّاسَ بِخُلُقٍ حَسَنٍ»`,source:`رواه الترمذي`,narrator:`أبو ذر الغفاري ومعاذ بن جبل رضي الله عنهما · حديث حسن صحيح`,sharh:`وصية نبوية جامعة للخير كله: حق الله بالتقوى في كل مكان، وحق النفس بالمبادرة للتوبة والحسنات الماحية، وحق الناس بمعاملتهم بأحسن الأخلاق.`,benefits:[`عدم اليأس عند الزلل بل إتباعه مباشرة بعمل صالح واستغفار.`,`حسن الخلق أثقل شيء في ميزان العبد يوم القيامة.`]},{id:`h-zuhd`,topic:`الصبر والشكر`,sourceGroup:`البخاري`,title:`الغنى الحقيقي غنى النفس`,hadith:`«لَيْسَ الْغِنَى عَنْ كَثْرَةِ الْعَرَضِ، وَلَكِنَّ الْغِنَى غِنَى النَّفْسِ»`,source:`متفق عليه`,narrator:`أبو هريرة رضي الله عنه · رواه البخاري ومسلم`,sharh:`يُصحح النبي ﷺ مقياس الغنى لدى الناس؛ فكثرة الأموال مع الجشع والحرص لا تجلب السعادة، وإنما الغنى الحق هو قناعة النفس ورضاها بما قسم الله لها.`,benefits:[`القناعة تمنح القلب سكينة وتصونه عن التطلع لما في أيدي الناس.`,`الشكر على الرزق الحلال القليل يضاعف فيه البركة.`]},{id:`h-muhassib`,topic:`الصبر والشكر`,sourceGroup:`متفق عليه`,title:`الأمان من المصائب بالصبر والذكر`,hadith:`«مَا يُصِيبُ الْمُسْلِمَ مِنْ نَصَبٍ وَلَا وَصَبٍ، وَلَا هَمٍّ وَلَا حَزَنٍ، وَلَا أَذًى وَلَا غَمٍّ، حَتَّى الشَّوْكَةِ يُشَاكُهَا، إِلَّا كَفَّرَ اللَّهُ بِهَا مِنْ خَطَايَاهُ»`,source:`متفق عليه`,narrator:`أبو سعيد الخدري وأبو هريرة رضي الله عنهما · رواه البخاري ومسلم`,sharh:`تسلية عظيمة لكل مبتلى أو مهموم أو مريض بأن كل ألم نفسي أو بدني يمر بالمؤمن مع الصبر والاحتساب يمحو به الله سيئاته ويرفع درجاته.`,benefits:[`احتساب الأجر في المتاعب اليومية والمرض يخفف وطأة البلاء.`,`رحمة الله بعباده واسعة تجعل الشدائد سبباً للتطهير والرفعة.`]},{id:`h-quran-intercede`,topic:`القرآن والعلم`,sourceGroup:`مسلم`,title:`القرآن شفيع لأصحابه يوم القيامة`,hadith:`«اقْرَءُوا الْقُرْآنَ فَإِنَّهُ يَأْتِي يَوْمَ الْقِيَامَةِ شَفِيعًا لِأَصْحَابِهِ»`,source:`رواه مسلم`,narrator:`أبو أمامة الباهلي رضي الله عنه · صحيح مسلم`,sharh:`يُحثّ النبي ﷺ على ملازمة تلاوة القرآن وتدبره والعمل بأحكامه، لأن المداومين عليه يكون القرآن لهم شفيعاً مشفّعاً يوم الحساب.`,benefits:[`جعل صحبة القرآن وتلاوته جزءاً أساسياً من برنامج البيت اليومي.`,`تجمع التلاوة الخاشعة بين نور القلب وشفاعة الآخرة.`]},{id:`h-mercy`,topic:`الأخلاق والرفق`,sourceGroup:`السنن`,title:`الراحمون يرحمهم الرحمن`,hadith:`«الرَّاحِمُونَ يَرْحَمُهُمُ الرَّحْمَنُ، ارْحَمُوا مَنْ فِي الأَرْضِ يَرْحَمْكُمْ مَنْ فِي السَّمَاءِ»`,source:`رواه الترمذي`,narrator:`عبد الله بن عمرو رضي الله عنهما · حديث صحيح`,sharh:`من أعظم أبواب استجلاب رحمة الله ولطفه أن يرحم العبد الخلق جميعاً؛ بالرفق بالضعفاء والكبار والأطفال والحيوانات، والصفح عن الزلات.`,benefits:[`إظهار الرحمة في المعاملة الأسرية والاجتماعية سبب للبركة.`,`تشمل الرحمة حتى الرفق بالحيوان والنبات وإماطة الأذى.`]},{id:`h-allah-love`,topic:`الإيمان والإحسان`,sourceGroup:`البخاري`,title:`التقرب إلى الله بالفرائض والنوافل`,hadith:`«وَمَا تَقَرَّبَ إِلَيَّ عَبْدِي بِشَيْءٍ أَحَبَّ إِلَيَّ مِمَّا افْتَرَضْتُ عَلَيْهِ، وَمَا يَزَالُ عَبْدِي يَتَقَرَّبُ إِلَيَّ بِالنَّوَافِلِ حَتَّى أُحِبَّهُ»`,source:`رواه البخاري`,narrator:`أبو هريرة رضي الله عنه · حديث قدسي في صحيح البخاري`,sharh:`يُحدّد هذا الحديث القدسي الجليل طريق محبة الله؛ وأساسه المحافظة على الفرائض كالصلوات الخمس، ثم الزيادة من النوافل والسنن والذكر حتى يظفر العبد بولاية الله وحفظه.`,benefits:[`الاهتمام بأداء الفرائض في أوقاتها هو الأساس المتين.`,`النوافل والسنن الرواتب وقيام الليل تجلب محبة الله وتوفيقه.`]},{id:`h-dua-weapon`,topic:`الذكر والدعاء`,sourceGroup:`مسلم`,title:`الاستجابة للدعاء ما لم يستعجل العبد`,hadith:`«لَا يَزَالُ يُسْتَجَابُ لِلْعَبْدِ مَا لَمْ يَدْعُ بِإِثْمٍ أَوْ قَطِيعَةِ رَحِمٍ، مَا لَمْ يَسْتَعْجِلْ»`,source:`رواه مسلم`,narrator:`أبو هريرة رضي الله عنه · صحيح مسلم`,sharh:`يُعلمنا النبي ﷺ أدب الدعاء واليقين بالإجابة مع الصبر والمداومة دون ملل أو يأس، فإن الله إما أن يعجل الإجابة أو يصرف سوءاً أو يدخر الأجر.`,benefits:[`حسن الظن بالله والإلحاح في الدعاء مع الإخلاص وأكل الحلال.`,`ترك الاستعجال واليأس لأن الله أعلم بموعد الخير.`]}],oe=[{id:`tajawal`,label:`تجوال (الافتراضي)`,css:`'Tajawal', system-ui, -apple-system, sans-serif`,sample:`مِحور TV · واجهة التلفاز الذكي`},{id:`cairo`,label:`القاهرة (Cairo)`,css:`'Cairo', system-ui, sans-serif`,sample:`مِحور TV · خطوط عربية متوازنة`},{id:`almarai`,label:`المراعي (Almarai)`,css:`'Almarai', system-ui, sans-serif`,sample:`مِحور TV · قراءة واضحة ومريحة`},{id:`readex`,label:`ريديكس (Readex Pro)`,css:`'Readex Pro', system-ui, sans-serif`,sample:`مِحور TV · تصميم حديث عريض`},{id:`ibmplex`,label:`آي بي إم عربي`,css:`'IBM Plex Sans Arabic', system-ui, sans-serif`,sample:`مِحور TV · دقة تقنية عالية`},{id:`notokufi`,label:`نوتو كوفي (Kufi)`,css:`'Noto Kufi Arabic', system-ui, sans-serif`,sample:`مِحور TV · طابع كوفي معاصر`},{id:`rubik`,label:`روبيك (Rubik)`,css:`'Rubik', system-ui, sans-serif`,sample:`مِحور TV · أرقام وعناوين أنيقة`},{id:`amiri`,label:`الأميري (Amiri)`,css:`'Amiri', Georgia, serif`,sample:`مِحور TV · أصالة الخط النسخي`}],se=[{id:`amiri`,label:`الأميري (الافتراضي)`,css:`'Amiri', 'Scheherazade New', serif`,sample:`﴿بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ﴾`},{id:`scheherazade`,label:`شهرزاد القرآني`,css:`'Scheherazade New', 'Amiri', serif`,sample:`﴿وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ﴾`},{id:`notokufi`,label:`نوتو كوفي الواضح`,css:`'Noto Kufi Arabic', sans-serif`,sample:`﴿إِنَّ مَعَ الْعُسْرِ يُسْرًا﴾`},{id:`cairo`,label:`القاهرة المعاصر`,css:`'Cairo', sans-serif`,sample:`﴿رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً﴾`},{id:`tajawal`,label:`تجوال المريح`,css:`'Tajawal', sans-serif`,sample:`﴿فَاذْكُرُونِي أَذْكُرْكُمْ﴾`}],ce=[{id:`tajawal`,label:`تجوال (الافتراضي)`,css:`'Tajawal', system-ui, sans-serif`},{id:`cairo`,label:`القاهرة الهندسي`,css:`'Cairo', system-ui, sans-serif`},{id:`rubik`,label:`روبيك الرقمي`,css:`'Rubik', system-ui, sans-serif`},{id:`readex`,label:`ريديكس العريض`,css:`'Readex Pro', system-ui, sans-serif`},{id:`ibmplex`,label:`آي بي إم التقني`,css:`'IBM Plex Sans Arabic', system-ui, sans-serif`},{id:`amiri`,label:`الأميري التراثي`,css:`'Amiri', Georgia, serif`}],w=[{id:`quran-cairo`,name:`إذاعة القرآن الكريم (القاهرة)`,city:`القاهرة · بث مباشر`,category:`تلاوات وبرامج دينية`,group:`general`,streamUrl:`https://stream.radiojar.com/8s5u5tpdtwzuv`},{id:`quran-makkah`,name:`إذاعة الحرم المكي المباشرة`,city:`مكة المكرمة · بث مباشر`,category:`تلاوة متواصلة من المسجد الحرام`,group:`general`,streamUrl:`https://n0a.radiojar.com/0tpy1h0kxtzuv`},{id:`radio-sunnah`,name:`إذاعة آيات السكينة والتدبر`,city:`بث إسلامي متواصل`,category:`تلاوات مختارة وأدعية`,group:`general`,streamUrl:`https://backup.qurango.net/radio/mix`},{id:`radio-tarateel`,name:`إذاعة التراتيل القصار والخشوع`,city:`بث قرآني متواصل`,category:`مقاطع خاشعة ومميزة`,group:`general`,streamUrl:`https://backup.qurango.net/radio/tarateel`},{id:`radio-tafseer`,name:`إذاعة المختصر في تفسير القرآن`,city:`بث علمي مباشر`,category:`تلاوة وتفسير مبسط`,group:`general`,streamUrl:`https://backup.qurango.net/radio/mukhtasartafsir`},{id:`radio-adhkar`,name:`إذاعة أذكار الصباح والمساء`,city:`بث روحي متواصل`,category:`أذكار ورقية وأدعية`,group:`general`,streamUrl:`https://backup.qurango.net/radio/athkar_alsabah_walmasa`}],le=[{id:`rec-maher`,name:`الشيخ ماهر المعيقلي`,city:`إمام المسجد الحرام`,category:`حفص عن عاصم`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/maher`},{id:`rec-alafasy`,name:`الشيخ مشاري راشد العفاسي`,city:`الكويت · المصحف المرتل`,category:`حفص عن عاصم`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/mishary_alafasi`},{id:`rec-abdulbasit`,name:`الشيخ عبد الباسط عبد الصمد`,city:`مصر · المصحف المجوّد`,category:`تلاوة خاشعة مجودة`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/abdulbasit_abdulsamad_mojawwad`},{id:`rec-hussary`,name:`الشيخ محمود خليل الحصري`,city:`مصر · المصحف المرتل`,category:`تلاوة تعليمية متقنة`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/mahmoud_khalil_alhussary`},{id:`rec-minshawi`,name:`الشيخ محمد صديق المنشاوي`,city:`مصر · المصحف المرتل`,category:`تلاوة خاشعة`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/mohammed_siddiq_alminshawi`},{id:`rec-dosari`,name:`الشيخ ياسر الدوسري`,city:`إمام المسجد الحرام`,category:`تلاوات الحرمين`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/yasser_aldosari`},{id:`rec-qatami`,name:`الشيخ ناصر القطامي`,city:`الرياض · المصحف المرتل`,category:`تلاوة حجازية مؤثرة`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/nasser_alqatami`},{id:`rec-shuraim`,name:`الشيخ سعود الشريم`,city:`مكة المكرمة`,category:`المصحف المرتل`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/saud_alshuraim`},{id:`rec-sudais`,name:`الشيخ عبد الرحمن السديس`,city:`المسجد الحرام`,category:`المصحف المرتل`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/abdulrahman_alsudaes`},{id:`rec-ghamdi`,name:`الشيخ سعد الغامدي`,city:`المنطقة الشرقية`,category:`المصحف المرتل`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/saad_alghamdi`},{id:`rec-ajmi`,name:`الشيخ أحمد العجمي`,city:`بث قرآني متواصل`,category:`المصحف المرتل`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/ahmad_alajmy`},{id:`rec-fares`,name:`الشيخ فارس عباد`,city:`بث قرآني متواصل`,category:`صوت ندي خاشع`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/fares_abbad`},{id:`rec-jaleel`,name:`الشيخ خالد الجليل`,city:`الرياض · تلاوات مختارة`,category:`تلاوة عراقية وحجازية`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/khalid_aljileel`},{id:`rec-ayyub`,name:`الشيخ محمد أيوب`,city:`إمام المسجد النبوي سابقاً`,category:`المصحف المرتل`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/mohammed_ayyub`},{id:`rec-abkar`,name:`الشيخ إدريس أبكر`,city:`أبوظبي · تلاوات خاشعة`,category:`المصحف المرتل`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/idrees_abkr`},{id:`rec-mustafa`,name:`الشيخ مصطفى إسماعيل`,city:`مصر · مدرسة التلاوة`,category:`تلاوة مجودة`,group:`reciters`,streamUrl:`https://backup.qurango.net/radio/mustafa_ismail`}],ue={PS:[{id:`loc-ps-raya`,name:`رايا أف أم (Raya FM)`,city:`رام الله · فلسطين`,category:`إخبارية ومنوعة محلية`,group:`local`,streamUrl:`https://rstream.hadara.ps/proxy/raya/stream`},{id:`loc-ps-ajyal`,name:`شبكة أجيال الإذاعية`,city:`فلسطين · بث مباشر`,category:`أخبار وبرامج محلية`,group:`local`,streamUrl:`https://streamer.mada.ps:8208/ajyal`},{id:`loc-ps-alhara`,name:`راديو الحارة (بيت لحم)`,city:`بيت لحم · فلسطين`,category:`ثقافة ومجتمع`,group:`local`,streamUrl:`https://stream.radioalhara.net/ra`},{id:`loc-ps-gaza`,name:`إذاعة غزة 106.3 FM`,city:`غزة · فلسطين`,category:`إذاعة محلية`,group:`local`,streamUrl:`https://c2.radioboss.fm:8961/stream`},{id:`loc-ps-sawt`,name:`صوت الغد · طرب`,city:`فلسطين · بث مباشر`,category:`تراث وطرب عربي`,group:`local`,streamUrl:`https://sawtelghad.org:7007/;`}],JO:[{id:`loc-jo-hayat`,name:`إذاعة حياة أف أم (Hayat FM)`,city:`عمّان · الأردن`,category:`محلية إسلامية واجتماعية`,group:`local`,streamUrl:`https://dc1.serverse.com/proxy/kjxwtpdt/stream`},{id:`loc-jo-mazaj`,name:`مزاج أف أم (Mazaj FM)`,city:`عمّان · الأردن`,category:`منوعات وموسيقى`,group:`local`,streamUrl:`https://mazajfm.ice.infomaniak.ch/mazajfm-192.mp3`},{id:`loc-jo-dahab`,name:`راديو دهب الأردن`,city:`عمّان · الأردن`,category:`كلاسيكيات عربية`,group:`local`,streamUrl:`https://dahab.ice.infomaniak.ch/dahab-192.mp3`}],SA:[{id:`loc-sa-alif`,name:`ألف ألف أف أم (AlifAlif FM)`,city:`السعودية · بث مباشر`,category:`برامج شبابية ومنوعة`,group:`local`,streamUrl:`https://alifalifjobs.com/radio/8000/AlifAlifLive.mp3`},{id:`loc-sa-qalon`,name:`إذاعة القارئ علي الحذيفي`,city:`المدينة المنورة · السعودية`,category:`تلاوات الحرم النبوي`,group:`local`,streamUrl:`https://qurango.net/radio/ali_alhuthaifi_qalon`},{id:`loc-sa-makkah`,name:`إذاعة نداء الإسلام والحرم`,city:`مكة المكرمة · السعودية`,category:`إسلامية مباشرة`,group:`local`,streamUrl:`https://n0a.radiojar.com/0tpy1h0kxtzuv`}],EG:[{id:`loc-eg-cairoquran`,name:`إذاعة القرآن الكريم من القاهرة`,city:`القاهرة · مصر`,category:`تراث الإذاعة المصرية`,group:`local`,streamUrl:`https://stream.radiojar.com/8s5u5tpdtwzuv`},{id:`loc-eg-afasy`,name:`إذاعة القرآن · القاهرة والقرّاء`,city:`مصر · بث قرآني`,category:`تلاوة خاشعة`,group:`local`,streamUrl:`https://qurango.net/radio/mustafa_ismail`},{id:`loc-eg-abdulbasit`,name:`إذاعة الشيخ عبد الباسط · مصر`,city:`مصر · مجوّد`,category:`تلاوة مجوّدة`,group:`local`,streamUrl:`https://qurango.net/radio/abdulbasit_abdulsamad_mojawwad`}],AE:[{id:`loc-ae-abkar`,name:`إذاعة القرآن الكريم · الإمارات`,city:`أبوظبي · الإمارات`,category:`تلاوات وبرامج`,group:`local`,streamUrl:`https://qurango.net/radio/idrees_abkr`}],LB:[{id:`loc-lb-vol`,name:`إذاعة صوت لبنان`,city:`بيروت · لبنان`,category:`أخبار وحوارات`,group:`local`,streamUrl:`https://l3.itworkscdn.net/itwaudio/9054/stream`},{id:`loc-lb-liban`,name:`إذاعة لبنان الحر`,city:`بيروت · لبنان`,category:`إخبارية ومنوعة`,group:`local`,streamUrl:`https://edge.mixlr.com/channel/qtqeb`}],MA:[{id:`loc-ma-mars`,name:`راديو مارس (Radio Mars)`,city:`الدار البيضاء · المغرب`,category:`رياضة وأخبار مغربية`,group:`local`,streamUrl:`https://radiomars.ice.infomaniak.ch/radiomars-128.mp3`},{id:`loc-ma-hit`,name:`هيت راديو المغرب (Hit Radio)`,city:`الرباط · المغرب`,category:`منوعات محلية`,group:`local`,streamUrl:`https://stream.zeno.fm/une3a02mb`}]},de=[{id:`adhan-makkah-haram`,name:`أذان الحرم المكي · المقام الحجازي`,muezzin:`مؤذنو المسجد الحرام`,city:`مكة المكرمة · أداء مهيب`,audioUrl:`https://archive.org/download/azaan-of-world-mosques-english/1st%20Haram%20Makkah%20best.mp3`,fallbackAudioUrl:`https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg`},{id:`adhan-makkah-mullah`,name:`أذان المسجد الحرام · مكة المكرمة`,muezzin:`الشيخ علي أحمد ملا`,city:`مكة المكرمة · تسجيل الحرم`,audioUrl:`https://archive.org/download/MakkahFajrAdhan6913SheikhAliMullah/Makkah%20Fajr%20Adhan%206-9-13%20Sheikh%20Ali%20Mullah.mp3`,fallbackAudioUrl:`https://archive.org/download/azaan-of-world-mosques-english/1st%20Haram%20Makkah%20best.mp3`},{id:`adhan-madinah-sunbul`,name:`أذان المسجد النبوي · المدينة المنورة`,muezzin:`مؤذنو المسجد النبوي`,city:`المدينة المنورة · المسجد النبوي`,audioUrl:`https://archive.org/download/31813MadinahFajrAdhanSheikhSunbul/31-8-13%20Madinah%20Fajr%20Adhan%20Sheikh%20Sunbul.mp3`,fallbackAudioUrl:`https://archive.org/download/Athan_Mawsoa_mp3/013.mp3`},{id:`adhan-aqsa-qazzaz`,name:`أذان المسجد الأقصى المبارك`,muezzin:`المؤذن ناجي القزاز`,city:`القدس الشريف`,audioUrl:`https://archive.org/download/azaan-of-world-mosques-english/Al-Aqsa%20Masjid%20Naaji%20Qazzaaz.mp3`,fallbackAudioUrl:`https://archive.org/download/Athan_Mawsoa_mp3/016.mp3`},{id:`adhan-abdulbasit`,name:`أذان الشيخ عبد الباسط عبد الصمد`,muezzin:`الشيخ عبد الباسط عبد الصمد`,city:`القاهرة · أداء خاشع نادر`,audioUrl:`https://archive.org/download/azaan-of-world-mosques-english/Cairo%20Abdul%20Baset.mp3`,fallbackAudioUrl:`https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg`},{id:`adhan-husary`,name:`أذان الشيخ محمود خليل الحصري`,muezzin:`الشيخ محمود خليل الحصري`,city:`القاهرة · أداء وقور متقن`,audioUrl:`https://archive.org/download/azaan-of-world-mosques-english/Cairo%20Al%20Hosari.mp3`,fallbackAudioUrl:`https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg`},{id:`adhan-banna`,name:`أذان الشيخ محمود علي البنا`,muezzin:`الشيخ محمود علي البنا`,city:`مصر · مدرسة التلاوة`,audioUrl:`https://archive.org/download/azaan-of-world-mosques-english/Cairo%20Mohammed%20Al%20Banna.mp3`,fallbackAudioUrl:`https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg`},{id:`adhan-shuaisha`,name:`أذان الشيخ أبو العينين شعيشع`,muezzin:`الشيخ أبو العينين شعيشع`,city:`القاهرة · تسجيل تراثي نقي`,audioUrl:`https://archive.org/download/azaan-of-world-mosques-english/Cairo%20Shuaisha.mp3`,fallbackAudioUrl:`https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg`},{id:`adhan-rufaat`,name:`أذان الشيخ محمد رفعت`,muezzin:`الشيخ محمد رفعت`,city:`القاهرة · أداء تراثي خاشع`,audioUrl:`https://archive.org/download/Athan_Mawsoa_mp3/026.mp3`,fallbackAudioUrl:`https://archive.org/download/azaan-of-world-mosques-english/Azan.ogg`},{id:`adhan-alafasy`,name:`أذان الشيخ مشاري راشد العفاسي`,muezzin:`الشيخ مشاري العفاسي`,city:`الكويت · أداء حجازي`,audioUrl:`https://archive.org/download/adhan.notifications/Mishary_Rashid_al_Afasy_Fajr_Adhan.mp3`,fallbackAudioUrl:`https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg`},{id:`adhan-qatami`,name:`أذان الشيخ ناصر القطامي`,muezzin:`الشيخ ناصر القطامي`,city:`الرياض · أداء مؤثر`,audioUrl:`https://archive.org/download/adhan.notifications/Nasser_al_Qatami_Adhan.mp3`,fallbackAudioUrl:`https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg`},{id:`adhan-naeine`,name:`أذان الشيخ أحمد نعينع`,muezzin:`الشيخ أحمد نعينع`,city:`القاهرة · أداء مصري أصيل`,audioUrl:`https://archive.org/download/Athan_Mawsoa_mp3/024.mp3`,fallbackAudioUrl:`https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg`},{id:`adhan-mutawalli`,name:`أذان الشيخ السيد متولي العال`,muezzin:`الشيخ السيد متولي العال`,city:`لبنان · مقام خاشع`,audioUrl:`https://archive.org/download/Athan_Mawsoa_mp3/032.mp3`,fallbackAudioUrl:`https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg`},{id:`adhan-dubai`,name:`أذان دبي · الإمارات العربية المتحدة`,muezzin:`مؤذنو دبي`,city:`دبي · نداء إماراتي`,audioUrl:`https://archive.org/download/Athan_Mawsoa_mp3/011.mp3`,fallbackAudioUrl:`https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg`},{id:`adhan-ahmad-haddad`,name:`أذان الشيخ أحمد الحداد`,muezzin:`الشيخ أحمد الحداد`,city:`أداء مميز · تسجيل نقي`,audioUrl:`https://archive.org/download/Islamic_Tape-34_uP_bY_mUSLEm/136_uP_bY_mUSLEm.Ettounssi.mp3`,fallbackAudioUrl:`https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg`}],fe=[{id:`fajr-madinah`,name:`حي على الصلاة · المسجد النبوي (الفجر)`,muezzin:`المدينة المنورة · الصلاة خير من النوم`,city:`مخصص لأذان الفجر`,audioUrl:`https://archive.org/download/Athan_Mawsoa_mp3/014.mp3`,fallbackAudioUrl:`https://archive.org/download/adhan.notifications/Mishary_Rashid_al_Afasy_Fajr_Adhan.mp3`},{id:`fajr-aqsa`,name:`أذان الفجر · المسجد الأقصى المبارك`,muezzin:`القدس الشريف · نداء الفجر`,city:`فلسطين · الصلاة خير من النوم`,audioUrl:`https://archive.org/download/Athan_Mawsoa_mp3/015.mp3`,fallbackAudioUrl:`https://archive.org/download/Athan_Mawsoa_mp3/014.mp3`},{id:`fajr-makkah`,name:`أذان الفجر · المسجد الحرام`,muezzin:`مكة المكرمة · نداء الفجر`,city:`الصلاة خير من النوم`,audioUrl:`https://archive.org/download/Athan_Mawsoa_mp3/008.mp3`,fallbackAudioUrl:`https://archive.org/download/azaan-of-world-mosques-english/2nd%20Fajr%20Haram%20Makkah%20best.mp3`},{id:`fajr-alafasy`,name:`أذان الفجر · الشيخ مشاري العفاسي`,muezzin:`الشيخ مشاري راشد العفاسي`,city:`الكويت · أداء الفجر`,audioUrl:`https://archive.org/download/adhan.notifications/Mishary_Rashid_al_Afasy_Fajr_Adhan.mp3`,fallbackAudioUrl:`https://archive.org/download/Athan_Mawsoa_mp3/014.mp3`},{id:`fajr-same`,name:`نفس صوت المؤذن المختار للأذان`,muezzin:`توحيد الصوت لكل الصلوات`,city:`يستخدم اختيار صوت المؤذن العام`,audioUrl:``,fallbackAudioUrl:``}],pe=`https://archive.org/download/adhan.notifications/Dua_after_Adhan.mp3`,me=`اللهم رب هذه الدعوة التامة، والصلاة القائمة، آتِ محمداً الوسيلة والفضيلة، وابعثه مقاماً محموداً الذي وعدته.`,he=[{id:`auto`,label:`تلقائي حسب البلد المختار`},{id:`3`,label:`رابطة العالم الإسلامي (MWL)`},{id:`4`,label:`أم القرى (السعودية)`},{id:`2`,label:`أمريكا الشمالية (ISNA)`},{id:`5`,label:`الهيئة المصرية العامة للمساحة`},{id:`9`,label:`الكويت`},{id:`10`,label:`قطر`},{id:`8`,label:`الإمارات العربية المتحدة / دبي`},{id:`23`,label:`وزارة الأوقاف والشؤون الإسلامية (الأردن)`},{id:`1`,label:`جامعة العلوم الإسلامية بكراتشي`}],ge=[],T=[{id:`bd-1`,name:`ذكرى عائلية خاصة`,day:18,month:12},{id:`bd-2`,name:`عيد ميلاد صديق مقرّب`,day:14,month:1}],_e=[{id:`hijri-newyear`,name:`رأس السنة الهجرية`,hMonth:1,hDay:1},{id:`ashura`,name:`يوم عاشوراء`,hMonth:1,hDay:10},{id:`mawlid`,name:`ذكرى المولد النبوي الشريف`,hMonth:3,hDay:12},{id:`isra`,name:`ليلة الإسراء والمعراج`,hMonth:7,hDay:27},{id:`shaban15`,name:`ليلة النصف من شعبان`,hMonth:8,hDay:15},{id:`ramadan`,name:`بداية شهر رمضان المبارك`,hMonth:9,hDay:1},{id:`qadr`,name:`ليلة القدر (27 رمضان)`,hMonth:9,hDay:27},{id:`fitr`,name:`عيد الفطر السعيد`,hMonth:10,hDay:1},{id:`arafah`,name:`يوم عرفة`,hMonth:12,hDay:9},{id:`adha`,name:`عيد الأضحى المبارك`,hMonth:12,hDay:10}],et=[{id:`new-year`,name:`رأس السنة الميلادية`,gMonth:1,gDay:1},{id:`women-day`,name:`اليوم العالمي للمرأة`,gMonth:3,gDay:8},{id:`mothers-day`,name:`عيد الأم`,gMonth:3,gDay:21},{id:`earth-day`,name:`يوم الأرض العالمي`,gMonth:4,gDay:22},{id:`labor-day`,name:`يوم العمال العالمي`,gMonth:5,gDay:1},{id:`environment-day`,name:`اليوم العالمي للبيئة`,gMonth:6,gDay:5},{id:`youth-day`,name:`اليوم العالمي للشباب`,gMonth:8,gDay:12},{id:`peace-day`,name:`اليوم الدولي للسلام`,gMonth:9,gDay:21},{id:`teachers-day`,name:`اليوم العالمي للمعلم`,gMonth:10,gDay:5},{id:`arabic-lang-day`,name:`اليوم العالمي للغة العربية`,gMonth:12,gDay:18}],tt={worldNews:[{id:`aljazeera`,name:`الجزيرة نت`},{id:`bbc`,name:`بي بي سي عربي`},{id:`alarabiya`,name:`العربية نت`},{id:`skynews`,name:`سكاي نيوز عربية`},{id:`alsharq`,name:`الشرق`},{id:`almarsad`,name:`المرصد`},{id:`alroya`,name:`الروية`},{id:`alwatansy`,name:`الوطن (سوريا)`},{id:`alyaoum24`,name:`اليوم 24`},{id:`baghdadtoday`,name:`بغداد اليوم`},{id:`eanlibya`,name:`عن Libya`},{id:`echorouk`,name:`الشروق (الجزائر)`},{id:`ennahar`,name:`النهار`},{id:`lbcgroup`,name:`LBC`},{id:`mosaiquefm`,name:`موزاييك`},{id:`palinfo`,name:`فلسطين أونلاين`},{id:`raya`,name:`الراية`},{id:`sanasy`,name:`سانا`},{id:`shafaq`,name:`شفق`},{id:`almasryalyoum`,name:`المصري اليوم`},{id:`almodon`,name:`المدن`},{id:`alquds`,name:`القدس`},{id:`altaghyeer`,name:`التغيير`},{id:`alwatansa`,name:`الوطن (السعودية)`},{id:`alwatan_kw`,name:`الوطن (الكويت)`},{id:`aljarida`,name:`الجريدة`},{id:`alraimedia`,name:`الراي`},{id:`omandaily`,name:`عمان`},{id:`okaz`,name:`عكاظ`},{id:`yemenmonitor`,name:`يمن مونيتور`},{id:`alchourouk`,name:`الشروق (تونس)`},{id:`hespress`,name:`هسبريس`},{id:`aawsat`,name:`الشرق الأوسط`},{id:`world_google`,name:`العالم (Google)`}],localNews:[{id:`city_local`,name:`أخبار المدينة والموقع`},{id:`wafa`,name:`وكالة وفا`},{id:`maan`,name:`وكالة معاً`},{id:`arab48`,name:`عرب 48 · المحليات`}],techNews:[{id:`aitnews`,name:`البوابة العربية للتقنية`},{id:`techworld`,name:`عالم التقنية`},{id:`unlimit`,name:`التقنية بلا حدود`},{id:`arageek`,name:`أراجيك تك`}]},nt={worldNews:[{sourceId:`aljazeera`,source:`الجزيرة نت`,headline:`الأسواق العالمية تترقب بيانات التضخم وسط استقرار نسبي في الذهب والطاقة`,time:`منذ ساعة`,readTime:`3 دقائق`,summary:`سجلت الأسواق الدولية تحركات حذرة قبل بيانات التضخم ومراجعات البنوك المركزية لأسعار الفائدة.`,bullets:[`حافظ الذهب على تداوله أعلى 2640 دولاراً للأونصة.`,`استقرار أسعار خام برنت قرب 72.40 دولاراً.`]},{sourceId:`bbc`,source:`بي بي سي عربي`,headline:`مبادرات دولية لتوسيع مشاريع الربط الكهربائي النظيف وخفض الفاقد الشبكي`,time:`منذ ساعتين`,readTime:`دقيقتان`,summary:`اتفقت عدة دول على تعزيز شبكات الربط للطاقة المتجددة لتأمين احتياجات الذروة الموسمية.`,bullets:[`تخصيص استثمارات لكابلات نقل عالية الجهد.`,`تشغيل منصات مراقبة ذكية لتوزيع الأحمال.`]},{sourceId:`alarabiya`,source:`العربية نت`,headline:`نمو ملحوظ في حركة السياحة الشتوية والرحلات الإقليمية بالشرق الأوسط`,time:`منذ 3 ساعات`,readTime:`دقيقتان`,summary:`أظهرت بيانات السفر ارتفاعاً في حجوزات الوجهات الدافئة والبرامج الثقافية خلال فصل الشتاء.`,bullets:[`زيادة الرحلات المباشرة بنسبة 14%.`,`توسع الاعتماد على خدمات الحجز الرقمي.`]},{sourceId:`skynews`,source:`سكاي نيوز عربية`,headline:`منتديات اقتصادية عالمية تناقش سلاسل الإمداد الذكية والتحول الرقمي التجاري`,time:`منذ 5 ساعات`,readTime:`3 دقائق`,summary:`تركزت الجلسات الدولية على تسريع التحول الرقمي في الموانئ وسلاسل الإمداد العالمية.`,bullets:[`إدخال أنظمة تتبع فوري للشحنات.`,`تقليص زمن التخليص الجمركي إلكترونياً.`]}],localNews:[{sourceId:`city_local`,source:`أخبار الموقع المحلي`,headline:`الأرصاد المحلية: أجواء لطيفة نهاراً مع برودة نسبية خلال ساعات الليل والصباح الباكر`,time:`منذ ساعة`,readTime:`دقيقتان`,summary:`تسود أجواء مستقرة نسبياً مع ظهور سحب متفرقة وفرصة لزخات خفيفة في المناطق الجبلية والساحلية.`,bullets:[`اعتدال حركة الرياح الغربية في ساعات الظهيرة.`,`دعوات لمتابعة النشرات الجوية اليومية.`]},{sourceId:`wafa`,source:`وكالة وفا`,headline:`توسع مشاريع الطاقة الشمسية في البلديات والمدارس لتعزيز استدامة الخدمات`,time:`منذ ساعتين`,readTime:`3 دقائق`,summary:`أنجزت هيئات محلية تركيب منظومات شمسية جديدة لدعم المدارس والمرافق البلدية وخفض تكاليف التشغيل.`,bullets:[`تغطية 18 مرفقاً تعليمياً وصحياً.`,`خفض متوقع في فاتورة الطاقة بنسبة 35%.`]},{sourceId:`maan`,source:`وكالة معاً`,headline:`حركة نشطة في الأسواق الزراعية مع ذروة موسم الحمضيات والتمور في الأغوار`,time:`منذ 4 ساعات`,readTime:`دقيقتان`,summary:`شهدت الأسواق المحلية وفرة في المحاصيل الشتوية وبرامج دعم لتسويق المنتجات الزراعية الوطنية.`,bullets:[`ارتفاع جودة المحاصيل هذا الموسم.`,`معارض أسبوعية لدعم المنتجين المحليين.`]},{sourceId:`arab48`,source:`عرب 48 · المحليات`,headline:`انطلاق برامج ثقافية ومبادرات شبابية رقمية في المراكز المجتمعية`,time:`منذ 6 ساعات`,readTime:`دقيقتان`,summary:`تنظم مراكز ثقافية ورشات عمل مجانية حول المهارات الرقمية والعمل التطوعي المجتمعي.`,bullets:[`مشاركة واسعة من طلبة الجامعات والمدارس.`,`توفير منصات تعليمية مفتوحة للجميع.`]}],techNews:[{sourceId:`aitnews`,source:`البوابة العربية للتقنية`,headline:`معالجات الشاشات الذكية ترفع كفاءة التباين التلقائي وتخفض استهلاك الطاقة`,time:`منذ ساعة`,readTime:`دقيقتان`,summary:`تعتمد الأجيال الحديثة من أجهزة التلفاز الذكي خوارزميات ضبط إضاءة ديناميكية تحسن وضوح الصورة وتوفر الكهرباء.`,bullets:[`خفض استهلاك الطاقة بنسبة 22% ليلاً.`,`تحسين راحة العين عند المشاهدة الطويلة.`]},{sourceId:`techworld`,source:`عالم التقنية`,headline:`تحديثات جديدة لأنظمة التلفاز الذكي تحسّن استجابة البحث الصوتي باللغة العربية`,time:`منذ 3 ساعات`,readTime:`3 دقائق`,summary:`تركز التحديثات البرمجية الحديثة على معالجة الأوامر الصوتية العربية بسرعة ودقة أعلى داخل واجهات التلفاز.`,bullets:[`تحسن دقة التعرف على اللهجات العربية.`,`دعم أفضل للتنقل عبر جهاز التحكم عن بُعد.`]},{sourceId:`unlimit`,source:`التقنية بلا حدود`,headline:`انتشار موجهات Wi-Fi 7 يعزز استقرار البث بدقة 4K و8K دون تقطيع`,time:`منذ 5 ساعات`,readTime:`دقيقتان`,summary:`تقدم شبكات الجيل السابع سرعات أعلى وزمن استجابة منخفضاً لبث الفيديو عالي الدقة في المنازل.`,bullets:[`انتقال سلس بين نطاقات التردد اللاسلكية.`,`أداء مستقر لتعدد الأجهزة المتصلة.`]},{sourceId:`arageek`,source:`أراجيك تك`,headline:`أدوات الذكاء الاصطناعي المحلية تسرّع الترجمة الفورية وتلخيص الأخبار على الشاشات`,time:`منذ 7 ساعات`,readTime:`3 دقائق`,summary:`بدأت المنصات الذكية بدمج نماذج خفيفة لتلخيص المقالات والأخبار وتقديم قراءة مريحة على الشاشات الكبيرة.`,bullets:[`تلخيص فوري مع الحفاظ على دقة المصدر.`,`دعم متنامٍ للمحتوى العربي المعاصر.`]}]},E=[{code:`PS`,name:`فلسطين`,timeZone:`Asia/Hebron`,method:3,gl:`PS`,ceid:`PS:ar`,currencyCode:`ILS`,currencyName:`الشيكل`,currencySymbol:`₪`,cities:[{id:`jericho`,name:`أريحا`,lat:31.8611,lon:35.4618,timeZone:`Asia/Hebron`},{id:`jerusalem`,name:`القدس`,lat:31.7683,lon:35.2137,timeZone:`Asia/Hebron`},{id:`ramallah`,name:`رام الله والبيرة`,lat:31.9038,lon:35.2034,timeZone:`Asia/Hebron`},{id:`nablus`,name:`نابلس`,lat:32.2211,lon:35.2544,timeZone:`Asia/Hebron`},{id:`hebron`,name:`الخليل`,lat:31.5326,lon:35.0998,timeZone:`Asia/Hebron`},{id:`bethlehem`,name:`بيت لحم`,lat:31.7054,lon:35.2024,timeZone:`Asia/Hebron`},{id:`jenin`,name:`جنين`,lat:32.4609,lon:35.3005,timeZone:`Asia/Hebron`},{id:`tulkarm`,name:`طولكرم`,lat:32.3104,lon:35.0286,timeZone:`Asia/Hebron`},{id:`qalqilya`,name:`قلقيلية`,lat:32.1897,lon:34.9706,timeZone:`Asia/Hebron`},{id:`tubas`,name:`طوباس`,lat:32.3209,lon:35.3699,timeZone:`Asia/Hebron`},{id:`salfit`,name:`سلفيت`,lat:32.085,lon:35.1803,timeZone:`Asia/Hebron`},{id:`halhul`,name:`حلحول`,lat:31.5806,lon:35.1025,timeZone:`Asia/Hebron`},{id:`yatta`,name:`يطا`,lat:31.4481,lon:35.0906,timeZone:`Asia/Hebron`},{id:`dura`,name:`دورا`,lat:31.5076,lon:35.0281,timeZone:`Asia/Hebron`},{id:`birzeit`,name:`بيرزيت`,lat:31.9736,lon:35.1972,timeZone:`Asia/Hebron`},{id:`beit-jala`,name:`بيت جالا`,lat:31.715,lon:35.1869,timeZone:`Asia/Hebron`},{id:`beit-sahour`,name:`بيت ساحور`,lat:31.7003,lon:35.225,timeZone:`Asia/Hebron`},{id:`gaza`,name:`غزة`,lat:31.5017,lon:34.4668,timeZone:`Asia/Gaza`},{id:`khan-yunis`,name:`خان يونس`,lat:31.3462,lon:34.306,timeZone:`Asia/Gaza`},{id:`rafah`,name:`رفح`,lat:31.2969,lon:34.2455,timeZone:`Asia/Gaza`},{id:`deir-al-balah`,name:`دير البلح`,lat:31.4175,lon:34.3519,timeZone:`Asia/Gaza`},{id:`jabalia`,name:`جباليا`,lat:31.5281,lon:34.4831,timeZone:`Asia/Gaza`},{id:`beit-hanoun`,name:`بيت حانون`,lat:31.5392,lon:34.5356,timeZone:`Asia/Gaza`},{id:`nazareth`,name:`الناصرة`,lat:32.6996,lon:35.3035,timeZone:`Asia/Hebron`},{id:`haifa`,name:`حيفا`,lat:32.794,lon:34.9896,timeZone:`Asia/Hebron`},{id:`jaffa`,name:`يافا`,lat:32.0524,lon:34.7516,timeZone:`Asia/Hebron`},{id:`acre`,name:`عكا`,lat:32.9278,lon:35.0817,timeZone:`Asia/Hebron`},{id:`lod`,name:`اللد`,lat:31.9514,lon:34.8953,timeZone:`Asia/Hebron`},{id:`ramla`,name:`الرملة`,lat:31.9292,lon:34.8656,timeZone:`Asia/Hebron`},{id:`beersheba`,name:`بئر السبع`,lat:31.2518,lon:34.7913,timeZone:`Asia/Hebron`},{id:`umm-al-fahm`,name:`أم الفحم`,lat:32.5173,lon:35.1526,timeZone:`Asia/Hebron`},{id:`sakhnin`,name:`سخنين`,lat:32.8647,lon:35.2972,timeZone:`Asia/Hebron`},{id:`shefa-amr`,name:`شفاعمرو`,lat:32.8056,lon:35.1711,timeZone:`Asia/Hebron`},{id:`safed`,name:`صفد`,lat:32.9646,lon:35.496,timeZone:`Asia/Hebron`},{id:`tiberias`,name:`طبريا`,lat:32.7922,lon:35.5312,timeZone:`Asia/Hebron`}]},{code:`JO`,name:`الأردن`,timeZone:`Asia/Amman`,method:23,gl:`JO`,ceid:`JO:ar`,currencyCode:`JOD`,currencyName:`الدينار الأردني`,currencySymbol:`د.أ`,cities:[{id:`amman`,name:`عمّان`,lat:31.9539,lon:35.9106,timeZone:`Asia/Amman`},{id:`irbid`,name:`إربد`,lat:32.5568,lon:35.8469,timeZone:`Asia/Amman`},{id:`zarqa`,name:`الزرقاء`,lat:32.0728,lon:36.088,timeZone:`Asia/Amman`},{id:`aqaba`,name:`العقبة`,lat:29.5321,lon:35.0063,timeZone:`Asia/Amman`},{id:`salt`,name:`السلط`,lat:32.0392,lon:35.7272,timeZone:`Asia/Amman`},{id:`madaba`,name:`مأدبا`,lat:31.716,lon:35.7939,timeZone:`Asia/Amman`},{id:`karak`,name:`الكرك`,lat:31.1853,lon:35.7048,timeZone:`Asia/Amman`},{id:`jarash`,name:`جرش`,lat:32.2747,lon:35.8961,timeZone:`Asia/Amman`},{id:`maan-jo`,name:`معان`,lat:30.1949,lon:35.7342,timeZone:`Asia/Amman`}]},{code:`SA`,name:`المملكة العربية السعودية`,timeZone:`Asia/Riyadh`,method:4,gl:`SA`,ceid:`SA:ar`,currencyCode:`SAR`,currencyName:`الريال السعودي`,currencySymbol:`ر.س`,cities:[{id:`riyadh`,name:`الرياض`,lat:24.7136,lon:46.6753,timeZone:`Asia/Riyadh`},{id:`makkah`,name:`مكة المكرمة`,lat:21.3891,lon:39.8579,timeZone:`Asia/Riyadh`},{id:`madinah`,name:`المدينة المنورة`,lat:24.5247,lon:39.5692,timeZone:`Asia/Riyadh`},{id:`jeddah`,name:`جدة`,lat:21.4858,lon:39.1925,timeZone:`Asia/Riyadh`},{id:`dammam`,name:`الدمام`,lat:26.4207,lon:50.0888,timeZone:`Asia/Riyadh`},{id:`taif`,name:`الطائف`,lat:21.2703,lon:40.4158,timeZone:`Asia/Riyadh`},{id:`abha`,name:`أبها`,lat:18.2164,lon:42.5053,timeZone:`Asia/Riyadh`},{id:`tabuk`,name:`تبوك`,lat:28.3835,lon:36.5662,timeZone:`Asia/Riyadh`}]},{code:`EG`,name:`مصر`,timeZone:`Africa/Cairo`,method:5,gl:`EG`,ceid:`EG:ar`,currencyCode:`EGP`,currencyName:`الجنيه المصري`,currencySymbol:`ج.م`,cities:[{id:`cairo`,name:`القاهرة`,lat:30.0444,lon:31.2357,timeZone:`Africa/Cairo`},{id:`alexandria`,name:`الإسكندرية`,lat:31.2001,lon:29.9187,timeZone:`Africa/Cairo`},{id:`giza`,name:`الجيزة`,lat:30.0131,lon:31.2089,timeZone:`Africa/Cairo`},{id:`mansoura`,name:`المنصورة`,lat:31.0409,lon:31.3785,timeZone:`Africa/Cairo`},{id:`luxor`,name:`الأقصر`,lat:25.6872,lon:32.6396,timeZone:`Africa/Cairo`},{id:`aswan`,name:`أسوان`,lat:24.0889,lon:32.8998,timeZone:`Africa/Cairo`},{id:`port-said`,name:`بورسعيد`,lat:31.2653,lon:32.3019,timeZone:`Africa/Cairo`},{id:`sharm`,name:`شرم الشيخ`,lat:27.9158,lon:34.33,timeZone:`Africa/Cairo`}]},{code:`AE`,name:`الإمارات العربية المتحدة`,timeZone:`Asia/Dubai`,method:8,gl:`AE`,ceid:`AE:ar`,currencyCode:`AED`,currencyName:`الدرهم الإماراتي`,currencySymbol:`د.إ`,cities:[{id:`abudhabi`,name:`أبوظبي`,lat:24.4539,lon:54.3773,timeZone:`Asia/Dubai`},{id:`dubai`,name:`دبي`,lat:25.2048,lon:55.2708,timeZone:`Asia/Dubai`},{id:`sharjah`,name:`الشارقة`,lat:25.3463,lon:55.4209,timeZone:`Asia/Dubai`},{id:`alain`,name:`العين`,lat:24.1302,lon:55.8023,timeZone:`Asia/Dubai`},{id:`ajman`,name:`عجمان`,lat:25.4052,lon:55.5136,timeZone:`Asia/Dubai`},{id:`ras-alkhaimah`,name:`رأس الخيمة`,lat:25.7895,lon:55.9432,timeZone:`Asia/Dubai`}]},{code:`QA`,name:`قطر`,timeZone:`Asia/Qatar`,method:10,gl:`QA`,ceid:`QA:ar`,currencyCode:`QAR`,currencyName:`الريال القطري`,currencySymbol:`ر.ق`,cities:[{id:`doha`,name:`الدوحة`,lat:25.2854,lon:51.531,timeZone:`Asia/Qatar`},{id:`alwakrah`,name:`الوكرة`,lat:25.1715,lon:51.6034,timeZone:`Asia/Qatar`},{id:`alkhor`,name:`الخور`,lat:25.6804,lon:51.4969,timeZone:`Asia/Qatar`}]},{code:`KW`,name:`الكويت`,timeZone:`Asia/Kuwait`,method:9,gl:`KW`,ceid:`KW:ar`,currencyCode:`KWD`,currencyName:`الدينار الكويتي`,currencySymbol:`د.ك`,cities:[{id:`kuwait-city`,name:`مدينة الكويت`,lat:29.3759,lon:47.9774,timeZone:`Asia/Kuwait`},{id:`hawalli`,name:`حولي`,lat:29.3328,lon:48.0286,timeZone:`Asia/Kuwait`},{id:`ahmadi`,name:`الأحمدي`,lat:29.0769,lon:48.0838,timeZone:`Asia/Kuwait`},{id:`jahra`,name:`الجهراء`,lat:29.3375,lon:47.6581,timeZone:`Asia/Kuwait`}]},{code:`BH`,name:`البحرين`,timeZone:`Asia/Bahrain`,method:8,gl:`BH`,ceid:`BH:ar`,currencyCode:`BHD`,currencyName:`الدينار البحريني`,currencySymbol:`د.ب`,cities:[{id:`manama`,name:`المنامة`,lat:26.2285,lon:50.586,timeZone:`Asia/Bahrain`},{id:`muharraq`,name:`المحرق`,lat:26.2572,lon:50.6119,timeZone:`Asia/Bahrain`},{id:`riffa`,name:`الرفاع`,lat:26.13,lon:50.555,timeZone:`Asia/Bahrain`}]},{code:`OM`,name:`سلطنة عُمان`,timeZone:`Asia/Muscat`,method:8,gl:`OM`,ceid:`OM:ar`,currencyCode:`OMR`,currencyName:`الريال العُماني`,currencySymbol:`ر.ع`,cities:[{id:`muscat`,name:`مسقط`,lat:23.588,lon:58.3829,timeZone:`Asia/Muscat`},{id:`salalah`,name:`صلالة`,lat:17.0151,lon:54.0924,timeZone:`Asia/Muscat`},{id:`nizwa`,name:`نزوى`,lat:22.9333,lon:57.5333,timeZone:`Asia/Muscat`},{id:`sohar`,name:`صحار`,lat:24.3643,lon:56.7468,timeZone:`Asia/Muscat`}]},{code:`LB`,name:`لبنان`,timeZone:`Asia/Beirut`,method:3,gl:`LB`,ceid:`LB:ar`,currencyCode:`LBP`,currencyName:`الليرة اللبنانية`,currencySymbol:`ل.ل`,cities:[{id:`beirut`,name:`بيروت`,lat:33.8938,lon:35.5018,timeZone:`Asia/Beirut`},{id:`tripoli-lb`,name:`طرابلس`,lat:34.4367,lon:35.8497,timeZone:`Asia/Beirut`},{id:`sidon`,name:`صيدا`,lat:33.5571,lon:35.3729,timeZone:`Asia/Beirut`},{id:`tyre`,name:`صور`,lat:33.2705,lon:35.2038,timeZone:`Asia/Beirut`},{id:`baalbek`,name:`بعلبك`,lat:34.0058,lon:36.2181,timeZone:`Asia/Beirut`}]},{code:`SY`,name:`سوريا`,timeZone:`Asia/Damascus`,method:3,gl:`SY`,ceid:`SY:ar`,currencyCode:`SYP`,currencyName:`الليرة السورية`,currencySymbol:`ل.س`,cities:[{id:`damascus`,name:`دمشق`,lat:33.5138,lon:36.2765,timeZone:`Asia/Damascus`},{id:`aleppo`,name:`حلب`,lat:36.2021,lon:37.1343,timeZone:`Asia/Damascus`},{id:`homs`,name:`حمص`,lat:34.7324,lon:36.7137,timeZone:`Asia/Damascus`},{id:`latakia`,name:`اللاذقية`,lat:35.5317,lon:35.7901,timeZone:`Asia/Damascus`},{id:`hama`,name:`حماة`,lat:35.1318,lon:36.7578,timeZone:`Asia/Damascus`}]},{code:`IQ`,name:`العراق`,timeZone:`Asia/Baghdad`,method:3,gl:`IQ`,ceid:`IQ:ar`,currencyCode:`IQD`,currencyName:`الدينار العراقي`,currencySymbol:`د.ع`,cities:[{id:`baghdad`,name:`بغداد`,lat:33.3152,lon:44.3661,timeZone:`Asia/Baghdad`},{id:`basra`,name:`البصرة`,lat:30.5085,lon:47.7804,timeZone:`Asia/Baghdad`},{id:`erbil`,name:`أربيل`,lat:36.1911,lon:44.0092,timeZone:`Asia/Baghdad`},{id:`mosul`,name:`الموصل`,lat:36.335,lon:43.1189,timeZone:`Asia/Baghdad`},{id:`najaf`,name:`النجف`,lat:31.9985,lon:44.3398,timeZone:`Asia/Baghdad`},{id:`karbala`,name:`كربلاء`,lat:32.616,lon:44.0249,timeZone:`Asia/Baghdad`}]},{code:`YE`,name:`اليمن`,timeZone:`Asia/Aden`,method:4,gl:`YE`,ceid:`YE:ar`,currencyCode:`YER`,currencyName:`الريال اليمني`,currencySymbol:`ر.ي`,cities:[{id:`sanaa`,name:`صنعاء`,lat:15.3694,lon:44.191,timeZone:`Asia/Aden`},{id:`aden`,name:`عدن`,lat:12.7855,lon:45.0187,timeZone:`Asia/Aden`},{id:`taiz`,name:`تعز`,lat:13.5795,lon:44.0209,timeZone:`Asia/Aden`},{id:`mukalla`,name:`المكلا`,lat:14.5425,lon:49.1242,timeZone:`Asia/Aden`}]},{code:`SD`,name:`السودان`,timeZone:`Africa/Khartoum`,method:5,gl:`SD`,ceid:`SD:ar`,currencyCode:`SDG`,currencyName:`الجنيه السوداني`,currencySymbol:`ج.س`,cities:[{id:`khartoum`,name:`الخرطوم`,lat:15.5007,lon:32.5599,timeZone:`Africa/Khartoum`},{id:`omdurman`,name:`أم درمان`,lat:15.6445,lon:32.4777,timeZone:`Africa/Khartoum`},{id:`port-sudan`,name:`بورتسودان`,lat:19.6158,lon:37.2164,timeZone:`Africa/Khartoum`}]},{code:`LY`,name:`ليبيا`,timeZone:`Africa/Tripoli`,method:5,gl:`LY`,ceid:`LY:ar`,currencyCode:`LYD`,currencyName:`الدينار الليبي`,currencySymbol:`د.ل`,cities:[{id:`tripoli-ly`,name:`طرابلس`,lat:32.8872,lon:13.1913,timeZone:`Africa/Tripoli`},{id:`benghazi`,name:`بنغازي`,lat:32.1194,lon:20.0868,timeZone:`Africa/Tripoli`},{id:`misrata`,name:`مصراتة`,lat:32.3754,lon:15.0925,timeZone:`Africa/Tripoli`}]},{code:`TN`,name:`تونس`,timeZone:`Africa/Tunis`,method:18,gl:`TN`,ceid:`TN:ar`,currencyCode:`TND`,currencyName:`الدينار التونسي`,currencySymbol:`د.ت`,cities:[{id:`tunis`,name:`تونس`,lat:36.8065,lon:10.1815,timeZone:`Africa/Tunis`},{id:`sfax`,name:`صفاقس`,lat:34.7406,lon:10.7603,timeZone:`Africa/Tunis`},{id:`sousse`,name:`سوسة`,lat:35.8256,lon:10.6369,timeZone:`Africa/Tunis`},{id:`kairouan`,name:`القيروان`,lat:35.6781,lon:10.0963,timeZone:`Africa/Tunis`}]},{code:`DZ`,name:`الجزائر`,timeZone:`Africa/Algiers`,method:19,gl:`DZ`,ceid:`DZ:ar`,currencyCode:`DZD`,currencyName:`الدينار الجزائري`,currencySymbol:`د.ج`,cities:[{id:`algiers`,name:`الجزائر`,lat:36.7538,lon:3.0588,timeZone:`Africa/Algiers`},{id:`oran`,name:`وهران`,lat:35.6977,lon:-.6308,timeZone:`Africa/Algiers`},{id:`constantine`,name:`قسنطينة`,lat:36.365,lon:6.6147,timeZone:`Africa/Algiers`},{id:`annaba`,name:`عنابة`,lat:36.9,lon:7.7667,timeZone:`Africa/Algiers`}]},{code:`MA`,name:`المغرب`,timeZone:`Africa/Casablanca`,method:21,gl:`MA`,ceid:`MA:ar`,currencyCode:`MAD`,currencyName:`الدرهم المغربي`,currencySymbol:`د.م`,cities:[{id:`rabat`,name:`الرباط`,lat:34.0209,lon:-6.8416,timeZone:`Africa/Casablanca`},{id:`casablanca`,name:`الدار البيضاء`,lat:33.5731,lon:-7.5898,timeZone:`Africa/Casablanca`},{id:`marrakesh`,name:`مراكش`,lat:31.6295,lon:-7.9811,timeZone:`Africa/Casablanca`},{id:`fes`,name:`فاس`,lat:34.0181,lon:-5.0078,timeZone:`Africa/Casablanca`},{id:`tangier`,name:`طنجة`,lat:35.7595,lon:-5.834,timeZone:`Africa/Casablanca`},{id:`agadir`,name:`أكادير`,lat:30.4278,lon:-9.5981,timeZone:`Africa/Casablanca`}]},{code:`MR`,name:`موريتانيا`,timeZone:`Africa/Nouakchott`,method:3,gl:`MR`,ceid:`MR:ar`,currencyCode:`MRU`,currencyName:`الأوقية الموريتانية`,currencySymbol:`أ.م`,cities:[{id:`nouakchott`,name:`نواكشوط`,lat:18.0735,lon:-15.9582,timeZone:`Africa/Nouakchott`},{id:`nouadhibou`,name:`نواذيبو`,lat:20.942,lon:-17.0384,timeZone:`Africa/Nouakchott`}]},{code:`SO`,name:`الصومال`,timeZone:`Africa/Mogadishu`,method:3,gl:`SO`,ceid:`SO:ar`,currencyCode:`SOS`,currencyName:`الشلن الصومالي`,currencySymbol:`ش.ص`,cities:[{id:`mogadishu`,name:`مقديشو`,lat:2.0469,lon:45.3182,timeZone:`Africa/Mogadishu`},{id:`hargeisa`,name:`هرجيسا`,lat:9.5624,lon:44.077,timeZone:`Africa/Mogadishu`}]},{code:`DJ`,name:`جيبوتي`,timeZone:`Africa/Djibouti`,method:3,gl:`DJ`,ceid:`DJ:ar`,currencyCode:`DJF`,currencyName:`الفرنك الجيبوتي`,currencySymbol:`ف.ج`,cities:[{id:`djibouti`,name:`جيبوتي`,lat:11.5721,lon:43.1456,timeZone:`Africa/Djibouti`}]},{code:`KM`,name:`جزر القمر`,timeZone:`Indian/Comoro`,method:3,gl:`KM`,ceid:`KM:ar`,currencyCode:`KMF`,currencyName:`الفرنك القمري`,currencySymbol:`ف.ق`,cities:[{id:`moroni`,name:`موروني`,lat:-11.7172,lon:43.2473,timeZone:`Indian/Comoro`}]}],rt={PS:[{id:`ps-martyr`,name:`يوم الشهيد الفلسطيني`,gMonth:1,gDay:7},{id:`ps-land`,name:`يوم الأرض الخالد`,gMonth:3,gDay:30},{id:`ps-child`,name:`يوم الطفل الفلسطيني`,gMonth:4,gDay:5},{id:`ps-prisoner`,name:`يوم الأسير الفلسطيني`,gMonth:4,gDay:17},{id:`ps-nakba`,name:`ذكرى النكبة`,gMonth:5,gDay:15},{id:`ps-flag`,name:`يوم العلم الفلسطيني`,gMonth:9,gDay:30},{id:`ps-olive`,name:`موسم قطف الزيتون الوطني`,gMonth:10,gDay:15},{id:`ps-indep`,name:`ذكرى إعلان الاستقلال الفلسطيني`,gMonth:11,gDay:15},{id:`ps-keffiyeh`,name:`يوم الكوفية الفلسطينية`,gMonth:11,gDay:16}],JO:[{id:`jo-karameh`,name:`ذكرى معركة الكرامة`,gMonth:3,gDay:21},{id:`jo-indep`,name:`عيد الاستقلال الأردني`,gMonth:5,gDay:25},{id:`jo-army`,name:`يوم الجيش والثورة العربية الكبرى`,gMonth:6,gDay:10},{id:`jo-flag`,name:`يوم العلم الأردني`,gMonth:4,gDay:16}],SA:[{id:`sa-founding`,name:`يوم التأسيس السعودي`,gMonth:2,gDay:22},{id:`sa-flag`,name:`يوم العلم السعودي`,gMonth:3,gDay:11},{id:`sa-national`,name:`اليوم الوطني السعودي`,gMonth:9,gDay:23}],EG:[{id:`eg-police`,name:`عيد الشرطة وثورة يناير`,gMonth:1,gDay:25},{id:`eg-sinai`,name:`عيد تحرير سيناء`,gMonth:4,gDay:25},{id:`eg-july`,name:`ذكرى ثورة 23 يوليو`,gMonth:7,gDay:23},{id:`eg-oct`,name:`ذكرى انتصار السادس من أكتوبر`,gMonth:10,gDay:6}],AE:[{id:`ae-flag`,name:`يوم العلم الإماراتي`,gMonth:11,gDay:3},{id:`ae-martyr`,name:`يوم الشهيد الإماراتي`,gMonth:11,gDay:30},{id:`ae-union`,name:`عيد الاتحاد الوطني الإماراتي`,gMonth:12,gDay:2}],QA:[{id:`qa-sports`,name:`اليوم الرياضي لدولة قطر`,gMonth:2,gDay:11},{id:`qa-national`,name:`اليوم الوطني لدولة قطر`,gMonth:12,gDay:18}],KW:[{id:`kw-national`,name:`العيد الوطني لدولة الكويت`,gMonth:2,gDay:25},{id:`kw-lib`,name:`عيد التحرير الكويتي`,gMonth:2,gDay:26}],BH:[{id:`bh-national`,name:`العيد الوطني لمملكة البحرين`,gMonth:12,gDay:16},{id:`bh-martyr`,name:`يوم الشهيد البحريني`,gMonth:12,gDay:17}],OM:[{id:`om-national`,name:`العيد الوطني العُماني`,gMonth:11,gDay:18},{id:`om-renaissance`,name:`يوم النهضة العُمانية`,gMonth:7,gDay:23}],LB:[{id:`lb-indep`,name:`عيد الاستقلال اللبناني`,gMonth:11,gDay:22}],SY:[{id:`sy-evac`,name:`عيد الجلاء السوري`,gMonth:4,gDay:17},{id:`sy-lib`,name:`عيد التحرير والجمهورية`,gMonth:12,gDay:8}],IQ:[{id:`iq-army`,name:`يوم الجيش العراقي`,gMonth:1,gDay:6},{id:`iq-national`,name:`العيد الوطني العراقي`,gMonth:10,gDay:3},{id:`iq-victory`,name:`يوم النصر العراقي`,gMonth:12,gDay:10}],YE:[{id:`ye-unity`,name:`يوم الوحدة اليمنية`,gMonth:5,gDay:22},{id:`ye-sept`,name:`ذكرى ثورة 26 سبتمبر`,gMonth:9,gDay:26},{id:`ye-indep`,name:`عيد الاستقلال اليمني`,gMonth:11,gDay:30}],SD:[{id:`sd-indep`,name:`عيد الاستقلال السوداني`,gMonth:1,gDay:1}],LY:[{id:`ly-indep`,name:`عيد الاستقلال الليبي`,gMonth:12,gDay:24}],TN:[{id:`tn-indep`,name:`عيد الاستقلال التونسي`,gMonth:3,gDay:20},{id:`tn-rep`,name:`عيد الجمهورية التونسية`,gMonth:7,gDay:25}],DZ:[{id:`dz-indep`,name:`عيد الاستقلال الجزائري`,gMonth:7,gDay:5},{id:`dz-rev`,name:`ذكرى اندلاع الثورة الجزائرية`,gMonth:11,gDay:1}],MA:[{id:`ma-indep`,name:`عيد الاستقلال المغربي`,gMonth:11,gDay:18},{id:`ma-throne`,name:`عيد العرش المغربي`,gMonth:7,gDay:30},{id:`ma-green`,name:`ذكرى المسيرة الخضراء`,gMonth:11,gDay:6}],MR:[{id:`mr-indep`,name:`عيد الاستقلال الموريتاني`,gMonth:11,gDay:28}],SO:[{id:`so-indep`,name:`عيد الاستقلال الصومالي`,gMonth:7,gDay:1}],DJ:[{id:`dj-indep`,name:`عيد الاستقلال الجيبوتي`,gMonth:6,gDay:27}],KM:[{id:`km-indep`,name:`عيد استقلال جزر القمر`,gMonth:7,gDay:6}]};function D(e){let t=String(e||`PS`).toUpperCase();return E.find(e=>e.code===t)||E[0]}function it(e){for(let t of E){let n=t.cities.find(t=>t.id===e);if(n)return{country:t,city:n}}return{country:E[0],city:E[0].cities[0]}}var at=[`يناير`,`فبراير`,`مارس`,`أبريل`,`مايو`,`يونيو`,`يوليو`,`أغسطس`,`سبتمبر`,`أكتوبر`,`نوفمبر`,`ديسمبر`],ot=[`محرم`,`صفر`,`ربيع الأول`,`ربيع الآخر`,`جمادى الأولى`,`جمادى الآخرة`,`رجب`,`شعبان`,`رمضان`,`شوال`,`ذو القعدة`,`ذو الحجة`],st=null;function ct(e){let t=new Date;if(!e||e===`auto`)return new Date(t.getFullYear(),t.getMonth(),t.getDate());try{let n=new Intl.DateTimeFormat(`en-CA`,{timeZone:e,year:`numeric`,month:`2-digit`,day:`2-digit`}).formatToParts(t),r=Number(n.find(e=>e.type===`year`)?.value||t.getFullYear()),i=Number(n.find(e=>e.type===`month`)?.value||t.getMonth()+1),a=Number(n.find(e=>e.type===`day`)?.value||t.getDate());return new Date(r,i-1,a)}catch{return new Date(t.getFullYear(),t.getMonth(),t.getDate())}}function O(e){return e<=0?`اليوم`:e===1?`غداً`:e===2?`بعد يومين`:e<=10?`بعد ${e} أيام`:`بعد ${e} يوماً`}function lt(e){let t=ct(e),n=`${t.getFullYear()}-${t.getMonth()+1}-${t.getDate()}`;if(st&&st.dayKey===n)return st.lookup;let r=new Map;try{let e=new Intl.DateTimeFormat(`en-u-ca-islamic-umalqura`,{day:`numeric`,month:`numeric`,year:`numeric`});for(let n=0;n<=360;n++){let i=new Date(t.getTime()+n*864e5),a=e.formatToParts(i),o=Number(a.find(e=>e.type===`month`)?.value||0),s=Number(a.find(e=>e.type===`day`)?.value||0),c=Number(a.find(e=>e.type===`year`)?.value||0);if(o>0&&s>0){let e=`${o}-${s}`;r.has(e)||r.set(e,{year:c,gregDate:i,daysLeft:n})}}}catch{}return st={dayKey:n,lookup:r},r}function ut(e){let t=lt(e),n=_e.map((e,n)=>{let r=`${e.hMonth}-${e.hDay}`,i=t.get(r),a=i?i.daysLeft:30+n*28,o=i?.year||1448,s=i?`${i.gregDate.getDate()} ${at[i.gregDate.getMonth()]} ${i.gregDate.getFullYear()}`:`قريباً`;return{...e,hijriDateLabel:`${e.hDay} ${ot[e.hMonth-1]||``} ${o} هـ`,gregDateLabel:s,daysLeft:a,countdownLabel:O(a)}});return n.sort((e,t)=>e.daysLeft-t.daysLeft),n}function dt(e){let t=ct(e),n=et.map(e=>{let n=new Date(t.getFullYear(),e.gMonth-1,e.gDay);n.getTime()<t.getTime()&&(n=new Date(t.getFullYear()+1,e.gMonth-1,e.gDay));let r=Math.round((n.getTime()-t.getTime())/864e5);return{...e,gregDateLabel:`${e.gDay} ${at[e.gMonth-1]} ${n.getFullYear()}`,daysLeft:r,countdownLabel:O(r)}});return n.sort((e,t)=>e.daysLeft-t.daysLeft),n}function ft(e=`PS`,t,n){let r=String(e||`PS`).toUpperCase(),i=D(r),a=rt[r]||rt.PS,o=t||i?.name||`فلسطين`,s=ct(n),c=a.map(e=>{let t=new Date(s.getFullYear(),e.gMonth-1,e.gDay);t.getTime()<s.getTime()&&(t=new Date(s.getFullYear()+1,e.gMonth-1,e.gDay));let n=Math.round((t.getTime()-s.getTime())/864e5);return{...e,countryName:o,gregDateLabel:`${e.gDay} ${at[e.gMonth-1]} ${t.getFullYear()}`,daysLeft:n,countdownLabel:n===0?`اليوم 🎉`:O(n)}});return c.sort((e,t)=>e.daysLeft-t.daysLeft),c}function pt(e,t){let n=ct(t),r=(Array.isArray(e)?e:[]).map(e=>{let t=Math.min(31,Math.max(1,Number(e.day||1))),r=Math.min(12,Math.max(1,Number(e.month||1))),i=new Date(n.getFullYear(),r-1,t);i.getTime()<n.getTime()&&(i=new Date(n.getFullYear()+1,r-1,t));let a=Math.round((i.getTime()-n.getTime())/864e5);return{...e,day:t,month:r,dateLabel:`${t} ${at[r-1]}`,daysLeft:a,countdownLabel:a===0?`اليوم 🎉`:O(a)}});return r.sort((e,t)=>e.daysLeft-t.daysLeft),r}function mt(e,t=`row-icon`){let n=`${t} weather-icon-${e||`cloudy`}`;switch(e){case`sun`:return`<svg class="${n}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <g class="weather-sun-rays"><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"></path></g>
        <circle cx="12" cy="12" r="4" class="weather-sun-core"></circle>
      </svg>`;case`rain`:return`<svg class="${n}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242"></path>
        <g class="weather-rain-drops"><path d="M16 14v6M8 14v6M12 16v6"></path></g>
      </svg>`;case`partly`:return`<svg class="${n}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <g class="weather-sun-rays"><path d="M12 2v2M4.93 4.93l1.41 1.41M20 12h2M19.07 4.93l-1.41 1.41M15.947 12.65a4 4 0 0 0-5.925-4.128"></path></g>
        <path d="M13 22H7a5 5 0 1 1 4.9-6H13a3 3 0 0 1 0 6Z" class="weather-cloud"></path>
      </svg>`;case`night`:return`<svg class="${n}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z" class="weather-moon"></path>
      </svg>`;default:return`<svg class="${n}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z" class="weather-cloud"></path>
      </svg>`}}function ht(e){switch(e){case`youtube`:return`<svg class="app-card-icon" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
        <path d="M21.58 7.19a2.75 2.75 0 0 0-1.94-1.95C17.93 4.78 12 4.78 12 4.78s-5.93 0-7.64.46A2.75 2.75 0 0 0 2.42 7.2 28.8 28.8 0 0 0 1.96 12a28.8 28.8 0 0 0 .46 4.81 2.75 2.75 0 0 0 1.94 1.95c1.71.46 7.64.46 7.64.46s5.93 0 7.64-.46a2.75 2.75 0 0 0 1.94-1.95A28.8 28.8 0 0 0 22.04 12a28.8 28.8 0 0 0-.46-4.81ZM10 15.2V8.8l5.5 3.2-5.5 3.2Z"></path>
      </svg>`;case`trophy`:return`<svg class="app-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M6 9H4.5a2.5 2.5 0 0 1 0-5H6"></path>
        <path d="M18 9h1.5a2.5 2.5 0 0 0 0-5H18"></path>
        <path d="M4 22h16"></path>
        <path d="M10 14.66V17c0 .55-.47.98-.97 1.21C7.85 18.75 7 20.24 7 22"></path>
        <path d="M14 14.66V17c0 .55.47.98.97 1.21C16.15 18.75 17 20.24 17 22"></path>
        <path d="M18 2H6v7a6 6 0 0 0 12 0V2Z"></path>
      </svg>`;case`playCircle`:return`<svg class="app-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <circle cx="12" cy="12" r="10"></circle>
        <polygon points="10 8 16 12 10 16 10 8" fill="currentColor"></polygon>
      </svg>`;case`film`:return`<svg class="app-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <rect width="18" height="18" x="3" y="3" rx="2"></rect>
        <path d="M7 3v18M17 3v18M3 7.5h4M3 12h18M3 16.5h4M17 7.5h4M17 16.5h4"></path>
      </svg>`;case`clapper`:return`<svg class="app-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M20.2 6 3 11l-.9-2.4c-.3-1.1.3-2.2 1.3-2.5l13.5-4c1.1-.3 2.2.3 2.5 1.3Z"></path>
        <path d="m6.2 5.3 3.1 3.9M12.4 3.4l3.1 4M3 11h18v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z"></path>
      </svg>`;case`book`:return`<svg class="app-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"></path>
        <path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"></path>
      </svg>`;case`globe`:return`<svg class="app-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <circle cx="12" cy="12" r="10"></circle>
        <path d="M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20M2 12h20"></path>
      </svg>`;case`music`:return`<svg class="app-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M9 18V5l12-2v13"></path>
        <circle cx="6" cy="18" r="3"></circle>
        <circle cx="18" cy="16" r="3"></circle>
      </svg>`;case`tv`:return`<svg class="app-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <rect width="20" height="15" x="2" y="7" rx="2" ry="2"></rect>
        <polyline points="17 2 12 7 7 2"></polyline>
      </svg>`;default:return`<svg class="app-card-icon" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
        <polygon points="6 4 20 12 6 20 6 4"></polygon>
      </svg>`}}function gt(e){if(typeof e==`string`){let t=it(e);return{lat:t.city.lat,lon:t.city.lon,name:t.city.name,countryName:t.country.name,countryCode:t.country.code,timeZone:t.city.timeZone||t.country.timeZone||`auto`,method:t.country.method||4,gl:t.country.gl||`PS`,ceid:t.country.ceid||`PS:ar`}}let t=D(e?.countryCode||`PS`);return{lat:Number(e?.lat??31.8611),lon:Number(e?.lon??35.4618),name:e?.cityName||e?.name||`أريحا`,countryName:e?.countryName||t.name,countryCode:(e?.countryCode||t.code||`PS`).toUpperCase(),timeZone:e?.timeZone||t.timeZone||`auto`,method:Number(e?.method??t.method??4),gl:t.gl||`PS`,ceid:t.ceid||`PS:ar`}}var _t={"Real Madrid":`ريال مدريد`,Barcelona:`برشلونة`,"Atletico Madrid":`أتلتيكو مدريد`,"Atlético Madrid":`أتلتيكو مدريد`,"Athletic Club":`أتلتيك بلباو`,"Real Betis":`ريال بيتيس`,Sevilla:`إشبيلية`,Villarreal:`فياريال`,"Real Sociedad":`ريال سوسيداد`,Girona:`جيرونا`,Osasuna:`أوساسونا`,Mallorca:`مايوركا`,"Celta Vigo":`سيلتا فيغو`,Valencia:`فالنسيا`,Getafe:`خيتافي`,"Rayo Vallecano":`رايو فاييكانو`,Espanyol:`إسبانيول`,Alaves:`ألافيس`,Leganes:`ليغانيس`,"Las Palmas":`لاس بالماس`,Valladolid:`بلد الوليد`,Liverpool:`ليفربول`,Chelsea:`تشيلسي`,Arsenal:`أرسنال`,"Manchester City":`مانشستر سيتي`,"Manchester United":`مانشستر يونايتد`,Brighton:`برايتون`,"Brighton & Hove Albion":`برايتون`,"Nottingham Forest":`نوتينغهام فورست`,"Aston Villa":`أستون فيلا`,"Newcastle United":`نيوكاسل يونايتد`,"Tottenham Hotspur":`توتنهام`,Tottenham:`توتنهام`,Bournemouth:`بورنموث`,Fulham:`فولهام`,Brentford:`برينتفورد`,"West Ham United":`وست هام`,Everton:`إيفرتون`,"Crystal Palace":`كريستال بالاس`,Wolverhampton:`وولفرهامبتون`,Wolves:`وولفرهامبتون`,"Bayern Munich":`بايرن ميونخ`,"Paris Saint-Germain":`باريس سان جيرمان`,Inter:`إنتر ميلان`,Internazionale:`إنتر ميلان`,"AC Milan":`ميلان`,Juventus:`يوفنتوس`,"Bayer Leverkusen":`باير ليفركوزن`,"Borussia Dortmund":`بوروسيا دورتموند`};function en(e){return _t[e]||e}async function k(e,t=8e3){let n=new AbortController,r=globalThis.setTimeout(()=>n.abort(),t);try{let t=await fetch(e,{signal:n.signal});if(!t.ok)throw Error(`HTTP ${t.status}`);return await t.json()}finally{globalThis.clearTimeout(r)}}function tn(e,t){let n=e>=12?`م`:`ص`;return`${e%12||12}:${String(t).padStart(2,`0`)} ${n}`}function nn(e){let t=e>=12?`م`:`ص`;return`${e%12||12} ${t}`}function rn(e,t=1){return e===0?{condition:t?`صافٍ ومشمس`:`صافٍ`,icon:t?`sun`:`night`}:e===1||e===2?{condition:`غائم جزئياً`,icon:t?`partly`:`night`}:e===3?{condition:`غائم`,icon:`cloudy`}:e===45||e===48?{condition:`ضباب خفيف`,icon:`cloudy`}:e>=51&&e<=57?{condition:`رذاذ خفيف`,icon:`rain`}:e>=61&&e<=67||e>=80&&e<=82?{condition:e===61||e===80?`مطر خفيف`:`أمطار متفرقة`,icon:`rain`}:e>=95?{condition:`عاصفة رعدية`,icon:`rain`}:{condition:`غائم`,icon:`cloudy`}}async function an(e){let t=gt(e),n=t.timeZone&&t.timeZone!==`auto`?encodeURIComponent(t.timeZone):`auto`,r=await k(`https://api.open-meteo.com/v1/forecast?latitude=${t.lat}&longitude=${t.lon}&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day&hourly=temperature_2m,precipitation_probability,weather_code,is_day&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset&timezone=${n}&forecast_days=5`);if(!r?.current||!r?.hourly||!r?.daily)throw Error(`Invalid weather data`);let i=String(r.timezone||t.timeZone||`Asia/Hebron`),a=rn(Number(r.current.weather_code),Number(r.current.is_day??1)),o=``;try{let e=new Intl.DateTimeFormat(`en-CA`,{timeZone:i,year:`numeric`,month:`2-digit`,day:`2-digit`,hour:`2-digit`,hour12:!1}).formatToParts(new Date),t=e.find(e=>e.type===`year`)?.value,n=e.find(e=>e.type===`month`)?.value,r=e.find(e=>e.type===`day`)?.value,a=e.find(e=>e.type===`hour`)?.value;o=`${t}-${n}-${r}T${a===`24`?`00`:a}`}catch{o=String(r.current.time||``).slice(0,13)}let s=r.hourly.time.findIndex(e=>e.slice(0,13)>=o);s<0&&(s=0);let c=[];for(let e=s;e<Math.min(r.hourly.time.length,s+12);e++){let t=String(r.hourly.time[e]||``),n=Number(t.slice(11,13)||0),i=rn(Number(r.hourly.weather_code[e]),Number(r.hourly.is_day?.[e]??1));c.push({time:nn(n),temp:Math.round(Number(r.hourly.temperature_2m[e])),rain:Math.round(Number(r.hourly.precipitation_probability?.[e]??0)),icon:i.icon})}let l=r.daily.time.slice(0,5).map((e,t)=>{let n=new Date(`${e}T12:00:00Z`),i=`اليوم`;if(t===1)i=`غداً`;else if(t>1)try{i=new Intl.DateTimeFormat(`ar-EG`,{weekday:`long`,timeZone:`UTC`}).format(n)}catch{i=e}let a=rn(Number(r.daily.weather_code[t]),1),o=String(r.daily.sunrise[t]||``),s=String(r.daily.sunset[t]||``),c=Number(o.slice(11,13)||6),l=Number(o.slice(14,16)||0),u=Number(s.slice(11,13)||17),d=Number(s.slice(14,16)||0),f=`${tn(c,l)} / ${tn(u,d)}`;return{day:i,condition:a.condition,icon:a.icon,high:Math.round(Number(r.daily.temperature_2m_max[t])),low:Math.round(Number(r.daily.temperature_2m_min[t])),rain:`${Math.round(Number(r.daily.precipitation_probability_max?.[t]??0))}%`,sun:f}});return{resolvedTimeZone:i,currentTemp:Math.round(Number(r.current.temperature_2m)),feelsLike:Math.round(Number(r.current.apparent_temperature)),condition:a.condition,icon:a.icon,high:l[0]?.high??Math.round(Number(r.current.temperature_2m)),low:l[0]?.low??Math.round(Number(r.current.temperature_2m))-5,humidity:Math.round(Number(r.current.relative_humidity_2m)),windSpeed:Math.round(Number(r.current.wind_speed_10m)),hourly:c,fiveDay:l}}async function on(e,t=`auto`,n=0){let r=gt(e),i=r.timeZone&&r.timeZone!==`auto`?r.timeZone:(()=>{try{return Intl.DateTimeFormat().resolvedOptions().timeZone||``}catch{return``}})(),a=i?`&timezonestring=${encodeURIComponent(i)}`:``,o=``;try{let e=new Date;e.setDate(e.getDate()+(Number(n)||0));let t=new Intl.DateTimeFormat(`en-GB`,{timeZone:r.timeZone&&r.timeZone!==`auto`?r.timeZone:void 0,day:`2-digit`,month:`2-digit`,year:`numeric`}).formatToParts(e),i=t.find(e=>e.type===`day`)?.value,a=t.find(e=>e.type===`month`)?.value,s=t.find(e=>e.type===`year`)?.value;i&&a&&s&&(o=`/${i}-${a}-${s}`)}catch{o=``}let s=t&&String(t)!==`auto`?Number(t)||r.method||4:r.method||4,c=new Date;c.setDate(c.getDate()+(Number(n)||0));let l=r.tune?`&tune=${encodeURIComponent(r.tune)}`:``,u=`https://api.aladhan.com/v1/timings${o}?latitude=${r.lat}&longitude=${r.lon}&method=${s}${a}${l}`,d=null;try{d=await k(u)}catch{let e=_r(r,s,c);return e.dateOffset=Number(n)||0,e}let f=d?.data?.timings;if(!f)return _r(r,s,c);let p=[{id:`fajr`,key:`Fajr`,name:`الفجر`,iqamaDelay:20},{id:`sunrise`,key:`Sunrise`,name:`الشروق`,iqamaDelay:0},{id:`dhuhr`,key:`Dhuhr`,name:`الظهر`,iqamaDelay:15},{id:`asr`,key:`Asr`,name:`العصر`,iqamaDelay:20},{id:`maghrib`,key:`Maghrib`,name:`المغرب`,iqamaDelay:10},{id:`isha`,key:`Isha`,name:`العشاء`,iqamaDelay:15}].map(e=>{let[t,n]=String(f[e.key]||`00:00`).split(` `)[0].split(`:`).map(e=>parseInt(e,10)||0),r=t*60+n,i=tn(t,n),a=`—`;if(e.iqamaDelay>0){let t=(r+e.iqamaDelay)%1440;a=tn(Math.floor(t/60),t%60)}return{id:e.id,name:e.name,adhan:i,iqama:a,baseMinutes:r,minutes:r,iqamaDelay:e.iqamaDelay}}),m=``,h=d?.data?.date?.hijri;return h?.day&&h?.month?.ar&&h?.year&&(m=`${h.weekday?.ar?`${h.weekday.ar} · `:``}${Number(h.day)} ${h.month.ar} ${h.year} هـ`),{prayers:p,hijriFormatted:m,metaTimezone:String(d?.data?.meta?.timezone||``),effectiveMethod:s,dateOffset:Number(n)||0}}function sn(e){return Number.isFinite(e)?e>=1e3?Math.round(e).toLocaleString(`en-US`):e>=100?e.toFixed(1):e.toFixed(2):`—`}async function cn(e){let t=Array.isArray(e)&&e.length>0?e:S,[n,r]=await Promise.allSettled([k(`https://open.er-api.com/v6/latest/USD`),k(`https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,tether-gold,pax-gold,kinesis-silver&vs_currencies=usd&include_24hr_change=true`)]),i=n.status===`fulfilled`&&n.value?.rates?n.value.rates:null,a=r.status===`fulfilled`&&r.value?r.value:null,o=[];for(let e of t){if(e.kind===`forex`&&e.base&&e.quote){let t=x.find(t=>t.code===e.base),n=x.find(t=>t.code===e.quote),r=e.symbol||n?.symbol||e.quote,a=e.label||`${t?.shortName||e.base} / ${n?.shortName||e.quote}`;if(i&&typeof i[e.base]==`number`&&typeof i[e.quote]==`number`){let t=Number(i[e.quote])/Number(i[e.base]);o.push({...e,label:a,value:`${sn(t)} ${r}`,delta:`مباشر`,trend:t>=1?`up`:`down`})}else e.value&&o.push({...e,label:a});continue}let t=ee.find(t=>t.id===e.id||t.symbolKey===e.symbolKey),n=e.label||t?.label||``;if(e.symbolKey===`silver`&&a?.[`kinesis-silver`]?.usd){let t=a[`kinesis-silver`],r=Number(t.usd_24h_change??0);o.push({...e,label:n,value:`$${Number(t.usd).toFixed(2)}`,delta:`${r>=0?`+`:``}${r.toFixed(2)}%`,trend:r>=0?`up`:`down`})}else{if(e.symbolKey===`gold`&&a){let t=a[`tether-gold`]||a[`pax-gold`];if(t?.usd){let r=Number(t.usd_24h_change??0);o.push({...e,label:n,value:`$${Math.round(Number(t.usd)).toLocaleString(`en-US`)}`,delta:`${r>=0?`+`:``}${r.toFixed(2)}%`,trend:r>=0?`up`:`down`});continue}}if(e.symbolKey===`bitcoin`&&a?.bitcoin?.usd){let t=Number(a.bitcoin.usd_24h_change??0);o.push({...e,label:n,value:`$${Math.round(Number(a.bitcoin.usd)).toLocaleString(`en-US`)}`,delta:`${t>=0?`+`:``}${t.toFixed(2)}%`,trend:t>=0?`up`:`down`})}else if(e.symbolKey===`ethereum`&&a?.ethereum?.usd){let t=Number(a.ethereum.usd_24h_change??0);o.push({...e,label:n,value:`$${Math.round(Number(a.ethereum.usd)).toLocaleString(`en-US`)}`,delta:`${t>=0?`+`:``}${t.toFixed(2)}%`,trend:t>=0?`up`:`down`})}else t&&o.push({...t,...e,label:n,value:e.value||t.value,delta:e.delta||t.delta,trend:e.trend||t.trend})}}return o}async function ln(){let[e,t,n,r,i]=await Promise.allSettled([k(`https://site.api.espn.com/apis/v2/sports/soccer/esp.1/standings`),k(`https://site.api.espn.com/apis/v2/sports/soccer/eng.1/standings`),k(`https://site.api.espn.com/apis/v2/sports/soccer/esp.1/scoreboard`),k(`https://site.api.espn.com/apis/v2/sports/soccer/eng.1/scoreboard`),k(`https://site.api.espn.com/apis/v2/sports/soccer/uefa.champions/scoreboard`)]),a=e=>{let t=e?.children?.[0]?.standings?.entries;if(!Array.isArray(t)||t.length===0)return null;let n=(e,t)=>{let n=e.find(e=>e.name===t);return n?Number(n.value??0):0};return t.slice(0,10).map((e,t)=>{let r=e.stats||[],i=n(r,`pointDifferential`);return{rank:n(r,`rank`)||t+1,team:en(e.team?.displayName||e.team?.shortDisplayName||``),played:n(r,`gamesPlayed`),won:n(r,`wins`),draw:n(r,`ties`),lost:n(r,`losses`),gd:`${i>0?`+`:``}${i}`,points:n(r,`points`)}})},o={};if(e.status===`fulfilled`){let t=a(e.value);t&&(o.laliga=t)}if(t.status===`fulfilled`){let e=a(t.value);e&&(o.epl=e)}let s=[],c=[{res:n,league:`الدوري الإسباني`,channel:`beIN Sports 1`,comm:`حفيظ دراجي`},{res:r,league:`الدوري الإنجليزي`,channel:`beIN Sports 2`,comm:`عصام الشوالي`},{res:i,league:`دوري أبطال أوروبا`,channel:`beIN Sports 3`,comm:`خليل البلوشي`}];for(let e of c)if(e.res.status===`fulfilled`&&Array.isArray(e.res.value?.events))for(let t of e.res.value.events){let n=t.competitions?.[0],r=n?.competitors||[],i=r.find(e=>e.homeAway===`home`)||r[0],a=r.find(e=>e.homeAway===`away`)||r[1];if(!i||!a)continue;let o=t.status?.type?.state||`pre`,c=new Date(t.date),l=new Intl.DateTimeFormat(`ar-EG`,{weekday:`long`}).format(c),u=tn(c.getHours(),c.getMinutes()),d=`قادمة`,f=`${l} ${u}`,p=`${l} · ${u}`;o===`in`?(d=`مباشر`,f=`${i.score??0} - ${a.score??0}`,p=`مباشر · ${t.status?.type?.shortDetail||``}`):o===`post`&&(d=`انتهت`,f=`${i.score??0} - ${a.score??0}`,p=`انتهت · ${l}`),s.push({id:t.id,home:en(i.team?.displayName||``),away:en(a.team?.displayName||``),league:e.league,status:d,priority:o===`in`?0:o===`pre`?1:2,timestamp:c.getTime(),displayTime:p,scoreOrTime:f,channel:e.channel,commentator:e.comm,stadium:n?.venue?.fullName||e.league})}return s.sort((e,t)=>e.priority-t.priority||e.timestamp-t.timestamp),{standings:o,matches:s.slice(0,8)}}async function un(){let e={},[t,n]=await Promise.allSettled([(async()=>{let e=(await k(`https://api.alquran.cloud/v1/ayah/random/ar.asad`))?.data?.number;if(!e)throw Error(`Missing ayah number`);let t=(await k(`https://api.alquran.cloud/v1/ayah/${e}/editions/quran-uthmani,ar.muyassar`))?.data;if(!Array.isArray(t)||t.length<2)throw Error(`Missing editions`);let n=t[0],r=t[1];return{verse:`﴿${n.text}﴾`,surah:`${n.surah?.name||``} · الآية ${n.numberInSurah||``}`,tafsir:r.text||``}})(),(async()=>{let e=(await k(`https://hadeethenc.com/api/v1/hadeeths/list/?language=ar&category_id=1&page=1&per_page=20`))?.data;if(!Array.isArray(e)||e.length===0)throw Error(`Empty HadeethEnc list`);let t=await k(`https://hadeethenc.com/api/v1/hadeeths/one/?language=ar&id=${e[Math.floor(Math.random()*e.length)].id}`);if(!t?.hadeeth)throw Error(`Invalid Hadeeth detail`);let n=Array.isArray(t.hints)&&t.hints.length>0?` — فوائد الحديث: ${t.hints.slice(0,2).join(` · `)}`:``;return{hadith:`«${t.hadeeth}»`,hadithSource:t.attribution||`الموسوعة الحديثية`,hadithSharh:`${t.explanation||``}${n}`}})()]);return t.status===`fulfilled`&&Object.assign(e,t.value),n.status===`fulfilled`&&Object.assign(e,n.value),e}async function dn(e){let t=[`../data/${e}`,`/assets/data/${e}`,`./data/${e}`];for(let e of t)try{let t=await fetch(e);if(t.ok)return await t.json()}catch{}throw Error(`local asset unavailable: ${e}`)}async function fn(e){let t=Math.max(1,Math.min(114,Number(e)||1)),[n,r,i]=await Promise.all([dn(`quran/quran_surahs.json`),dn(`quran/quran_uthmani.json`),dn(`quran/tafsir_muyassar.json`)]),a=(n.surahs||[]).find(e=>e.number===t),o=(r.surahs||[]).find(e=>e.number===t),s=(i.surahs||[]).find(e=>e.number===t);if(!a||!o||!Array.isArray(o.ayahs))throw Error(`surah not found`);let c=o.ayahs.map((e,n)=>{let r=String(e||``).trim();t!==1&&n===0&&(r=r.replace(/^بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ\s*/,``).trim());let i=Array.isArray(s?.entries)?s.entries.find(e=>Number(e.ayah)===n+1):null;return{n:n+1,juz:Number(a.juz||1),text:r,tafsir:String(i?.text||``).trim()}});return{number:a.number,name:a.name,revelation:a.revelation===`مكية`?`مكية`:`مدنية`,ayahCount:Number(a.ayahCount||c.length),juz:Number(a.juz||1),type:`${a.revelation} · ${a.ayahCount} آية`,bismillah:t!==1&&t!==9,ayahs:c}}async function pn(e){let t=await k(`https://api.alquran.cloud/v1/surah/${e}/editions/quran-uthmani,ar.muyassar`,10500),n=Array.isArray(t?.data)?t.data:[],r=n[0],i=n[1];if(!r||!Array.isArray(r.ayahs)||r.ayahs.length===0)throw Error(`Invalid surah response`);let a=Number(r.number),o=r.revelationType===`Meccan`?`مكية`:`مدنية`,s=Number(r.ayahs[0]?.juz||1);return{number:a,name:r.name,revelation:o,ayahCount:Number(r.numberOfAyahs||r.ayahs.length),juz:s,type:`${o} · ${r.numberOfAyahs} آية`,bismillah:a!==1&&a!==9,ayahs:r.ayahs.map((e,t)=>{let n=String(e.text||``).trim();return a!==1&&Number(e.numberInSurah)===1&&(n=n.replace(/^بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ\s*/,``).trim()),{n:Number(e.numberInSurah),juz:Number(e.juz||s),text:n,tafsir:String(i?.ayahs?.[t]?.text||``).trim()}})}}function mn(e){return e?(new DOMParser().parseFromString(e,`text/html`).body.textContent||``).replace(/\s+/g,` `).trim():``}function hn(e){let t=String(e||``).trim();if(!t)return 0;let n=t.match(/^(\d{2})\/(\d{2})\/(\d{4})(?:\s*[-–]\s*(\d{2}):(\d{2}))?/);if(n){let[,e,t,r,i=`00`,a=`00`]=n,o=Date.parse(`${r}-${t}-${e}T${i}:${a}:00+02:00`);if(!Number.isNaN(o))return o}if(/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/.test(t)){let e=Date.parse(`${t.replace(` `,`T`)}Z`);if(!Number.isNaN(e))return e}let r=Date.parse(t);return Number.isNaN(r)?0:r}function gn(e){let t=typeof e==`number`?e:hn(e);if(!t)return`اليوم`;let n=Math.max(0,Math.floor((Date.now()-t)/1e3));if(n<60)return`الآن`;let r=Math.floor(n/60);if(r===1)return`منذ دقيقة`;if(r===2)return`منذ دقيقتين`;if(r<=10)return`منذ ${r} دقائق`;if(r<60)return`منذ ${r} دقيقة`;let i=Math.floor(r/60);if(i===1)return`منذ ساعة`;if(i===2)return`منذ ساعتين`;if(i<=10)return`منذ ${i} ساعات`;if(i<24)return`منذ ${i} ساعة`;let a=Math.floor(i/24);return a===1?`أمس`:a===2?`منذ يومين`:`منذ ${a} أيام`}var A=new Map,_n=new Map,er=9e4;async function j(e,t=8500){let n=new AbortController,r=globalThis.setTimeout(()=>n.abort(),t);try{let t=await fetch(e,{signal:n.signal});if(!t.ok)throw Error(`HTTP ${t.status}`);return await t.text()}finally{globalThis.clearTimeout(r)}}function tr(e,t){let n=Date.now(),r=e.map(e=>{let n=mn(e.rawTitle||``);if(!n)return null;let r=n.split(` - `),i=mn(e.rawSource||``)||(r.length>1?r.pop():t)||t,a=(r.length>0?r.join(` - `):n)||n,o=hn(e.rawDate),s=gn(o),c=mn(e.rawSummary||``)||a;return{headline:a,source:i,time:s,pubTs:o,readTime:`دقيقتان`,summary:c,bullets:[`المصدر: ${i} · نُشر ${s}`,c.slice(0,140)+(c.length>140?`...`:``)]}}).filter(Boolean);r.sort((e,t)=>(t?.pubTs||0)-(e?.pubTs||0));let i=r.filter(e=>e&&e.pubTs>0&&n-e.pubTs<=12096e5);return(i.length>=2?i:r).slice(0,10)}function nr(e,t){let n=new DOMParser().parseFromString(e,`text/xml`),r=Array.from(n.querySelectorAll(`item, entry`));if(r.length===0)throw Error(`No RSS items parsed`);return tr(r.map(e=>({rawTitle:e.querySelector(`title`)?.textContent||``,rawSource:e.querySelector(`source`)?.textContent||``,rawDate:e.querySelector(`pubDate`)?.textContent||e.querySelector(`updated`)?.textContent||e.querySelector(`published`)?.textContent||e.getElementsByTagName(`dc:date`)[0]?.textContent||``,rawSummary:e.querySelector(`description`)?.textContent||e.querySelector(`summary`)?.textContent||e.querySelector(`content`)?.textContent||``})),t)}async function rr(e,t,n=!1){let r=`${e}::${t}`;if(!n){let e=A.get(r);if(e&&Date.now()-e.ts<er)return e.items;let t=_n.get(r);if(t)return t}let i=(async()=>{try{let i=nr(await j(`/api/rss?url=${encodeURIComponent(e)}${n?`&refresh=1`:``}`,8500),t);if(i.length>0)return A.set(r,{items:i,ts:Date.now()}),i}catch{}let i=await k(`https://api.rss2json.com/v1/api.json?rss_url=${encodeURIComponent(e)}`,8500);if(i?.status===`ok`&&Array.isArray(i.items)&&i.items.length>0){let e=tr(i.items.map(e=>({rawTitle:e.title||``,rawSource:e.author||``,rawDate:e.pubDate||``,rawSummary:e.description||e.content||``})),t);if(e.length>0)return A.set(r,{items:e,ts:Date.now()}),e}throw Error(`Empty RSS response`)})();_n.set(r,i);try{return await i}finally{_n.delete(r)}}async function ir(e=!1){let t=[{id:`sports`,label:`أخبار الرياضة`,rss:`https://news.google.com/rss/headlines/section/topic/SPORTS?hl=ar&gl=SA&ceid=SA:ar`,defaultSource:`أخبار الرياضة`},{id:`palestine`,label:`أخبار فلسطين`,rss:`https://news.google.com/rss/search?q=%D9%81%D9%84%D8%B3%D8%B7%D9%8A%D9%86+when:2d&hl=ar&gl=PS&ceid=PS:ar`,defaultSource:`أخبار فلسطين`},{id:`tech`,label:`أخبار التقنية`,rss:`https://aitnews.com/feed/`,defaultSource:`البوابة العربية للتقنية`},{id:`world`,label:`أخبار العالم`,rss:`https://www.aljazeera.net/aljazeerarss/a7c186be-1baa-4bd4-9d80-a84db769f779/73d0e1b4-532f-45ef-b135-bfdff8b8cab9`,defaultSource:`الجزيرة نت`}],n=await Promise.allSettled(t.map(t=>rr(t.rss,t.defaultSource,e))),r={};return t.forEach((e,t)=>{let i=n[t];i.status===`fulfilled`&&i.value.length>0&&(r[e.id]=i.value.slice(0,6))}),r}async function ar(e,t,n,r=!1){let i=typeof n==`string`?n:n?.cityName||`أريحا`,a=typeof n==`string`?`PS`:String(n?.countryCode||`PS`).toUpperCase(),o=D(a),s=typeof n==`string`?o.name:n?.countryName||o.name,c=typeof n==`string`?`PS`:n?.gl||o.gl||`PS`,l=typeof n==`string`?`PS:ar`:n?.ceid||o.ceid||`PS:ar`,u=encodeURIComponent(i),d=encodeURIComponent(s),f=a===`PS`,p={aljazeera:{name:`الجزيرة نت`,rss:`https://www.aljazeera.net/aljazeerarss/a7c186be-1baa-4bd4-9d80-a84db769f779/73d0e1b4-532f-45ef-b135-bfdff8b8cab9`},bbc:{name:`بي بي سي عربي`,rss:`https://feeds.bbci.co.uk/arabic/rss.xml`},alarabiya:{name:`العربية نت`,rss:`https://news.google.com/rss/search?q=site:alarabiya.net+when:2d&hl=ar&gl=SA&ceid=SA:ar`},skynews:{name:`سكاي نيوز عربية`,rss:`https://www.skynewsarabia.com/rss.xml`},alsharq:{name:`الشرق`,rss:`https://al-sharq.com/rss/latestNews`},almarsad:{name:`المرصد`,rss:`https://almarsad.co/feed/`},alroya:{name:`الروية`,rss:`https://alroya.om/rss`},alwatansy:{name:`الوطن (سوريا)`,rss:`https://alwatan.sy/feed`},alyaoum24:{name:`اليوم 24`,rss:`https://alyaoum24.com/feed`},baghdadtoday:{name:`بغداد اليوم`,rss:`https://baghdadtoday.news/rss`},eanlibya:{name:`عن Libya`,rss:`https://www.eanlibya.com/feed/`},echorouk:{name:`الشروق (الجزائر)`,rss:`https://www.echoroukonline.com/feed`},ennahar:{name:`النهار`,rss:`https://www.ennaharonline.com/feed/`},lbcgroup:{name:`LBC`,rss:`https://www.lbcgroup.tv/Rss/News/ar`},mosaiquefm:{name:`موزاييك`,rss:`https://www.mosaiquefm.net/ar/rss`},palinfo:{name:`فلسطين أونلاين`,rss:`https://palinfo.com/feed/`},raya:{name:`الراية`,rss:`https://www.raya.com/rssFeed/0`},sanasy:{name:`سانا`,rss:`https://sana.sy/feed/`},shafaq:{name:`شفق`,rss:`https://shafaq.com/ar?rss=1`},almasryalyoum:{name:`المصري اليوم`,rss:`https://www.almasryalyoum.com/rss/rssfeed`},almodon:{name:`المدن`,rss:`https://www.almodon.com/rss`},alquds:{name:`القدس`,rss:`https://www.alquds.com/feed`},altaghyeer:{name:`التغيير`,rss:`https://www.altaghyeer.info/ar/feed/`},alwatansa:{name:`الوطن (السعودية)`,rss:`https://www.alwatan.com.sa/rssFeed/1`},alwatan_kw:{name:`الوطن (الكويت)`,rss:`https://www.al-watan.com/rssFeed/0`},aljarida:{name:`الجريدة`,rss:`https://www.aljarida.com/rssFeed/1`},alraimedia:{name:`الراي`,rss:`https://www.alraimedia.com/rssFeed/0`},omandaily:{name:`عمان`,rss:`https://www.omandaily.om/rssFeed/0`},okaz:{name:`عكاظ`,rss:`https://www.okaz.com.sa/rssFeed/1`},yemenmonitor:{name:`يمن مونيتور`,rss:`https://www.yemenmonitor.com/feed`},alchourouk:{name:`الشروق (تونس)`,rss:`https://www.alchourouk.com/rss`},hespress:{name:`هسبريس`,rss:`https://www.hespress.com/feed`},aawsat:{name:`الشرق الأوسط`,rss:`https://news.google.com/rss/search?q=site:aawsat.com+when:2d&hl=ar&gl=SA&ceid=SA:ar`},world_google:{name:`العالم (Google)`,rss:`https://news.google.com/rss/headlines/section/topic/WORLD?hl=ar&gl=SA&ceid=SA:ar`},city_local:{name:`أخبار ${i}`,rss:`https://news.google.com/rss/search?q=${u}+when:5d&hl=ar&gl=${c}&ceid=${l}`,fallbackRss:`https://news.google.com/rss/search?q=${d}+when:2d&hl=ar&gl=${c}&ceid=${l}`},wafa:f?{name:`وكالة وفا`,rss:`https://news.google.com/rss/search?q=(%D9%88%D9%83%D8%A7%D9%84%D8%A9+%D9%88%D9%81%D8%A7+OR+site:wafa.ps)+when:3d&hl=ar&gl=PS&ceid=PS:ar`}:{name:`أخبار ${s}`,rss:`https://news.google.com/rss/search?q=${d}+when:2d&hl=ar&gl=${c}&ceid=${l}`},maan:f?{name:`وكالة معاً`,rss:`https://news.google.com/rss/search?q=(%D9%88%D9%83%D8%A7%D9%84%D8%A9+%D9%85%D8%B9%D8%A7+OR+site:maannews.net)+when:3d&hl=ar&gl=PS&ceid=PS:ar`}:{name:`صحافة ${s}`,rss:`https://news.google.com/rss/search?q=${d}+%D8%A3%D8%AE%D8%A8%D8%A7%D8%B1+when:2d&hl=ar&gl=${c}&ceid=${l}`},arab48:f?{name:`عرب 48 · المحليات`,rss:`https://www.arab48.com/rss`}:{name:`محليات ${i}`,rss:`https://news.google.com/rss/search?q=${u}+${d}+when:4d&hl=ar&gl=${c}&ceid=${l}`},aitnews:{name:`البوابة العربية للتقنية`,rss:`https://aitnews.com/feed/`},techworld:{name:`عالم التقنية`,rss:`https://www.tech-wd.com/wd/feed/`},unlimit:{name:`التقنية بلا حدود`,rss:`https://www.unlimit-tech.com/feed/`,fallbackRss:`https://news.google.com/rss/search?q=site:unlimit-tech.com+when:7d&hl=ar&gl=SA&ceid=SA:ar`},arageek:{name:`أراجيك تك`,rss:`https://news.google.com/rss/headlines/section/topic/TECHNOLOGY?hl=ar&gl=SA&ceid=SA:ar`}},m=(Array.isArray(t)?t:[]).filter(e=>p[e]);if(m.length===0)return[];let h=await Promise.allSettled(m.map(async e=>{let t=p[e];try{let e=await rr(t.rss,t.name,r);if(e.length>0)return e}catch{}return t.fallbackRss?rr(t.fallbackRss,t.name,r):[]})),g=[],_=new Set;return m.forEach((t,n)=>{let r=h[n];if(r.status===`fulfilled`&&Array.isArray(r.value))for(let n of r.value.slice(0,5)){let r=String(n.headline||``).slice(0,48);_.has(r)||(_.add(r),g.push({...n,sourceId:t,group:e}))}}),g.sort((e,t)=>(t.pubTs||0)-(e.pubTs||0)),g}function or(e){let t=[...e];for(let e=t.length-1;e>0;e--){let n=Math.floor(Math.random()*(e+1));[t[e],t[n]]=[t[n],t[e]]}return t}async function sr(){let e=await Promise.allSettled([`EarthPorn`,`SkyPorn`,`wallpaper`,`CityPorn`].map(e=>k(`https://arctic-shift.photon-reddit.com/api/posts/search?subreddit=${e}&limit=35`,9e3))),t=[],n=new Set;for(let r of e){if(r.status!==`fulfilled`)continue;let e=Array.isArray(r.value?.data)?r.value.data:[];for(let r of e){if(!r||r.over_18||r.is_video||r.removed_by_category)continue;let e=r.preview?.images?.[0]?.source,i=Number(e?.width||0),a=Number(e?.height||0);if(!i||!a||i<1280||a<720||i<=a*1.15)continue;let o=String(r.url_overridden_by_dest||r.url||``).replace(/&amp;/g,`&`).replace(/^http:\/\//i,`https://`);if(!/^https:\/\/.*\.(jpg|jpeg|png)(\?.*)?$/i.test(o)||/reddit\.com\/gallery|imgur\.com\/removed/i.test(o)||n.has(o))continue;n.add(o);let s=String(r.title||`منظر طبيعي عالي الدقة`).replace(/\[.*?\]/g,``).trim();if(t.push({id:`reddit-${r.id}`,name:s.length>34?`${s.slice(0,34)}...`:s||`خلفية عالية الدقة`,location:`Reddit · r/${r.subreddit||`HD`}`,url:o,source:`Reddit`,fallbackAccent:[76,166,224]}),t.length>=22)return or(t)}}return or(t)}async function cr(){let e=[`en-US`,`en-GB`,`de-DE`,`fr-FR`,`ja-JP`],t=[];for(let n of e)for(let e=0;e<8;e++)t.push({mkt:n,idx:e});let n=await Promise.allSettled(t.map(({mkt:e,idx:t})=>k(`https://bing.biturl.top/?resolution=UHD&format=json&index=${t}&mkt=${e}`,7500))),r=[],i=new Set;for(let e of n){if(e.status!==`fulfilled`)continue;let t=e.value,n=String(t?.url||``).trim();if(!n||i.has(n))continue;i.add(n);let a=String(t.copyright||`خلفية Bing فائقة الدقة`).split(`(`)[0].trim();if(r.push({id:`bing-${t.start_date||`hd`}-${r.length}`,name:a.length>34?`${a.slice(0,34)}...`:a||`مختارات Bing UHD`,location:`Bing · 4K UHD`,url:n,source:`Bing`,fallbackAccent:[92,168,214]}),r.length>=22)break}return r}async function lr(){let e=or([`Category:Featured_pictures_of_landscapes`,`Category:Featured_pictures_of_mountains`,`Category:Featured_pictures_of_sunsets`,`Category:Featured_pictures_of_waterfalls`,`Category:Featured_pictures_of_nature`,`Category:Featured_pictures_of_architecture`,`Category:Featured_pictures_of_astronomy`]).slice(0,4),t=new Date,n=new Date(Date.now()-864e5),r=e=>`https://en.wikipedia.org/api/rest_v1/feed/featured/${e.getUTCFullYear()}/${String(e.getUTCMonth()+1).padStart(2,`0`)}/${String(e.getUTCDate()).padStart(2,`0`)}`,[i,a]=await Promise.all([Promise.allSettled(e.map(e=>k(`https://commons.wikimedia.org/w/api.php?action=query&generator=categorymembers&gcmtitle=${encodeURIComponent(e)}&gcmtype=file&gcmlimit=30&prop=imageinfo&iiprop=url|mime|size&iiurlwidth=1920&format=json&origin=*`,8500))),Promise.allSettled([k(r(t),7e3),k(r(n),7e3)])]),o=[],s=new Set;for(let e of a){if(e.status!==`fulfilled`)continue;let t=e.value?.image,n=t?.image,r=Number(n?.width||0),i=Number(n?.height||0),a=String(n?.source||t?.thumbnail?.source||``);if(a&&r>=1400&&i>=780&&r>i*1.2&&!s.has(a)){s.add(a);let e=String(t?.title||t?.description?.text||`صورة اليوم من ويكيبيديا`).replace(/^File:/i,``).replace(/\.[^.]+$/,``).replace(/_/g,` `).trim();o.push({id:`wiki-potd-${o.length}`,name:e.length>34?`${e.slice(0,34)}...`:e,location:`Wikipedia · صورة اليوم`,url:a,source:`Wikipedia`,fallbackAccent:[110,178,168]})}}for(let e of i){if(e.status!==`fulfilled`)continue;let t=e.value?.query?.pages?Object.values(e.value.query.pages):[];for(let e of t){let t=e?.imageinfo?.[0];if(!t)continue;let n=Number(t.width||0),r=Number(t.height||0);if(n<1600||r<900||n<=r*1.2||!/^image\/(jpeg|png|webp)/i.test(String(t.mime||`image/jpeg`)))continue;let i=t.thumburl||(n<=2800?t.url:``);if(!i||s.has(i))continue;s.add(i);let a=String(e.title||``).replace(/^File:/i,``).replace(/\.[^.]+$/,``).replace(/_/g,` `).trim();o.push({id:`wiki-${e.pageid}`,name:a.length>34?`${a.slice(0,34)}...`:a||`مختارات ويكيبيديا`,location:`Wikipedia · Full HD`,url:i,source:`Wikipedia`,fallbackAccent:[110,178,168]})}}return or(o).slice(0,22)}async function ur(){let e=[[82,164,224],[212,148,86],[94,184,142],[164,134,222]],t=[],n=new Set;try{let r=await k(`/api/wallpapers/wallhaven`,9e3),i=Array.isArray(r?.items)?r.items:[];for(let r of i){let i=String(r?.url||``).trim();i&&!n.has(i)&&(n.add(i),t.push({id:String(r.id||`wh-${t.length}`),name:String(r.name||`خلفية طبيعية فائقة الدقة`).slice(0,34),location:String(r.location||`Wallhaven · 4K UHD`),url:i,source:`Wallhaven`,fallbackAccent:e[t.length%e.length]}))}}catch{}return or(t).slice(0,22)}async function dr(){let e=or([`nebula`,`aurora`,`galaxy`,`earth`]).slice(0,2),t=await Promise.allSettled(e.map(e=>k(`https://images-api.nasa.gov/search?q=${encodeURIComponent(e)}&media_type=image&page_size=24`,8500))),n=[],r=new Set;for(let e of t){if(e.status!==`fulfilled`)continue;let t=Array.isArray(e.value?.collection?.items)?e.value.collection.items:[];for(let e of t){let t=e?.data?.[0],i=String(t?.nasa_id||``),a=String(e?.href||``).replace(/^http:\/\//i,`https://`),o=String(e?.links?.[0]?.href||``);t&&i&&a&&/\.(jpg|jpeg|png)$/i.test(o)&&(r.has(i)||(r.add(i),n.push({nasaId:i,title:String(t.title||`صورة فضائية من ناسا`).trim(),collectionHref:a})))}}let i=or(n).slice(0,18),a=await Promise.allSettled(i.map(async e=>{let t=await k(e.collectionHref,7e3);if(!Array.isArray(t))return null;let n=t.map(e=>String(e||``).replace(/^http:\/\//i,`https://`)).filter(e=>/\.(jpg|jpeg|png)$/i.test(e)),r=n.find(e=>/~large\.(jpg|jpeg|png)$/i.test(e))||n.find(e=>/~orig\.(jpg|jpeg|png)$/i.test(e))||n.find(e=>/~medium\.(jpg|jpeg|png)$/i.test(e))||``;return r?{id:`nasa-${e.nasaId}`,name:e.title.length>34?`${e.title.slice(0,34)}...`:e.title,location:`NASA · الفضاء والأرض`,url:r,source:`NASA`,fallbackAccent:[118,152,232]}:null})),o=[],s=new Set;for(let e of a)e.status===`fulfilled`&&e.value&&(s.has(e.value.url)||(s.add(e.value.url),o.push(e.value)));return o.slice(0,16)}async function fr(e){if(e===`reddit`)return sr();if(e===`bing`)return cr();if(e===`wikipedia`)return lr();if(e===`unsplash`)return ur();if(e===`nasa`)return dr();let t=(await Promise.allSettled([cr(),ur(),lr(),sr(),dr()])).filter(e=>e.status===`fulfilled`&&Array.isArray(e.value)&&e.value.length>0).map(e=>e.value.slice(0,9)),n=[],r=new Set;for(let e=0;e<9;e++)for(let i of t){let t=i[e];t&&!r.has(t.url)&&(r.add(t.url),n.push(t))}return n}async function pr(e){let t=String(e||``).trim();if(!t)return[];let n=t.toLowerCase(),r=[];for(let e of E)for(let t of e.cities)(t.name.toLowerCase().includes(n)||t.id.toLowerCase().includes(n)||e.name.toLowerCase().includes(n))&&r.push({id:t.id,cityName:t.name,countryName:e.name,countryCode:e.code,admin1:e.name,lat:t.lat,lon:t.lon,timeZone:t.timeZone||e.timeZone,method:e.method,gl:e.gl,ceid:e.ceid});let i=[];try{let e=await k(`https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(t)}&count=8&language=ar&format=json`,7500);e?.results&&e.results.length!==0||(e=await k(`https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(t)}&count=8&language=en&format=json`,7500));let n=Array.isArray(e?.results)?e.results:[];for(let e of n){let n=String(e.country_code||`PS`).toUpperCase(),r=E.find(e=>e.code===n);i.push({id:`geo-${e.id}`,cityName:String(e.name||t),countryName:r?r.name:String(e.country||n),countryCode:n,admin1:String(e.admin1||e.country||``),lat:Number(e.latitude),lon:Number(e.longitude),timeZone:String(e.timezone||r?.timeZone||`auto`),method:r?r.method:3,gl:r?r.gl:n,ceid:r?r.ceid:`${n}:ar`})}}catch{}let a=new Set,o=[];for(let e of[...r.slice(0,6),...i]){let t=`${e.cityName}-${e.lat.toFixed(1)}-${e.lon.toFixed(1)}`;if(!a.has(t)&&(a.add(t),o.push(e),o.length>=10))break}return o}async function mr(e,t){let[n,r,i]=await Promise.allSettled([k(`https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${e}&lon=${t}&accept-language=ar&addressdetails=1`,7500),k(`https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=${e}&longitude=${t}&localityLanguage=ar`,7500),k(`https://api.open-meteo.com/v1/forecast?latitude=${e}&longitude=${t}&current=temperature_2m&timezone=auto&forecast_days=1`,7500)]),a=``,o=`PS`,s=``,c=`auto`;if(i.status===`fulfilled`&&i.value?.timezone&&(c=String(i.value.timezone)),n.status===`fulfilled`&&n.value?.address){let e=n.value.address;a=e.city||e.town||e.village||e.municipality||e.suburb||e.state_district||e.state||``,e.country_code&&(o=String(e.country_code).toUpperCase()),e.country&&(s=String(e.country))}if(!a&&r.status===`fulfilled`&&r.value){let e=r.value;a=e.city||e.locality||e.principalSubdivision||``,e.countryCode&&(o=String(e.countryCode).toUpperCase()),!s&&e.countryName&&(s=String(e.countryName))}let l=null,u=null,d=1/0;for(let n of E)for(let r of n.cities){let i=r.lat-e,a=r.lon-t,o=Math.hypot(i,a);o<d&&(d=o,l=r,u=n)}l&&u&&d<.11&&(a||=l.name,o===`PS`||u.code===`PS`)&&(o=u.code,s=u.name);let f=E.find(e=>e.code===o),p=f?f.name:s||o,m=c&&c!==`auto`?c:f?.timeZone||Intl.DateTimeFormat().resolvedOptions().timeZone||`Asia/Hebron`;return{cityId:l&&d<.08?l.id:`gps-${e.toFixed(3)}-${t.toFixed(3)}`,cityName:a||l?.name||`الموقع الحالي`,countryCode:o,countryName:p,lat:e,lon:t,timeZone:m,method:f?f.method:3,gl:f?f.gl:o,ceid:f?f.ceid:`${o}:ar`,source:`gps`}}async function hr(e){let t=String(e||`PS`).trim().toUpperCase(),n=`https://de1.api.radio-browser.info/json/stations/bycountrycodeexact/${encodeURIComponent(t)}?limit=24&hidebroken=true&order=votes&reverse=true`;try{let e=await k(n,6500);if(!Array.isArray(e))return[];let r=new Set,i=[];for(let n of e){let e=String(n?.url_resolved||n?.url||``).trim();if(!/^https:\/\//i.test(e)||Number(n?.hls)===1||/\.m3u8(\?|$)/i.test(e)||r.has(e))continue;r.add(e);let a=String(n?.name||``).trim();if(!a)continue;let o=String(n?.state||n?.country||``).trim(),s=String(n?.tags||``).split(`,`).map(e=>e.trim()).filter(Boolean).slice(0,2).join(` · `);if(i.push({id:`rb-${t.toLowerCase()}-${n.stationuuid||i.length}`,name:a,city:o||t,category:s||`إذاعة محلية مباشرة`,group:`local`,streamUrl:e}),i.length>=16)break}return i}catch{return[]}}async function gr(){try{let e=await k(`https://mp3quran.net/api/v3/radios?language=ar`,6500),t=Array.isArray(e?.radios)?e.radios:[],n=new Set,r=[];for(let e of t){let t=String(e?.url||``).trim().replace(/^http:\/\//i,`https://`),i=String(e?.name||``).trim();t&&i&&!n.has(t)&&(n.add(t),r.push({id:`mp3q-${e.id||r.length}`,name:i.startsWith(`الشيخ`)||i.startsWith(`إذاعة`)||i.startsWith(`تلاوة`)?i:`القارئ ${i}`,city:`بث قرآني مباشر (MP3Quran)`,category:`تلاوة متواصلة 24 ساعة`,group:`reciters`,streamUrl:t}))}return r}catch{return[]}}function _r(e,t,n=null){let r=Number(e?.lat)||0,i=Number(e?.lon)||0,a=e?.timeZone&&e.timeZone!==`auto`?e.timeZone:`UTC`,o=n?new Date(n):new Date,s=(e=>{try{let t=(new Intl.DateTimeFormat(`en-US`,{timeZone:a,timeZoneName:`longOffset`}).formatToParts(e).find(e=>e.type===`timeZoneName`)?.value||``).match(/GMT([+-])(\d{1,2})(?::(\d{2}))?/);if(t)return(t[1]===`-`?-1:1)*(Number(t[2])+Number(t[3]||0)/60)}catch{}try{let t=new Intl.DateTimeFormat(`en-US`,{timeZone:a,year:`numeric`,month:`2-digit`,day:`2-digit`,hour:`2-digit`,minute:`2-digit`,second:`2-digit`,hour12:!1}).formatToParts(e),n=e=>Number(t.find(t=>t.type===e)?.value||0);return(Date.UTC(n(`year`),n(`month`)-1,n(`day`),n(`hour`)%24,n(`minute`),n(`second`))-e.getTime())/36e5}catch{return-e.getTimezoneOffset()/60}})(o),c=o.getFullYear(),l=o.getMonth()+1,u=o.getDate();try{let e=new Intl.DateTimeFormat(`en-CA`,{timeZone:a,year:`numeric`,month:`2-digit`,day:`2-digit`}).formatToParts(o);c=Number(e.find(e=>e.type===`year`)?.value||c),l=Number(e.find(e=>e.type===`month`)?.value||l),u=Number(e.find(e=>e.type===`day`)?.value||u)}catch{}let d={0:{fajr:16,isha:14,ishaMin:0},1:{fajr:18,isha:18,ishaMin:0},2:{fajr:15,isha:15,ishaMin:0},3:{fajr:18,isha:17,ishaMin:0},4:{fajr:18.5,isha:0,ishaMin:90},5:{fajr:19.5,isha:17.5,ishaMin:0}},f=d[t]||d[4],p=Math.PI/180,m=Math.floor((14-l)/12),h=c+4800-m,g=l+12*m-3,_=u+Math.floor((153*g+2)/5)+365*h+Math.floor(h/4)-Math.floor(h/100)+Math.floor(h/400)-32045-2451545,v=357.529+.98560028*_,y=280.459+.98564736*_,b=y+1.915*Math.sin(v*p)+.02*Math.sin(2*v*p),x=23.439-36e-8*_,ee=Math.sin(x*p)*Math.sin(b*p),te=Math.asin(ee)/p,S=y/15-Math.atan2(Math.cos(x*p)*Math.sin(b*p),Math.cos(b*p))/p/15,ne=12+s-i/15-S;function re(e){let t=(Math.sin(e*p)-Math.sin(r*p)*Math.sin(te*p))/(Math.cos(r*p)*Math.cos(te*p));return Math.acos(Math.max(-1,Math.min(1,t)))/p/15}let C=ne-re(-f.fajr),ie=ne-re(-.833),ae=ne+re(Math.atan(1/(1+Math.tan(Math.abs(r-te)*p)))/p),oe=ne+re(-.833),se;se=f.ishaMin>0?oe+f.ishaMin/60:ne+re(-f.isha);let ce=ne+2/60;function w(e){let t=e*60;for(;t<0;)t+=1440;for(;t>=1440;)t-=1440;return Math.round(t)}return{prayers:[{id:`fajr`,name:`الفجر`,total:w(C),iqamaDelay:20},{id:`sunrise`,name:`الشروق`,total:w(ie),iqamaDelay:0},{id:`dhuhr`,name:`الظهر`,total:w(ce),iqamaDelay:15},{id:`asr`,name:`العصر`,total:w(ae),iqamaDelay:20},{id:`maghrib`,name:`المغرب`,total:w(oe),iqamaDelay:10},{id:`isha`,name:`العشاء`,total:w(se),iqamaDelay:15}].map(e=>{let t=tn(Math.floor(e.total/60),e.total%60),n=`—`;if(e.iqamaDelay>0){let t=(e.total+e.iqamaDelay)%1440;n=tn(Math.floor(t/60),t%60)}return{id:e.id,name:e.name,adhan:t,iqama:n,baseMinutes:e.total,minutes:e.total,iqamaDelay:e.iqamaDelay}}),hijriFormatted:``,metaTimezone:a,effectiveMethod:t,dateOffset:0}}var ei=new Map;function ti(e,t){if(!t)return``;let n=ei.get(e);if(n&&n.source===t)return n.url;let r=t;try{let e=t.indexOf(`,`),i=e>=0?t.slice(e+1):``;if(e>=0&&i){let e=atob(i),a=new Uint8Array(e.length);for(let t=0;t<e.length;t+=1)a[t]=e.charCodeAt(t);let o=/^data:([^;,]+)/.exec(t),s=new Blob([a],{type:o?o[1]:`image/png`}),c=URL.createObjectURL(s);n&&String(n.url).startsWith(`blob:`)&&URL.revokeObjectURL(n.url),r=c}}catch{r=t}return ei.set(e,{source:t,url:r}),r}function M(e){return String(e||``).replace(/&/g,`&amp;`).replace(/</g,`&lt;`).replace(/>/g,`&gt;`).replace(/"/g,`&quot;`)}function ni(e){let t=`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">`;switch(e){case`play`:return`${t}<circle cx="12" cy="12" r="9"></circle><path d="M10 8.5 16 12l-6 3.5z" fill="currentColor" stroke="none"></path></svg>`;case`star`:return`${t}<path d="m12 3 2.7 5.6 6.1.9-4.4 4.3 1 6.1-5.4-2.9-5.4 2.9 1-6.1L3.2 9.5l6.1-.9L12 3Z"></path></svg>`;case`move`:return`${t}<path d="M12 3v18M3 12h18M12 3l-3 3M12 3l3 3M12 21l-3-3M12 21l3-3M3 12l3-3M3 12l3 3M21 12l-3-3M21 12l-3 3"></path></svg>`;case`info`:return`${t}<circle cx="12" cy="12" r="9"></circle><path d="M12 11v5"></path><circle cx="12" cy="7.6" r="1" fill="currentColor" stroke="none"></circle></svg>`;case`trash`:return`${t}<path d="M4 7h16M9 7V5h6v2M6 7l1 13h10l1-13M10 11v5M14 11v5"></path></svg>`;case`sort`:return`${t}<path d="M4 6h16M4 12h11M4 18h7"></path></svg>`;case`reset`:return`${t}<path d="M3 4v6h6"></path><path d="M3.5 13a9 9 0 1 0 2.6-7.4L3 10"></path></svg>`;case`arrowRight`:return`${t}<path d="M5 12h14M13 6l6 6-6 6"></path></svg>`;case`arrowLeft`:return`${t}<path d="M19 12H5M11 6l-6 6 6 6"></path></svg>`;case`eye`:return`${t}<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z"></path><circle cx="12" cy="12" r="3"></circle></svg>`;default:return t}}function ri(e){return M(e).replace(/[﴿﴾]/g,e=>`<span class="quran-bracket">${e}</span>`)}function ii(e,t){let n=g(e,t),r=(n.form||[`W`,`W`,`W`,`W`,`W`]).map(e=>{let t=e.toLowerCase();return`<span class="form-pill ${t}" title="${e===`W`?`فوز`:e===`D`?`تعادل`:`خسارة`}">${t===`w`?`ف`:t===`d`?`ت`:`خ`}</span>`}).join(``);return`
    <div class="team-spotlight-card">
      <div class="team-spotlight-header">
        <div style="display:flex;align-items:center;gap:12px;">
          <div class="team-spotlight-emblem-wrap" style="border-color:${n.primaryColor||`var(--accent-color)`};">
            <span>${n.emblem||`⚽`}</span>
          </div>
          <div>
            <div class="team-spotlight-title">${M(n.name)}</div>
            <div class="team-spotlight-meta">${M(n.fullName||n.name)} · ${M(n.league||``)}</div>
          </div>
        </div>
        <div class="team-form-pills" title="آخر نتائج الفريق (من اليمين لليسار)">
          <span style="font-size:11.5px;color:var(--text-muted);margin-left:4px;">النتائج الأخيرة:</span>
          ${r}
        </div>
      </div>
      <div class="team-spotlight-grid">
        <div class="team-stat-chip">
          <span class="team-stat-label">الملعب الرئيسي</span>
          <span class="team-stat-value">${M(n.stadium||`—`)}</span>
        </div>
        <div class="team-stat-chip">
          <span class="team-stat-label">المدير الفني</span>
          <span class="team-stat-value">${M(n.coach||`—`)}</span>
        </div>
        <div class="team-stat-chip">
          <span class="team-stat-label">قائد الفريق</span>
          <span class="team-stat-value">${M(n.captain||`—`)}</span>
        </div>
        <div class="team-stat-chip">
          <span class="team-stat-label">الترتيب والنقاط</span>
          <span class="team-stat-value">${M(n.standing||`متصدر الدوري`)}</span>
        </div>
        <div class="team-stat-chip" style="grid-column:1/-1;">
          <span class="team-stat-label">أبرز الألقاب والبطولات</span>
          <span class="team-stat-value">${M(n.honors||`—`)}</span>
        </div>
      </div>
      ${n.upcomingFixture?`
        <div class="team-upcoming-fixture">
          <div>
            <span style="font-weight:700;color:var(--accent-color);">المباراة القادمة: </span>
            <span>${M(n.name)} ضد ${M(n.upcomingFixture.opponent)}</span>
            <span style="font-size:11.5px;color:var(--text-muted);margin-right:6px;">(${M(n.upcomingFixture.competition)})</span>
          </div>
          <div style="font-size:12px;color:var(--text-secondary);">
            <span>${M(n.upcomingFixture.date)} ${M(n.upcomingFixture.time)}</span>
            <span style="margin:0 4px;">·</span>
            <span>${M(n.upcomingFixture.channel)}</span>
          </div>
        </div>
      `:``}
    </div>
  `}function ai(e){let t=Math.max(0,Math.floor(Number(e)||0)),n=Math.floor(t/3600),r=Math.floor(t%3600/60),i=t%60;return n>0?`${n}:${String(r).padStart(2,`0`)}:${String(i).padStart(2,`0`)}`:`${String(r).padStart(2,`0`)}:${String(i).padStart(2,`0`)}`}function N(e,t=-1,n=6,r=!0){return`
    <div class="modal-top-bar">
      <div class="modal-title-group">
        <h2 class="modal-title" id="modal-title">${e}</h2>
        ${t>=0?`<div class="modal-dots-row" aria-hidden="true">
          ${Array.from({length:n},(e,n)=>`<span class="card-dot ${n===t?`is-active`:``}"></span>`).join(``)}
        </div>`:``}
        <div class="modal-progress-track" id="modal-progress-track" hidden>
          <div class="modal-progress-fill" id="modal-progress-fill"></div>
        </div>
      </div>
      <div style="display:flex;align-items:center;gap:16px;">
        ${r?`<span class="modal-nav-hint">◄ ► للتبديل · ▲ ▼ للتنقل · OK للاختيار · رجوع للعودة</span>`:``}
        <button type="button" class="modal-close-btn focusable" data-modal-action="close">إغلاق (Esc)</button>
      </div>
    </div>
  `}function oi(e){let{modalType:t,state:n,cityData:r,nextPrayerInfo:i,tabOrder:a,newsCategories:o,sourceNewsMap:l={},leagues:u,matches:d,sacredItems:g,hadithList:_=[],tvApps:y,deviceApps:b=[],surahCache:te={},mushafAudioPlaying:ne=!1,mushafCurrentTime:le=0,mushafDuration:ue=0,mushafAudioStatus:pe=`جاهز`,radioStatus:me=`متوقف`,wallpapers:ge=s,wallpaperLoading:T=!1,activeLocation:_e,localTimeLabel:et=``,markets:nt=[],allStations:rt=w,adhanPlaying:it=!1,adhanStatus:ot=`جاهز`,audioAutoplayUnlocked:st=!1}=e,ct=c[n.cityId]||c.jericho,O=_e||{countryCode:`PS`,countryName:`فلسطين`,cityId:ct.id,cityName:r?.name||ct.name,lat:31.8611,lon:35.4618,timeZone:`Asia/Hebron`,method:3,source:`catalog`},lt=D(O.countryCode||`PS`);if(t===`onboarding`){let e={prayer:`مواقيت اليوم`,weather:`الطقس`,news:`الأخبار`,standings:`ترتيب الدوري`,matches:`مباريات فرقك`,sacred:`آية اليوم / حديث اليوم`,notes:`المذكرة والمهام`,birthdays:`أعياد الميلاد`,islamicEvents:`المناسبات الدينية`,nationalEvents:`المناسبات الوطنية`,globalEvents:`المناسبات العالمية`,worldNews:`الأخبار العالمية`,localNews:`الأخبار المحلية`,techNews:`الأخبار التقنية`},t=Math.max(0,Math.min(5,Number(n.onboardingStep||0))),r=[`مرحباً بك في مِحور TV`,`حدّد موقعك`,`اختر فريقك المفضل`,`اختر مصادر الأخبار`,`اختر التبويبات الظاهرة`,`جاهز للانطلاق`],i=[`ست خطوات سريعة فقط لتجهيز واجهتك: موقعك، فريقك، مصادر أخبارك، والتبويبات التي تهمّك. كل خطوة اختيارية ويمكن تخطيها الآن أو تعديلها لاحقاً من الإعدادات.`,`الموقع يضبط مواقيت الصلاة والوقت والتاريخ والطقس والأخبار المحلية والمناسبات الوطنية تلقائياً.`,`يُستخدم فريقك المفضل لترتيب تبويبي الدوري والمباريات وإبراز مبارياته أولاً.`,`اختر مصادر الأخبار التي تريد متابعتها في تبويبات الأخبار العالمية والمحلية والتقنية.`,`حدّد التبويبات التي تظهر في بطاقة المعلومات الرئيسية — ويمكنك إعادة ترتيبها لاحقاً.`,`راجع ملخّص إعداداتك، ثم ابدأ الاستخدام أو عدّل أي خطوة من الإعدادات في أي وقت.`],a=Array.isArray(n.enabledTabs)?n.enabledTabs:Object.keys(e),o=n.selectedNewsSources||{},s=n.draftCountryCode||O.countryCode||`PS`,c=D(s),l=E.map(e=>`<option value="${e.code}" ${e.code===s?`selected`:``}>${M(e.name)}</option>`).join(``),u=c.cities.map(e=>`<option value="${e.id}" ${e.id===O.cityId?`selected`:``}>${M(e.name)}</option>`).join(``),d=f[O.countryCode]||f.PS,m=Array.from(new Set([d.national.name,...d.clubs,...p])).slice(0,18),h=(e,t)=>{let n=tt[e]||[],r=Array.isArray(o[e])?o[e]:[];return`
        <div style="display:flex;flex-direction:column;gap:6px;">
          <div style="font-size:13px;color:var(--text-secondary);font-weight:600;">${t}</div>
          <div class="onboarding-choice-grid">
            ${n.map(t=>`
                <button
                  type="button"
                  class="onboarding-choice focusable ${r.includes(t.id)?`is-active`:``}"
                  data-modal-action="onboarding-toggle-source"
                  data-group="${e}"
                  data-source-id="${t.id}"
                >
                  ${r.includes(t.id)?`✓ `:``}${t.id===`city_local`?`أخبار ${M(O.cityName)}`:M(t.name)}
                </button>
              `).join(``)}
          </div>
        </div>
      `},g=(Array.isArray(o.worldNews)?o.worldNews.length:0)+(Array.isArray(o.localNews)?o.localNews.length:0)+(Array.isArray(o.techNews)?o.techNews.length:0),_=``;return _=t===0?`
        <div class="onboarding-choice-grid">
          <div class="onboarding-choice">📍 موقعك ومدينتك</div>
          <div class="onboarding-choice">⚽ فريقك المفضل</div>
          <div class="onboarding-choice">📰 مصادر الأخبار</div>
          <div class="onboarding-choice">🗂️ التبويبات الظاهرة</div>
        </div>
        <div class="onboarding-hint">
          يمكنك الضغط على «لاحقاً» لإكمال الإعداد من قائمة الإعدادات لاحقاً، أو «البدء بالإعدادات الافتراضية» للانتقال مباشرة إلى الشاشة الرئيسية.
        </div>
      `:t===1?`
        <div class="settings-group-block">
          <div class="settings-group-title">اختر الدولة ثم المدينة</div>
          <div class="settings-location-grid">
            <label class="settings-location-field">
              <span class="settings-location-field-label">الدولة</span>
              <select id="onboarding-country-select" class="settings-select-input focusable">${l}</select>
            </label>
            <label class="settings-location-field">
              <span class="settings-location-field-label">المدينة (${c.cities.length} مدينة)</span>
              <select id="onboarding-city-select" class="settings-select-input focusable">${u}</select>
            </label>
          </div>
          <div class="settings-counter-pill">الموقع الحالي: ${M(O.cityName)} · ${M(O.countryName)}</div>
          <div class="modal-tabs-strip">
            <button type="button" class="modal-tab-btn focusable" data-modal-action="detect-device-location">
              📡 طلب إذن الموقع وتحديد موقعي (اختياري)
            </button>
          </div>
          <div class="onboarding-hint">هذا الإذن اختياري — يمكنك تخطي هذه الخطوة وضبط الموقع يدوياً.</div>
        </div>
      `:t===2?`
        <div class="settings-group-block">
          <div class="settings-group-title">اختر فريقك المفضل</div>
          <div class="onboarding-choice-grid">
            ${m.map(e=>`
                <button
                  type="button"
                  class="onboarding-choice focusable ${n.favoriteTeam===e?`is-active`:``}"
                  data-modal-action="onboarding-team"
                  data-team="${M(e)}"
                >
                  ${n.favoriteTeam===e?`✓ `:``}${M(e)}
                </button>
              `).join(``)}
          </div>
          <div class="onboarding-hint">المختار حالياً: ${M(n.favoriteTeam||`ريال مدريد`)}</div>
        </div>
      `:t===3?`
        <div class="settings-group-block">
          ${h(`worldNews`,`مصادر الأخبار العالمية`)}
          ${h(`localNews`,`مصادر الأخبار المحلية (${M(O.cityName)})`)}
          ${h(`techNews`,`مصادر الأخبار التقنية`)}
          <div class="onboarding-hint">المختار: ${g} مصدر · يجب إبقاء مصدر واحد على الأقل لكل تبويب.</div>
        </div>
      `:t===4?`
        <div class="settings-group-block">
          <div class="settings-group-title">التبويبات التي تظهر في البطاقة (${a.length} من ${Object.keys(e).length})</div>
          <div class="onboarding-choice-grid">
            ${Object.keys(e).map(t=>`
                <button
                  type="button"
                  class="onboarding-choice focusable ${a.includes(t)?`is-active`:``}"
                  data-modal-action="onboarding-toggle-tab"
                  data-tab-key="${t}"
                >
                  ${a.includes(t)?`✓ `:`○ `}${e[t]}
                </button>
              `).join(``)}
          </div>
          <div class="onboarding-hint">يمكنك إعادة ترتيب التبويبات لاحقاً من قسم «البطاقة والتبويبات».</div>
        </div>
      `:`
        <div class="settings-reorder-list">
          ${[{label:`📍 الموقع`,value:`${O.cityName} · ${O.countryName}`},{label:`⚽ الفريق المفضل`,value:n.favoriteTeam||`ريال مدريد`},{label:`📰 مصادر الأخبار`,value:`${g} مصدر مختار`},{label:`🗂️ التبويبات الظاهرة`,value:`${a.length} تبويب`},{label:`🔔 الإشعارات`,value:n.notificationsEnabled===!1?`ملغاة — يمكن تفعيلها من الإعدادات`:`مفعّلة · قبل ${Number(n.notifLeadDays??1)} يوم و ${Number(n.notifLeadHours??0)} ساعة`}].map(e=>`
              <div class="settings-reorder-row">
                <span style="font-size:14px;font-weight:600;">${e.label}</span>
                <span class="settings-counter-pill">${M(e.value)}</span>
              </div>
            `).join(``)}
        </div>
        <div class="onboarding-hint">
          كل هذه الإعدادات قابلة للتعديل من قائمة الإعدادات، ويمكنك إعادة هذا المعالج من زر «✨ معالج الترحيب» أسفل قائمة الإعدادات.
        </div>
      `,`
      <div class="modal-top-bar">
        <div class="modal-title-group">
          <h2 class="modal-title" id="modal-title">الإعداد الترحيبي · الخطوة ${t+1} من 6</h2>
          <div class="onboarding-progress-row" aria-hidden="true">
            ${Array.from({length:6},(e,n)=>`<span class="card-dot ${n===t?`is-active`:``}"></span>`).join(``)}
          </div>
        </div>
        <button type="button" class="modal-close-btn focusable" data-modal-action="close">إغلاق (Esc)</button>
      </div>

      <div class="onboarding-panel">
        <div class="onboarding-head">
          <div class="onboarding-hero-title">${r[t]}</div>
          <div class="onboarding-hero-text">${i[t]}</div>
        </div>
        <div class="onboarding-scroll">${_}</div>
        <div class="onboarding-actions">
          <div class="onboarding-actions-group">
            <button type="button" class="modal-tab-btn focusable" data-modal-action="onboarding-later">لاحقاً</button>
            <button type="button" class="modal-tab-btn focusable" data-modal-action="onboarding-defaults">البدء بالإعدادات الافتراضية</button>
          </div>
          <div class="onboarding-actions-group">
            ${t>0?`<button type="button" class="modal-tab-btn focusable" data-modal-action="onboarding-back">◀ السابق</button>`:``}
            ${t>0&&t<5?`<button type="button" class="modal-tab-btn focusable" data-modal-action="onboarding-skip">تخطي هذه الخطوة</button>`:``}
            ${t<5?`<button type="button" class="modal-tab-btn focusable is-active onboarding-primary" data-modal-action="onboarding-next">التالي ▶</button>`:`<button type="button" class="modal-tab-btn focusable is-active onboarding-primary" data-modal-action="onboarding-finish">ابدأ الآن ✓</button>`}
          </div>
        </div>
      </div>
    `}if(t===`weather`){let e=r.weather,t=a.indexOf(`weather`),n=e.hourly.map(e=>`
        <div class="weather-hour-col">
          <span class="weather-hour-time">${e.time}</span>
          ${mt(e.icon,`row-icon`)}
          <span class="weather-hour-temp">${e.temp}°</span>
          <span class="weather-hour-rain">${e.rain}%</span>
        </div>
      `).join(``),i=e.fiveDay.map((e,t)=>`
        <tr class="${t===0?`is-accented`:``}">
          <td>${e.day}</td>
          <td><span style="display:inline-flex;align-items:center;gap:8px;">${mt(e.icon,`row-icon`)}${e.condition}</span></td>
          <td>${e.high}° / ${e.low}°</td>
          <td>${e.rain}</td>
          <td>${e.sun}</td>
        </tr>
      `).join(``);return`
      ${N(`الطقس · ${O.cityName} (${O.countryName})`,t,a.length)}
      <div class="weather-hero-row">
        <div>
          <div class="weather-hero-temp">${e.currentTemp}°</div>
          <div style="font-size:20px;font-weight:500;margin-top:4px;">${e.condition}</div>
          <div style="font-size:14px;color:var(--text-secondary);margin-top:4px;">
            الإحساس ${e.feelsLike}° · الرطوبة ${e.humidity}% · الرياح ${e.windSpeed} كم/س · التوقيت: ${M(O.timeZone||``)}
          </div>
        </div>

      </div>

      <div class="modal-glass-panel">
        <div style="font-size:14px;font-weight:500;color:var(--text-secondary);margin-bottom:10px;">الساعات القادمة (12 ساعة)</div>
        <div class="weather-hourly-strip">${n}</div>
      </div>

      <div class="modal-glass-panel">
        <div style="font-size:14px;font-weight:500;color:var(--text-secondary);margin-bottom:8px;">الأيام القادمة</div>
        <table class="modal-table">
          <thead>
            <tr>
              <th>اليوم</th>
              <th>الحالة</th>
              <th>العظمى / الصغرى</th>
              <th>المطر</th>
              <th>الشروق / الغروب</th>
            </tr>
          </thead>
          <tbody>${i}</tbody>
        </table>
      </div>
    `}if(t===`prayer`){let e=a.indexOf(`prayer`),t=r.prayers.map(e=>{let t=e.id===i.prayer.id,n=t?i.isIqamaPhase?`الإقامة بعد ${i.remainingLabel}`:`القادمة · بعد ${i.remainingLabel}`:e.minutes<i.nowMinutes?`أُقيمت`:`لاحقاً اليوم`;return`
          <tr class="${t?`is-accented`:``}">
            <td>${e.name}</td>
            <td>${e.adhan}</td>
            <td>${e.iqama}</td>
            <td>${n}</td>
          </tr>
        `}).join(``);return`
      ${N(`مواقيت الصلاة · ${O.cityName} (${O.countryName})`,e,a.length)}

      <div class="modal-glass-panel">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;flex-wrap:wrap;gap:8px;">
          <span style="font-size:16px;font-weight:700;color:var(--accent-color);">
            الصلاة القادمة: ${i.prayer.name} (${i.prayer.adhan})
          </span>
          <span style="font-size:14px;color:var(--text-secondary);">
            ${i.countdownSummary}${et?` · الساعة الآن: ${et}`:``}
          </span>
        </div>
        <table class="modal-table">
          <thead>
            <tr>
              <th>الصلاة</th>
              <th>موعد الأذان</th>
              <th>موعد الإقامة</th>
              <th>الحالة والعد التنازلي</th>
            </tr>
          </thead>
          <tbody>${t}</tbody>
        </table>
      </div>
      ${Array.isArray(r.prayerDays)&&r.prayerDays.length>1?r.prayerDays.slice(1).map(e=>`
        <div class="modal-glass-panel" style="margin-top:12px;">
          <div style="font-size:15px;font-weight:700;color:var(--accent-color);margin-bottom:8px;">${M(e.label||``)}</div>
          <div style="display:flex;flex-wrap:wrap;gap:6px 14px;font-size:14px;">
            ${(Array.isArray(e.prayers)?e.prayers:[]).map(e=>`<span>${M(e.name)}: ${M(e.adhan)}</span>`).join(``)}
          </div>
        </div>
      `).join(``):``}
    `}if(t===`worldNews`||t===`localNews`||t===`techNews`){let e=a.indexOf(t),r={worldNews:`الأخبار العالمية`,localNews:`الأخبار المحلية · ${O.cityName} (${O.countryName})`,techNews:`الأخبار التقنية`},i=Array.isArray(l[t])&&l[t].length>0?l[t]:o[0]?.items||[],s=Math.min(i.length-1,Math.max(0,Number(n.newsArticleIdx||0))),c=i[s]||i[0],u=i.map((e,t)=>`
        <button type="button" class="news-list-item focusable ${t===s?`is-selected`:``}" data-modal-action="select-article" data-idx="${t}">
          <span style="font-size:16px;font-weight:700;line-height:1.45;">${M(e.headline)}</span>
          <span style="font-size:13px;color:var(--text-muted);">${M(e.source)} · ${M(e.time)}</span>
        </button>
      `).join(``),d=(c?.bullets||[]).map(e=>`<li>${M(e)}</li>`).join(``);return`
      ${N(r[t],e,a.length)}

      <div class="news-split-layout">
        <div class="news-list-pane">${u}</div>
        <article class="modal-glass-panel news-preview-pane">
          <div style="font-size:13px;color:var(--accent-color);font-weight:500;">
            ${M(c?.source||``)} · ${M(c?.time||``)}
          </div>
          <h3 class="news-preview-headline">${M(c?.headline||``)}</h3>
          <p class="news-preview-summary">${M(c?.summary||``)}</p>
          <ul class="news-preview-bullets">${d}</ul>
        </article>
      </div>
    `}if(t===`notes`){let e=a.indexOf(`notes`),t=Array.isArray(n.notesTasks)?n.notesTasks:[],r=t.length===0?`<div style="font-size:14px;color:var(--text-muted);padding:10px 0;">لا توجد مذكرات أو مهام حالياً. أضف أول مذكرة من الحقل أعلاه.</div>`:t.map(e=>`
              <div class="settings-reorder-row">
                <div style="display:flex;align-items:center;gap:10px;min-width:0;">
                  <span class="settings-mini-btn ${e.done?``:`is-active`}">${M(e.kind||`مهمة`)}</span>
                  <span class="${e.done?`note-done-text`:``}" style="font-size:15px;">${M(e.text)}</span>
                </div>
                <div class="settings-reorder-controls">
                  <button type="button" class="settings-mini-btn focusable ${e.done?`is-active`:``}" data-modal-action="toggle-note-done" data-note-id="${e.id}">
                    ${e.done?`مكتملة ✓`:`تحديد كمكتمل`}
                  </button>
                  <button type="button" class="settings-mini-btn focusable" data-modal-action="delete-note" data-note-id="${e.id}">
                    حذف
                  </button>
                </div>
              </div>
            `).join(``);return`
      ${N(`المذكرة والمهام`,e,a.length)}
      <div class="settings-inline-form">
        <input
          type="text"
          id="modal-note-input"
          class="settings-text-input"
          placeholder="اكتب مذكرة أو مهمة جديدة..."
          value="${M(n.draftNoteText||``)}"
        />
        <select id="modal-note-kind" class="settings-select-input">
          <option value="مهمة" ${n.draftNoteKind===`مذكرة`?``:`selected`}>مهمة</option>
          <option value="مذكرة" ${n.draftNoteKind===`مذكرة`?`selected`:``}>مذكرة</option>
        </select>
        <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="save-new-note" data-form-prefix="modal">
          إضافة وحفظ
        </button>
      </div>
      <div class="modal-glass-panel settings-reorder-list">${r}</div>
    `}if(t===`birthdays`){let e=a.indexOf(`birthdays`),t=pt(n.birthdays||[],O.timeZone),r=Array.from({length:31},(e,t)=>t+1).map(e=>`<option value="${e}" ${Number(n.draftBdDay||1)===e?`selected`:``}>${e}</option>`).join(``),i=at.map((e,t)=>`<option value="${t+1}" ${Number(n.draftBdMonth||1)===t+1?`selected`:``}>${e}</option>`).join(``),o=t.length===0?`<div style="font-size:14px;color:var(--text-muted);padding:10px 0;">لا توجد أعياد ميلاد مسجّلة. أضف أول مناسبة من النموذج أعلاه.</div>`:t.map((e,t)=>`
              <div class="settings-reorder-row">
                <div style="display:flex;align-items:center;gap:12px;">
                  <span style="font-size:15.5px;font-weight:700;color:${t===0?`var(--accent-color)`:`var(--text-primary)`};">
                    ${M(e.name)}
                  </span>
                  <span style="font-size:13px;color:var(--text-muted);">${e.dateLabel}</span>
                </div>
                <div class="settings-reorder-controls">
                  <span class="settings-mini-btn ${t===0?`is-active`:``}">${e.countdownLabel}</span>
                  <button type="button" class="settings-mini-btn focusable" data-modal-action="delete-birthday" data-bd-id="${e.id}">
                    حذف
                  </button>
                </div>
              </div>
            `).join(``);return`
      ${N(`أعياد الميلاد الخاصة · العد التنازلي`,e,a.length)}
      <div class="settings-inline-form">
        <input
          type="text"
          id="modal-bd-name"
          class="settings-text-input"
          placeholder="الاسم أو المناسبة..."
          value="${M(n.draftBdName||``)}"
        />
        <select id="modal-bd-day" class="settings-select-input">${r}</select>
        <select id="modal-bd-month" class="settings-select-input">${i}</select>
        <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="save-new-birthday" data-form-prefix="modal">
          إضافة عيد ميلاد
        </button>
      </div>
      <div class="modal-glass-panel settings-reorder-list">${o}</div>
    `}if(t===`islamicEvents`){let e=a.indexOf(`islamicEvents`),t=ut(O.timeZone).map((e,t)=>`
        <tr class="${t===0?`is-accented`:``}">
          <td>${e.name}</td>
          <td>${e.hijriDateLabel}</td>
          <td>${e.gregDateLabel}</td>
          <td>${e.countdownLabel}</td>
        </tr>
      `).join(``);return`
      ${N(`المناسبات الدينية القادمة · التقويم الهجري`,e,a.length)}
      <div class="modal-glass-panel">
        <table class="modal-table">
          <thead>
            <tr>
              <th>المناسبة الإسلامية</th>
              <th>التاريخ الهجري</th>
              <th>الموافق ميلادياً</th>
              <th>الوقت المتبقي</th>
            </tr>
          </thead>
          <tbody>${t}</tbody>
        </table>
      </div>
    `}if(t===`nationalEvents`){let e=a.indexOf(`nationalEvents`),t=ft(O.countryCode,O.countryName,O.timeZone).map((e,t)=>`
        <tr class="${t===0?`is-accented`:``}">
          <td>${M(e.name)}</td>
          <td>${M(e.gregDateLabel)}</td>
          <td>${M(e.countdownLabel)}</td>
        </tr>
      `).join(``);return`
      ${N(`المناسبات الوطنية · ${O.countryName}`,e,a.length)}

      <div class="modal-glass-panel">
        <table class="modal-table">
          <thead>
            <tr>
              <th>المناسبة الوطنية</th>
              <th>التاريخ الميلادي</th>
              <th>الوقت المتبقي</th>
            </tr>
          </thead>
          <tbody>${t}</tbody>
        </table>
      </div>
    `}if(t===`globalEvents`){let e=a.indexOf(`globalEvents`),t=dt(O.timeZone).map((e,t)=>`
        <tr class="${t===0?`is-accented`:``}">
          <td>${e.name}</td>
          <td>${e.gregDateLabel}</td>
          <td>${e.countdownLabel}</td>
        </tr>
      `).join(``);return`
      ${N(`المناسبات العالمية القادمة · التقويم الميلادي`,e,a.length)}
      <div class="modal-glass-panel">
        <table class="modal-table">
          <thead>
            <tr>
              <th>المناسبة العالمية</th>
              <th>التاريخ الميلادي</th>
              <th>الوقت المتبقي</th>
            </tr>
          </thead>
          <tbody>${t}</tbody>
        </table>
      </div>
    `}if(t===`news`){let e=a.indexOf(`news`),t=o[n.newsCategoryIdx]||o[0],r=t.items[n.newsArticleIdx]||t.items[0];o.map((e,t)=>`
        <button type="button" class="modal-tab-btn focusable ${t===n.newsCategoryIdx?`is-active`:``}" data-modal-action="set-news-cat" data-idx="${t}">
          ${e.label}
        </button>
      `).join(``);let i=t.items.map((e,t)=>`
        <button type="button" class="news-list-item focusable ${t===n.newsArticleIdx?`is-selected`:``}" data-modal-action="select-article" data-idx="${t}">
          <span style="font-size:16px;font-weight:700;line-height:1.45;">${e.headline}</span>
          <span style="font-size:13px;color:var(--text-muted);">${e.source} · ${e.time}</span>
        </button>
      `).join(``),s=(r.bullets||[]).map(e=>`<li>${e}</li>`).join(``);return`
      ${N(`الأخبار · ${t.label}`,e,a.length)}

      <div class="news-split-layout">
        <div class="news-list-pane">${i}</div>
        <article class="modal-glass-panel news-preview-pane">
          <div style="font-size:13px;color:var(--accent-color);font-weight:500;">
            ${r.source} · ${r.time} · وقت القراءة: ${r.readTime}
          </div>
          <h3 class="news-preview-headline">${r.headline}</h3>
          <p class="news-preview-summary">${r.summary}</p>
          <ul class="news-preview-bullets">${s}</ul>
        </article>
      </div>
    `}if(t===`standings`){let e=a.indexOf(`standings`),t=u[n.leagueId]||u.laliga,r=t.standings.map(e=>`
          <tr class="${e.team===n.favoriteTeam?`is-accented`:``}">
            <td>${e.rank}</td>
            <td>${e.team}</td>
            <td>${e.played}</td>
            <td>${e.won}</td>
            <td>${e.draw}</td>
            <td>${e.lost}</td>
            <td>${e.gd}</td>
            <td>${e.points} نقطة</td>
          </tr>
        `).join(``);return`
      ${N(t.name,e,a.length)}

      <div class="modal-glass-panel">
        <table class="modal-table">
          <thead>
            <tr>
              <th>#</th>
              <th>الفريق</th>
              <th>لعب</th>
              <th>فوز</th>
              <th>تعادل</th>
              <th>خسارة</th>
              <th>الفارق</th>
              <th>النقاط</th>
            </tr>
          </thead>
          <tbody>${r}</tbody>
        </table>
      </div>
    `}if(t===`matches`){let e=a.indexOf(`matches`),t=n.matchesFilterMode||`all`,r=n.favoriteTeam||`ريال مدريد`,i=d.filter(e=>e.home.includes(r)||e.away.includes(r)||r.includes(e.home)||r.includes(e.away)),o=(t===`fav`?i:d).map(e=>`
      <div class="modal-glass-panel match-modal-card ${e.home.includes(r)||e.away.includes(r)?`is-accented`:``}">
        <div style="display:flex;justify-content:space-between;font-size:13px;color:var(--text-muted);">
          <span>${e.league}</span>
          <span class="${e.status===`مباشر`?`match-live-tag`:``}">${e.displayTime}</span>
        </div>
        <div class="match-modal-teams">
          <span style="${e.home.includes(r)?`font-weight:800;color:var(--accent-color);`:``}">${e.home}</span>
          <span style="color:var(--accent-color);font-variant-numeric:tabular-nums;">${e.status===`مباشر`||e.status===`انتهت`?e.scoreOrTime:`×`}</span>
          <span style="${e.away.includes(r)?`font-weight:800;color:var(--accent-color);`:``}">${e.away}</span>
        </div>
        <div style="display:flex;justify-content:space-between;font-size:13.5px;color:var(--text-secondary);border-top:1px solid var(--row-divider);padding-top:8px;">
          <span>${e.channel} · ${e.commentator}</span>
          <span>${e.stadium}</span>
        </div>
      </div>
    `).join(``);return`
      ${N(`مباريات فرقك والبطولات الكبرى`,e,a.length)}

      ${ii(r,O.countryCode)}
      <div class="matches-modal-grid" style="margin-top:12px;">
        ${o.length>0?o:`<div class="modal-glass-panel" style="grid-column:1/-1;text-align:center;padding:24px;font-size:14px;color:var(--text-secondary);">لا توجد مباريات جارية اليوم لفريق ${M(r)} — تفاصيل اللقاء القادم والقناة الناقلة موضحة في بطاقة الفريق أعلاه.</div>`}
      </div>
    `}if(t===`sacred`){let e=a.indexOf(`sacred`),t=g[n.sacredIdx%g.length];return`
      ${N(`آية اليوم والتفسير · حديث اليوم`,e,a.length)}

      <div class="dual-sacred-grid">
        <section class="modal-glass-panel sacred-modal-card">
          <div class="sacred-modal-title">آية اليوم · ${t.surah}</div>
          <div class="sacred-modal-arabic">${ri(t.verse)}</div>
          <div class="sacred-modal-tafsir"><strong style="color:var(--text-primary);">التفسير الميسر:</strong> ${t.tafsir}</div>
        </section>
        <section class="modal-glass-panel sacred-modal-card">
          <div class="sacred-modal-title">حديث اليوم · ${t.hadithSource}</div>
          <div class="sacred-modal-arabic" style="font-size:21px;">${t.hadith}</div>
          <div class="sacred-modal-tafsir"><strong style="color:var(--text-primary);">معنى الحديث:</strong> ${t.hadithSharh}</div>
        </section>
      </div>
    `}if(t===`adhkar`){let e=v.map(e=>{let t=n.adhkarRemaining[e.id]??e.count;return`
        <button type="button" class="adhkar-row-btn focusable" data-modal-action="tap-dhikr" data-dhikr-id="${e.id}">
          <div>
            <div class="adhkar-row-text">${e.text}</div>
            <div style="font-size:13px;color:var(--text-muted);margin-top:4px;">${e.note}</div>
          </div>
          <span class="adhkar-counter-badge">${t>0?`${t} متبقي`:`تم ✓`}</span>
        </button>
      `}).join(``);return`
      ${N(`أذكار الصباح والمساء · اضغط للتسبيح`)}

      <div class="modal-glass-panel adhkar-list">${e}</div>
    `}if(t===`app-options`){let e=Array.isArray(y)?y:[],t=Array.isArray(b)?b:[],r=String(n.appOptionsId||``),i=e.find(e=>e.id===r)||null;if(!i&&r.startsWith(`device:`)){let e=r.slice(7),n=t.find(t=>t.packageName===e);n&&(i={id:r,name:n.name,packageName:e,iconUrl:n.icon||``,category:`تطبيق مثبّت`,bg:`rgba(255, 255, 255, 0.08)`,color:`#f8fafc`})}if(!i)return`
        <h2 class="visually-hidden" id="modal-title">خيارات التطبيق</h2>
        <div class="app-ctx-menu">
          <div class="app-ctx-row" style="cursor:default;">لم يعد هذا التطبيق موجوداً في الشبكة.</div>
        </div>
      `;let a=Array.isArray(n.enabledAppIds)&&n.enabledAppIds.includes(i.id),o=!!i.packageName,s=String(i.id).startsWith(`custom-`),c=!!n.appOptionsMoveOpen,l=M(i.id),u=[`<button type="button" class="app-ctx-row focusable" role="menuitem" ${o?`data-modal-action="launch-device-app" data-package="${M(i.packageName)}" data-device-package="${M(i.packageName)}" data-app-name="${M(i.name)}"`:`data-modal-action="launch-app" data-app-id="${l}" data-app-name="${M(i.name)}"`}><span class="app-ctx-label">فتح</span><span class="app-ctx-icon">${ni(`play`)}</span></button>`,`<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="toggle-favorite-app" data-app-id="${l}"><span class="app-ctx-label">${a?`إزالة من المفضلة`:`إضافة إلى المفضلة`}</span><span class="app-ctx-icon">${ni(`star`)}</span></button>`];a&&(u.push(`<button type="button" class="app-ctx-row focusable ${c?`is-open`:``}" role="menuitem" data-modal-action="toggle-move-menu"><span class="app-ctx-label">نقل</span><span class="app-ctx-icon">${ni(`move`)}</span></button>`),c&&u.push(`<button type="button" class="app-ctx-row app-ctx-sub focusable" role="menuitem" data-modal-action="move-dock-app" data-app-id="${l}" data-dir="prev"><span class="app-ctx-label">تحريك لليمين</span><span class="app-ctx-icon">${ni(`arrowRight`)}</span></button>`,`<button type="button" class="app-ctx-row app-ctx-sub focusable" role="menuitem" data-modal-action="move-dock-app" data-app-id="${l}" data-dir="next"><span class="app-ctx-label">تحريك لليسار</span><span class="app-ctx-icon">${ni(`arrowLeft`)}</span></button>`));let d=Array.isArray(n.expAppHidden)&&n.expAppHidden.includes(i.id);return u.push(`<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="toggle-hide-app" data-app-id="${l}"><span class="app-ctx-label">${d?`إظهار التطبيق`:`إخفاء التطبيق`}</span><span class="app-ctx-icon">${ni(`eye`)}</span></button>`),u.push(`<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="app-info" data-app-id="${l}"><span class="app-ctx-label">معلومات التطبيق</span><span class="app-ctx-icon">${ni(`info`)}</span></button>`),(o||s)&&u.push(`<button type="button" class="app-ctx-row is-danger focusable" role="menuitem" data-modal-action="uninstall-app" data-app-id="${l}"><span class="app-ctx-label">إلغاء التثبيت</span><span class="app-ctx-icon">${ni(`trash`)}</span></button>`),u.push(`<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="open-dock-order"><span class="app-ctx-label">ترتيب المفضلة...</span><span class="app-ctx-icon">${ni(`sort`)}</span></button>`,`<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="reset-favorites"><span class="app-ctx-label">إعادة المفضلة الافتراضية</span><span class="app-ctx-icon">${ni(`reset`)}</span></button>`),`
      <h2 class="visually-hidden" id="modal-title">خيارات ${M(i.name)}</h2>
      <div class="app-ctx-menu" role="menu" aria-label="خيارات ${M(i.name)}">
        ${u.join(``)}
      </div>
    `}if(t===`apps`){let e=Array.isArray(b)?b:[],t=Array.isArray(y)?y:[],r=!!(window.AndroidTV&&typeof window.AndroidTV.getInstalledApps==`function`),i=Array.isArray(n.enabledAppIds)?n.enabledAppIds:[],a=`<span class="apps-fav-badge" title="في المفضلة" aria-hidden="true">★</span>`,o=n.experimentalMode===!0,s=new Set(Array.isArray(n.expAppHidden)?n.expAppHidden:[]),c=(o?e.filter(e=>!s.has(`device:${e.packageName}`)&&!s.has(e.packageName)):e).map(e=>{let t=`device:${e.packageName}`,r=i.includes(t),s=e.dominantColor||``,c=ti(e.packageName,e.banner||``),l=ti(`${e.packageName}:icon`,e.icon||``),u=!c,d=!c&&(!o||n.expShowAppNames!==!1),f=o?` apps-drawer-item--exp`:``,p=s||`#1e293b`,m=!!c,h=m?`style="background-image:url('${M(c)}');background-size:cover;background-repeat:no-repeat;background-position:center;background-color:${M(p)};"`:o&&u?`style="background:linear-gradient(135deg, ${M(s||`#38bdf8`)}, rgba(0,0,0,0.55));"`:`style="background:${M(p)};"`;return`
        <button
          type="button"
          class="apps-drawer-item is-device focusable ${r?`is-favorite`:``}${f} ${o&&u?`is-phone-app`:``}"
          ${h}
          data-modal-action="launch-device-app"
          data-device-package="${M(e.packageName)}"
          data-app-id="${M(t)}"
          data-app-name="${M(e.name)}"
        >
          ${r?a:``}
          ${m?``:l?o&&u?`<img class="apps-drawer-icon apps-drawer-icon--center" src="${M(l)}" alt="" loading="lazy" decoding="async" />`:`<img class="apps-drawer-icon apps-drawer-icon--fill" src="${M(l)}" alt="" loading="lazy" decoding="async" />`:`<span class="apps-drawer-icon apps-drawer-icon--fallback">${M((e.name||`?`).charAt(0))}</span>`}
          ${d?`<span class="apps-drawer-name">${M(e.name)}</span>`:``}
        </button>`}).join(``),l=(o?t.filter(e=>!s.has(e.id)):t).map(e=>{let t=i.includes(e.id),r=!o||n.expShowAppNames!==!1;return`
      <button
        type="button"
        class="apps-drawer-item focusable ${t?`is-favorite`:``}${o?` apps-drawer-item--exp`:``}"
        style="background:${e.bg};color:${e.color};"
        data-modal-action="launch-app"
        data-app-id="${M(e.id)}"
        data-app-name="${M(e.name)}"
      >
        ${t?a:``}
        ${e.iconUrl?`<img class="apps-drawer-icon" src="${M(e.iconUrl)}" alt="" loading="lazy" decoding="async" />`:ht(e.iconType)}
        ${r?`<span class="apps-drawer-name">${M(e.name)}</span>`:``}
      </button>`}).join(``),u=e.length>0,d=u?e.length:t.length,f=r&&!u?`<div class="apps-empty-state">لا توجد تطبيقات مثبتة — اضغط لإعادة المحاولة</div>`:``;return`
      ${N(u?`التطبيقات المثبّتة (${d})`:`كل التطبيقات (${d})`,-1,6,n.showNavHints!==!1)}
      <div class="modal-glass-panel apps-panel">
        <div class="apps-hint">اضغط OK للتشغيل · اضغط مطولاً على OK لخيارات التطبيق وإلغاء التثبيت</div>
        ${f||`<div class="apps-drawer-grid">${u?c:l}</div>`}
      </div>
    `}if(t===`mushaf`){let e=Number(n.activeSurahNum||1),t=re.find(t=>t.number===e)||re[0],r=ie.find(t=>t.number===e),i=te[e]||r||{number:t.number,name:`سورة ${t.name}`,type:`${t.revelation} · ${t.ayahCount} آية`,juz:t.juz,bismillah:t.number!==1&&t.number!==9,ayahs:[]},a=!!n.mushafFullscreen,o=n.mushafSidebarMode===`tafsir`,s=!!n.mushafSearchOpen,c=String(n.mushafSearchQuery||``).trim(),l=Number(n.mushafBookmarkAyah||1),u=Number(n.mushafBookmarkSurah||e),d=re.find(e=>e.number===u)||t,f=c?re.filter(e=>e.name.includes(c)||String(e.number)===c||e.revelation.includes(c)):re,p=n.mushafSelectedAyah!=null&&!Number.isNaN(Number(n.mushafSelectedAyah))?Number(n.mushafSelectedAyah):null,m=p&&Array.isArray(i.ayahs)?i.ayahs.find(e=>e.n===p):null,h=``;h=o?m?`
          <div class="mushaf-single-tafsir-card">
            <div class="mushaf-single-tafsir-header">
              <div style="display:flex;align-items:center;gap:6px;">
                <span class="mushaf-surah-num-badge" style="width:auto;padding:0 8px;border-radius:6px;font-size:12px;">آية ${m.n}</span>
                <span style="font-size:12.5px;color:var(--text-secondary);font-weight:700;">سورة ${M(t.name)}</span>
              </div>
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="mushaf-clear-single-tafsir"
                title="عرض التفسير كاملاً لجميع الآيات"
              >
                عرض كامل السورة
              </button>
            </div>
            <div class="mushaf-single-ayah-text">
              ${M(m.text)}
            </div>
            <div class="mushaf-single-tafsir-body">
              <div class="mushaf-tafsir-section-title">
                <span>📖</span>
                <span>التفسير الميسر:</span>
              </div>
              <p class="mushaf-single-tafsir-p">
                ${M(m.tafsir||`التفسير الميسر لهذه الآية الكريمة.`)}
              </p>
            </div>
            <div class="mushaf-single-tafsir-nav">
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="mushaf-prev-ayah"
                data-ayah-num="${m.n-1}"
                ${m.n<=1?`disabled`:``}
              >
                ▶ الآية السابقة (${m.n>1?m.n-1:`—`})
              </button>
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="mushaf-next-ayah"
                data-ayah-num="${m.n+1}"
                ${m.n>=(i.ayahs?.length||1)?`disabled`:``}
              >
                الآية التالية (${m.n<(i.ayahs?.length||1)?m.n+1:`—`}) ◀
              </button>
            </div>
          </div>
        `:Array.isArray(i.ayahs)&&i.ayahs.length>0?`
          <div style="padding:4px 8px 10px;font-size:12px;color:var(--text-muted);display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid rgba(255,255,255,0.06);margin-bottom:6px;">
            <span>تفسير سورة ${M(t.name)} كاملة (${i.ayahs.length} آية)</span>
            <span style="font-size:11px;">انقر على أي آية لعزل تفسيرها</span>
          </div>
          ${i.ayahs.map(e=>`
              <button
                type="button"
                class="mushaf-tafsir-item focusable ${l===e.n?`is-active`:``}"
                data-modal-action="mushaf-focus-verse"
                data-ayah-num="${e.n}"
              >
                <span class="mushaf-tafsir-ayah-tag">الآية ${e.n} · الجزء ${e.juz||t.juz}</span>
                <span class="mushaf-tafsir-text">${M(e.tafsir||`التفسير الميسر غير متوفر بدون اتصال لهذه السورة.`)}</span>
              </button>
            `).join(``)}
        `:`<div style="font-size:13.5px;color:var(--text-secondary);padding:12px;">جاري تحميل التفسير الميسر...</div>`:(f.length>0?f:re).map(t=>`
          <button
            type="button"
            class="mushaf-surah-btn focusable ${t.number===e?`is-active`:``}"
            data-modal-action="select-surah"
            data-surah-num="${t.number}"
          >
            <div style="display:flex;align-items:center;gap:10px;min-width:0;">
              <span class="mushaf-surah-num-badge">${t.number}</span>
              <span style="font-size:14.5px;font-weight:700;">سورة ${M(t.name)}</span>
            </div>
            <span style="font-size:11.5px;color:var(--text-muted);">${t.ayahCount} آية</span>
          </button>
        `).join(``);let g=c&&Array.isArray(i.ayahs)?i.ayahs.filter(e=>String(e.text||``).includes(c)):[],_=g.length>0?g:i.ayahs||[],v=_.length>0?_.map(e=>`<span class="mushaf-verse-span focusable ${p===e.n?`is-selected`:``}" tabindex="0" role="button" data-modal-action="mushaf-focus-verse" data-ayah-num="${e.n}" aria-label="الآية ${e.n}"><span class="mushaf-verse-text">${M(e.text)}</span> <button type="button" class="mushaf-ayah-num focusable ${l===e.n?`is-active`:``}" data-modal-action="mushaf-select-ayah" data-ayah-num="${e.n}" title="الآية ${e.n}">﴿${e.n}﴾</button></span>`).join(` `):`<div style="text-align:center;padding:36px 12px;font-size:16px;color:var(--text-secondary);">جاري تحميل آيات سورة ${M(t.name)} بالرسم العثماني والتفسير الميسر...</div>`,y=n.mushafReciterId||C[0].id,b=C.find(e=>e.id===y)||C[0],x=C.map(e=>`<option value="${e.id}" ${e.id===b.id?`selected`:``}>${M(e.name)} · ${M(e.style)}</option>`).join(``),ee=Number(le||0),S=Number(ue||0);return`
      <div class="mushaf-tv-shell ${a?`is-fullscreen`:``}">
        <aside class="mushaf-tv-sidebar" aria-label="${o?`التفسير الميسر`:`فهرس السور`}">
          <div class="mushaf-sidebar-header">
            <div class="mushaf-sidebar-title-row">
              <div class="mushaf-sidebar-title">${o?m?`تفسير الآية ${m.n}`:`التفسير الميسر`:`القرآن الكريم`}</div>
              <span style="font-size:12px;color:var(--text-muted);">${o?m?`سورة ${t.name}`:`${t.name}`:`114 سورة`}</span>
            </div>
            <button
              type="button"
              class="mushaf-resume-pill focusable"
              data-modal-action="mushaf-resume-bookmark"
            >
              <span>تابع: ${M(d.name)} · آية ${l}</span>
              <span>🔖</span>
            </button>
          </div>
          <div class="mushaf-sidebar-scroll">${h}</div>
        </aside>

        <section class="mushaf-tv-main">
          <div class="mushaf-top-controls">
            <div style="display:flex;flex-direction:column;gap:2px;">
              <div style="font-size:20px;font-weight:700;">سورة ${M(t.name)}</div>
              <div style="font-size:12.5px;color:var(--text-secondary);">
                حفص عن عاصم · ${t.revelation} · الجزء ${t.juz} · ${t.ayahCount} آية
              </div>
            </div>
            <div class="mushaf-top-btn-group">
              <button
                type="button"
                class="modal-tab-btn focusable ${s?`is-active`:``}"
                data-modal-action="mushaf-toggle-search"
              >بحث</button>
              <button
                type="button"
                class="modal-tab-btn focusable ${o?`is-active`:``}"
                data-modal-action="mushaf-toggle-tafsir"
              >${o?`قائمة السور`:`التفسير`}</button>
              <button
                type="button"
                class="modal-tab-btn focusable ${a?`is-active`:``}"
                data-modal-action="mushaf-toggle-fullscreen"
              >${a?`إلغاء ملء الشاشة`:`ملء الشاشة`}</button>
              <button type="button" class="modal-close-btn focusable" data-modal-action="close">إغلاق</button>
            </div>
          </div>

          ${s?`<div class="mushaf-search-bar">
                  <input
                    type="text"
                    id="mushaf-search-input"
                    class="settings-text-input focusable"
                    placeholder="ابحث باسم السورة أو كلمة من الآيات..."
                    value="${M(n.mushafSearchQuery||``)}"
                  />
                  ${c&&g.length>0?`<span class="settings-counter-pill">${g.length} آية مطابقة</span>`:``}
                </div>`:``}

          <div class="mushaf-page-panel">
            <div class="mushaf-page-frame">
              <div class="mushaf-surah-banner">
                <span class="mushaf-surah-banner-title">سورة ${M(t.name)}</span>
                <span class="mushaf-surah-banner-meta">الجزء ${t.juz} · ${t.revelation} · ${t.ayahCount} آية</span>
              </div>
              ${i.bismillah?`<div class="mushaf-bismillah">بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ</div>`:``}
              <div class="mushaf-verses-flow">${v}</div>
            </div>
          </div>
        </section>

        <footer class="mushaf-player-bar" aria-label="مشغل تلاوة المصحف">
          <div class="mushaf-player-reciter-wrap">
            <select id="mushaf-reciter-select" class="mushaf-reciter-select focusable" aria-label="اختر القارئ">
              ${x}
            </select>
          </div>
          <div class="mushaf-player-progress-wrap">
            <div class="mushaf-player-meta-row">
              <span>تلاوة: سورة ${M(t.name)} — ${M(b.name)} (${M(pe)})</span>
              <span id="mushaf-time-label" style="font-variant-numeric:tabular-nums;">
                ${ai(ee)} / ${S>0?ai(S):`--:--`}
              </span>
            </div>
            <input
              type="range"
              id="mushaf-progress-range"
              class="mushaf-progress-range focusable"
              min="0"
              max="${S>0?Math.ceil(S):100}"
              value="${Math.min(S>0?Math.ceil(S):100,Math.floor(ee))}"
              ${S<=0?`disabled`:``}
            />
          </div>
          <div class="mushaf-player-controls">
            <button
              type="button"
              class="mushaf-ctrl-btn focusable"
              data-modal-action="mushaf-prev-surah"
              ${e<=1?`disabled style="opacity:0.4;"`:``}
              title="السورة السابقة"
            >⏮ السابق</button>
            <button
              type="button"
              class="mushaf-ctrl-btn focusable ${ne?`is-active`:``}"
              data-modal-action="mushaf-toggle-play"
            >${ne?`⏸ إيقاف`:`▶ تشغيل`}</button>
            <button
              type="button"
              class="mushaf-ctrl-btn focusable"
              data-modal-action="mushaf-next-surah"
              ${e>=114?`disabled style="opacity:0.4;"`:``}
              title="السورة التالية"
            >التالي ⏭</button>
            <button
              type="button"
              class="mushaf-ctrl-btn focusable ${n.mushafAutoNext===!1?``:`is-active`}"
              data-modal-action="mushaf-toggle-autonext"
            >متابعة</button>
          </div>
        </footer>
      </div>
    `}if(t===`hadith`){let e=Array.isArray(_)&&_.length>0?_:[...g.filter(e=>e.hadith).map((e,t)=>({id:`live-h-${t}`,topic:`الحديث اليومي`,sourceGroup:`الموسوعة`,title:`حديث نبوي مختار`,hadith:e.hadith,source:e.hadithSource||`الموسوعة الحديثية`,narrator:``,sharh:e.hadithSharh||``,benefits:[]})),...ae],t=n.hadithTopicFilter||`الكل`,r=n.hadithSourceFilter||`الكل`,i=!!n.hadithFavoritesOnly,a=Array.isArray(n.favoriteHadithIds)?n.favoriteHadithIds:[],o=String(n.hadithSearchQuery||``).trim().toLowerCase(),s=e.filter(e=>!(t!==`الكل`&&e.topic!==t||r!==`الكل`&&e.sourceGroup!==r||i&&!a.includes(e.id)||o&&!`${e.title} ${e.hadith} ${e.source} ${e.sharh||``} ${e.topic}`.toLowerCase().includes(o))),c=s.find(e=>e.id===n.selectedHadithId)||s[0]||e[0],l=c?a.includes(c.id):!1,u=s.length>0?s.map(e=>`
              <button
                type="button"
                class="hadith-sidebar-card focusable ${c&&e.id===c.id?`is-selected`:``}"
                data-modal-action="hadith-select"
                data-hadith-id="${M(e.id)}"
              >
                <div class="hadith-card-snippet">${M(e.hadith)}</div>
                <div class="hadith-card-meta">
                  <span>${M(e.source)}</span>
                  <span>${a.includes(e.id)?`★ مفضلة`:M(e.topic)}</span>
                </div>
              </button>
            `).join(``):`<div style="font-size:13.5px;color:var(--text-secondary);padding:16px;text-align:center;">لا توجد أحاديث مطابقة للتصفية الحالية.</div>`,d=c?.benefits&&c.benefits.length>0?`<ul class="news-preview-bullets" style="margin-top:4px;">${c.benefits.map(e=>`<li>${M(e)}</li>`).join(``)}</ul>`:``;return`
      <div class="hadith-tv-shell">
        <aside class="hadith-tv-sidebar" aria-label="قائمة الأحاديث النبوية">
          <div style="font-size:20px;font-weight:700;">الأحاديث</div>
          <div class="hadith-filter-strip">
            <button
              type="button"
              class="hadith-filter-btn focusable ${t===`الكل`?``:`is-active`}"
              data-modal-action="hadith-cycle-topic"
              title="تبديل الموضوع: ${M(t)}"
            >الموضوع: ${M(t)}</button>
            <button
              type="button"
              class="hadith-filter-btn focusable ${r===`الكل`?``:`is-active`}"
              data-modal-action="hadith-cycle-source"
              title="تبديل المصدر: ${M(r)}"
            >المصدر: ${M(r)}</button>
            <button
              type="button"
              class="hadith-filter-btn focusable ${i?`is-active`:``}"
              data-modal-action="hadith-toggle-favorites-only"
            >المفضلة (${a.length})</button>
          </div>
          <div class="hadith-sidebar-count">${s.length} حديثاً</div>
          <div class="hadith-sidebar-list">${u}</div>
        </aside>

        <section class="hadith-tv-main">
          <div class="mushaf-top-controls">
            <div style="font-size:20px;font-weight:700;">الحديث الشريف · شرح وفوائد</div>
            <div class="mushaf-top-btn-group">
              <button
                type="button"
                class="modal-tab-btn focusable ${n.hadithSearchOpen?`is-active`:``}"
                data-modal-action="hadith-toggle-search"
              >بحث</button>
              <button
                type="button"
                class="modal-tab-btn focusable ${l?`is-active`:``}"
                data-modal-action="hadith-toggle-favorite"
                data-hadith-id="${M(c?.id||``)}"
              >${l?`★ في المفضلة`:`☆ أضف إلى المفضلة`}</button>
              <button type="button" class="modal-close-btn focusable" data-modal-action="close">إغلاق</button>
            </div>
          </div>

          ${n.hadithSearchOpen?`<div class="mushaf-search-bar">
                  <input
                    type="text"
                    id="hadith-search-input"
                    class="settings-text-input focusable"
                    placeholder="ابحث في متن الحديث أو الشرح أو المصدر..."
                    value="${M(n.hadithSearchQuery||``)}"
                  />
                </div>`:``}

          <div class="modal-glass-panel hadith-detail-panel">
            ${c?`
                <div class="hadith-topic-badge">${M(c.topic)} · ${M(c.title)}</div>
                <div class="hadith-detail-body">${M(c.hadith)}</div>
                <div class="hadith-detail-source">
                  ${M(c.source)}${c.narrator?` · ${M(c.narrator)}`:``}
                </div>
                ${c.sharh?`<div style="border-top:1px solid var(--row-divider);padding-top:14px;">
                        <div class="hadith-sharh-heading">الشرح</div>
                        <div class="sacred-modal-tafsir">${M(c.sharh)}</div>
                      </div>`:``}
                ${d}
              `:`<div style="font-size:15px;color:var(--text-secondary);">اختر حديثاً من القائمة لعرض نصه وشرحه.</div>`}
          </div>
        </section>
      </div>
    `}if(t===`radio`){let e=rt.find(e=>e.id===n.radioStationId)||w[0],t=Math.round((n.radioVolume??.8)*100);return`
      ${N(`الإذاعة المباشرة`)}
      <div class="modal-glass-panel" style="display:flex;flex-direction:column;gap:14px;">
        <div style="font-size:16px;font-weight:700;color:var(--accent-color);">${M(e.name)}</div>
        <div style="font-size:13.5px;color:var(--text-secondary);">الحالة: ${M(me)} · مستوى الصوت: ${t}%</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.radioPlaying?`is-active`:``}" data-modal-action="toggle-radio">
            ${n.radioPlaying?`إيقاف البث`:`تشغيل الإذاعة`}
          </button>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="open-radio-worship-settings">
            فتح إعدادات الإذاعة والعبادة الكاملة
          </button>
        </div>
      </div>
    `}if(t===`device-settings`){let e=Number(n.screenDim??0),t=Math.round((n.radioVolume??.8)*100);return`
      ${N(`نبذة عن الجهاز والنظام`)}
      <div class="device-settings-grid">
        <section class="device-section-card">
          <div class="sacred-modal-title">الشاشة والسطوع</div>
          <div class="modal-tabs-strip">
            <button type="button" class="modal-tab-btn focusable ${e===0?`is-active`:``}" data-modal-action="set-screen-dim" data-dim="0">سطوع كامل 100%</button>
            <button type="button" class="modal-tab-btn focusable ${e===.2?`is-active`:``}" data-modal-action="set-screen-dim" data-dim="0.2">مريح 80%</button>
            <button type="button" class="modal-tab-btn focusable ${e===.4?`is-active`:``}" data-modal-action="set-screen-dim" data-dim="0.4">ليلي 60%</button>
          </div>
          <div class="device-info-row">
            <span>دقة العرض</span>
            <span style="color:var(--accent-color);font-weight:700;">4K UHD · 60Hz HDR</span>
          </div>
        </section>

        <section class="device-section-card">
          <div class="sacred-modal-title">الصوت والوقت</div>
          <div class="device-info-row">
            <span>مستوى صوت الإذاعة (${t}%)</span>
            <div style="display:flex;gap:6px;">
              <button type="button" class="modal-tab-btn focusable" data-modal-action="radio-vol-down">-</button>
              <button type="button" class="modal-tab-btn focusable" data-modal-action="radio-vol-up">+</button>
            </div>
          </div>
          <div class="device-info-row">
            <span>تنسيق الساعة</span>
            <button type="button" class="modal-tab-btn focusable ${n.use24HourClock?`is-active`:``}" data-modal-action="toggle-clock-format">
              ${n.use24HourClock?`نظام 24 ساعة`:`نظام 12 ساعة (ص/م)`}
            </button>
          </div>
          <div class="device-info-row">
            <span>الخلفيات والساعة</span>
            <button type="button" class="modal-tab-btn focusable" data-modal-action="open-launcher-settings">إعدادات الواجهة</button>
          </div>
        </section>

        <section class="device-section-card">
          <div class="sacred-modal-title">الشبكة والاتصال</div>
          <div class="device-info-row">
            <span>شبكة Wi-Fi</span>
            <span style="color:#4ade80;font-weight:700;">wael · متصل</span>
          </div>
          <div class="device-info-row">
            <span>قوة الإشارة</span>
            <span>ممتازة · 5 GHz</span>
          </div>
          <div class="device-info-row">
            <span>مزامنة البيانات الحية</span>
            <button type="button" class="modal-tab-btn focusable" data-modal-action="refresh-live-data">تحديث فوري الآن</button>
          </div>
        </section>

        <section class="device-section-card">
          <div class="sacred-modal-title">إعدادات النظام الفعلية</div>
          <div class="device-info-row">
            <span>إعدادات التلفاز (الشاشة والصوت والشبكة)</span>
            <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="open-real-device-settings">فتح إعدادات الجهاز</button>
          </div>
          <div class="device-info-row">
            <span>أذونات التطبيق (الموقع)</span>
            <button type="button" class="modal-tab-btn focusable" data-modal-action="open-app-info-settings">معلومات التطبيق</button>
          </div>
          <div style="font-size:12px;color:var(--text-secondary);line-height:1.8;">
            خيارات تعيين الواجهة الأساسية وشاشة التوقف انتقلت إلى قسم «الأوضاع» في الإعدادات.
          </div>
        </section>

        <section class="device-section-card">
          <div class="sacred-modal-title">معلومات الجهاز</div>
          <div class="device-info-row">
            <span>اسم الجهاز</span>
            <span>غرفة المعيشة · Android TV</span>
          </div>
          <div class="device-info-row">
            <span>إصدار الواجهة</span>
            <span>مِحور TV · 2.4</span>
          </div>
          <div class="device-info-row">
            <span>السعة المتوفرة</span>
            <span>24.6 GB / 32 GB</span>
          </div>
        </section>
      </div>
    `}let gt=n.showNavHints!==!1;c[n.cityId]||c.jericho;let _t=Array.isArray(ge)&&ge.length>0?ge:s,en=_t[n.wallpaperIdx]||_t[0],k=Array.isArray(n.enabledTabs)?n.enabledTabs:a,tn=Array.isArray(n.enabledAppIds)?n.enabledAppIds:y.map(e=>e.id),nn={prayer:`مواقيت اليوم`,weather:`الطقس`,news:`الأخبار`,standings:`ترتيب الدوري`,matches:`مباريات فرقك`,sacred:`آية اليوم / حديث اليوم`,notes:`المذكرة والمهام`,birthdays:`أعياد الميلاد الخاصة`,islamicEvents:`المناسبات الدينية`,nationalEvents:`المناسبات الوطنية`,globalEvents:`المناسبات العالمية`,worldNews:`الأخبار العالمية`,localNews:`الأخبار المحلية`,techNews:`الأخبار التقنية`},rn=Array.isArray(n.tabOrder)?n.tabOrder:Object.keys(nn),an=[`prayer`,`weather`,`notes`,`birthdays`,`islamicEvents`,`nationalEvents`,`globalEvents`,`standings`,`matches`,`sacred`,`worldNews`,`localNews`,`techNews`,`news`],on={prayer:`مواقيت الصلاة والإقامة`,weather:`الطقس والتوقعات المفصلة`,notes:`المذكرة والمهام`,birthdays:`أعياد الميلاد الخاصة`,islamicEvents:`المناسبات الدينية`,nationalEvents:`المناسبات الوطنية`,globalEvents:`المناسبات العالمية`,standings:`ترتيب الدوري`,matches:`جدول المباريات`,sacred:`آية اليوم والحديث الشريف`,worldNews:`الأخبار العالمية`,localNews:`الأخبار المحلية`,techNews:`الأخبار التقنية`,news:`الأخبار العامة`},sn=Array.isArray(n.modalOrder)&&n.modalOrder.length>0?n.modalOrder:an,cn=Array.isArray(n.hiddenModalIds)?n.hiddenModalIds:[],ln=sn.filter(e=>!cn.includes(e)),un=Array.isArray(n.compactBarSlots)&&n.compactBarSlots.length===3?n.compactBarSlots:[{id:`slot-1`,type:`prayer`,visible:!0},{id:`slot-2`,type:`islamicEvents`,visible:!0},{id:`slot-3`,type:`match`,visible:!0}],dn=un.filter(e=>e.visible!==!1).length,fn=Number(n.tickerAlpha??.76),pn=Number(n.tickerScale??1),mn=n.tickerSections&&typeof n.tickerSections==`object`?Object.values(n.tickerSections).filter(Boolean).length:5,hn=[{id:`device`,label:`إعدادات الجهاز`,meta:`إعدادات التلفاز الفعلية · الشاشة · الصوت · الشبكة`,linkedArea:`إعدادات Android TV الأصلية + الأذونات + الواجهة الأساسية وشاشة التوقف`,jumpLabel:`فتح إعدادات التلفاز الآن`},{id:`modes`,label:`الأوضاع`,meta:`${n.ultraSmoothMode===!1?n.balancedSmoothMode===!0?`متوسط السلاسة: مُفعّل`:n.proMode===!0?`برو: مُفعّل`:n.customMode===!0?`مخصص: مُفعّل`:`الأوضاع: متوقف`:`السلاسة الفائقة: مُفعّل`}${n.balancedPackMode===!0?` · المتوازنة: مُفعّلة`:n.safePackMode===!0?` · الآمنة: مُفعّلة`:``}${n.perfPackMode===!0?` · الأداء: مُفعّلة`:``}${n.simpleListMode===!0?` · قائمة بسيطه`:` · قائمة برو (أصلية)`}`,linkedArea:`الأوضاع (السلاسة الفائقة · الأداء · الحركات)`,jumpLabel:`الانتقال إلى الأوضاع`},{id:`location`,label:`الموقع`,meta:`${O.cityName} · ${O.countryName}`,linkedArea:`مواقيت الصلاة + الوقت والتاريخ + الطقس + الأخبار المحلية + المناسبات الوطنية`,jumpLabel:`تحديد الموقع في الواجهة`},{id:`appearance`,label:`الخلفيات والساعة`,meta:en.name,linkedArea:`الخلفية الكاملة + الساعة الرقمية + ألوان الإعدادات والواجهة`,jumpLabel:`معاينة الخلفية والساعة`},{id:`topbar`,label:`الشريط العلوي`,meta:`${Math.round((n.topbarScale??1)*100)}% · ${n.topbarCircularMode?`دائري`:`قياسي`}`,linkedArea:`الشريط العلوي (الإعدادات · التطبيقات · الأدوات · الشبكة · الطقس)`,jumpLabel:`تحديد الشريط العلوي`},{id:`card`,label:`البطاقة والتبويبات`,meta:`${k.length} / ${rn.length} تبويب`,linkedArea:`بطاقة المعلومات الرئيسية يمين الشاشة`,jumpLabel:`الانتقال إلى البطاقة`},{id:`modals`,label:`نوافذ التوسعة`,meta:`${ln.length} / ${sn.length} نافذة · ${n.modalAutoRotate===!1?`ثابت`:`تقليب ${Number(n.modalRotateSeconds||12)}ث`}`,linkedArea:`النوافذ التفصيلية المنبثقة فوق الخلفية`,jumpLabel:`فتح نافذة البطاقة الحالية`},{id:`dock`,label:`شريط التطبيقات المفضلة`,meta:n.showAppDock===!1?`مخفي`:`${tn.length} مفضلة · ${Math.round(Number(n.dockScale??1)*100)}%`,linkedArea:`شريط التطبيقات السريع أسفل الوسط`,jumpLabel:`الانتقال إلى التطبيقات`},{id:`infobar`,label:`شريط المعلومات`,meta:n.showCompactBar===!1?`مخفي`:`${dn} / 3 عناصر`,linkedArea:`شريط المعلومات المختصر فوق الشريط المتحرك`,jumpLabel:`تحديد شريط المعلومات`},{id:`ticker`,label:`الشريط المتحرك`,meta:`${n.tickerNoBlur?`شفاف كامل`:`${Math.round(fn*100)}%`} · ${Math.round(pn*100)}% · ${mn} أقسام`,linkedArea:`الشريط المتحرك أسفل الشاشة (الأسعار والفوركس والأخبار)`,jumpLabel:`تحديد الشريط المتحرك`},{id:`fonts`,label:`الخطوط`,meta:`${oe.find(e=>e.id===(n.fontUi||`tajawal`))?.label.split(` `)[0]||`تجوال`} · ${Math.round(Number(n.fontScale??1)*100)}%`,linkedArea:`خط الواجهة + خط الآيات والأحاديث + خط الساعة`,jumpLabel:`معاينة الخطوط في الواجهة`},{id:`radioWorship`,label:`الإذاعة والعبادة`,meta:`${n.radioPlaying?`يبث الآن`:`إذاعة متوقفة`} · ${n.adhanScope===`off`||n.adhanEnabled===!1?`الأذان متوقف`:`الأذان مفعّل`}`,linkedArea:`الزر العلوي للإذاعة + شاشة التوقف + تنبيهات الأذان والمواقيت`,jumpLabel:`تحديد زر الإذاعة العلوي`},{id:`notifications`,label:`الإشعارات`,meta:n.notificationsEnabled===!1?`ملغاة`:`${[n.notifTasks,n.notifBirthdays,n.notifNational,n.notifGlobal,n.notifIslamic].filter(e=>e!==!1).length} فئات · قبل ${Number(n.notifLeadDays??1)} يوم ${Number(n.notifLeadHours??0)} س`,linkedArea:`التذكيرات والمهام + أعياد الميلاد + المناسبات الوطنية والعالمية والدينية + شريط التنبيهات العلوي`,jumpLabel:`معاينة شريط التنبيهات`},{id:`screensaver`,label:`شاشة التوقف`,meta:`${n.screensaverEnabled===!1?`متوقفة`:`${n.screensaverTimeout||5} د`} · ${n.screensaverClockStyle===`analog-simple`?`عقارب بسيطة`:n.screensaverClockStyle===`analog-classic`?`عقارب كلاسيكية`:`رقمية`} · ${n.screensaverOledProtection?`حماية OLED`:`عادي`}`,linkedArea:`شاشة التوقف المحيطية + حماية شاشات OLED من التطبيع + إيقاف الشاشة التلقائي`,jumpLabel:`معاينة شاشة التوقف الآن`},{id:`setup`,label:`الإعداد الكامل`,meta:`الإعداد الكامل عبر ADB المحلي · شاشة التوقف · الواجهة الأساسية · التراجع`,linkedArea:`إعدادات التلفاز الفعلية · الواجهة الأساسية · شاشة التوقف`,jumpLabel:`فتح الإعداد`},{id:`backup`,label:`النسخ الاحتياطي والفحص`,meta:`نسخة احتياطية · استعادة · إعادة ضبط · فحص داخلي`,linkedArea:`النسخ الاحتياطي والفحص`,jumpLabel:`فتح النسخ الاحتياطي`}],gn=Math.max(0,Math.min(hn.length-1,Number(n.settingsSectionIdx||0)));hn[gn]?.id===`device`&&(gn=Math.min(hn.length-1,gn+1));let A=hn[gn],_n=hn.map((e,t)=>`
      <button
        type="button"
        class="settings-nav-item focusable ${t===gn?`is-active`:``}"
        data-modal-action="${e.id===`device`?`open-real-device-settings`:`select-settings-section`}"
        ${e.id===`device`?``:`data-idx="${t}"`}
      >
        <span class="settings-nav-label">${e.label}</span>
        <span class="settings-nav-meta">${M(e.meta)}</span>
      </button>
    `).join(``)+`
      <button
        type="button"
        class="settings-nav-item focusable"
        data-modal-action="onboarding-open-wizard"
      >
        <span class="settings-nav-label">✨ معالج الترحيب ${n.onboardingDone===!1?`(لم يكتمل)`:`(إعادة)`}</span>
      </button>
    `,er={device:`📺`,modes:`⚡`,location:`📍`,appearance:`🎨`,topbar:`📊`,card:`🗂️`,modals:`🪟`,dock:`📌`,infobar:`ℹ️`,ticker:`📰`,fonts:`🔤`,radioWorship:`📻`,notifications:`🔔`,screensaver:`💤`,setup:`🛠️`,backup:`💾`},j=``;if(A.id===`modes`)j=`
      <div class="settings-group-block">
        <div class="settings-group-title">أصوات الواجهة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.uiSoundsEnabled===!1?``:`is-active`}" data-modal-action="toggle-ui-sounds">الصوت: ${n.uiSoundsEnabled===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.uiSoundsMenu===!1?``:`is-active`}" data-modal-action="toggle-ui-sounds-menu">قائمة: ${n.uiSoundsMenu===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.uiSoundsTopbar===!1?``:`is-active`}" data-modal-action="toggle-ui-sounds-topbar">علوي: ${n.uiSoundsTopbar===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.uiSoundsApps===!1?``:`is-active`}" data-modal-action="toggle-ui-sounds-apps">تطبيقات: ${n.uiSoundsApps===!1?`متوقف`:`مُفعّل`}</button>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">الوضع الخفيف (يدوي بالكامل)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;margin-bottom:8px;">
          لا يشتغل وحده أبداً. لا كشف تلقائي، لا تشغيل تلقائي. اختره بحرية، وأوقفه من هنا في أي وقت.
          الحزم الخمس (الآمنة، المتوازنة، الأداء، السلاسة الفائقة، برو) كلها اختيارية ومستقلة.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.safePackMode===!0?`is-active`:``}" data-modal-action="toggle-light-mode">
            الوضع الخفيف: ${n.safePackMode===!0?`مُفعّل`:`متوقف`}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="clear-smart-favorites">
            مسح ما تعلّمت المفضلة الذكية
          </button>
        </div>
      </div>

              <div class="settings-group-block">
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${n.ultraSmoothMode===!1?``:`is-active`}"
            data-modal-action="toggle-ultra-smooth"
          >
            وضع السلاسة الفائقة (Ultra Smooth): ${n.ultraSmoothMode===!1?`متوقف`:`مُفعّل`}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${n.experimentalMode===!0?`is-active`:``}"
            data-modal-action="toggle-experimental-mode"
            style="background:linear-gradient(135deg,#7c3aed,#ec4899);color:#fff;"
          >
            الوضع التجريبي (Experimental): ${n.experimentalMode===!0?`مُفعّل`:`متوقف`}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${n.proMode===!0?`is-active`:``}"
            data-modal-action="toggle-pro-mode"
          >
            وضع برو (Pro Mode): ${n.proMode===!0?`مُفعّل`:`متوقف`}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${n.customMode===!0?`is-active`:``}"
            data-modal-action="toggle-custom-mode"
          >
            الوضع المخصص (Custom Mode): ${n.customMode===!0?`مُفعّل`:`متوقف`}
          </button>
        </div>
        ${n.customMode===!0?`
        <div class="modal-tabs-strip" style="margin-top:8px;flex-wrap:wrap;">
          <button type="button" class="modal-tab-btn focusable ${n.customShadows===!1?``:`is-active`}" data-modal-action="toggle-custom-shadows">الظلال: ${n.customShadows===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.customGlow===!1?``:`is-active`}" data-modal-action="toggle-custom-glow">التوهج: ${n.customGlow===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.customBlur===!1?``:`is-active`}" data-modal-action="toggle-custom-blur">التمويه: ${n.customBlur===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.customMotion===!1?``:`is-active`}" data-modal-action="toggle-custom-motion">الحركات: ${n.customMotion===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.customTickerFast===!0?`is-active`:``}" data-modal-action="toggle-custom-ticker-fast">تمرير سريع: ${n.customTickerFast===!0?`مُفعّل`:`متوقف`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.customPerf===!1?``:`is-active`}" data-modal-action="toggle-custom-perf">تحسينات الأداء: ${n.customPerf===!1?`متوقف`:`مُفعّل`}</button>
        </div>`:``}
      </div>
      <div class="settings-group-block" style="margin-top:6px;">
        <div class="settings-group-title">معمل الأداء (قياس)</div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${n.perfLabMode===!0?`is-active`:``}"
            data-modal-action="toggle-perf-lab"
            style="background:linear-gradient(135deg,#0e7490,#22d3ee);color:#fff;"
          >
            معمل الأداء: ${n.perfLabMode===!0?`مُفعّل`:`متوقف`}
          </button>
          ${n.perfLabMode===!0?`
          <button type="button" class="modal-tab-btn focusable ${n.perfLabHud===!1?``:`is-active`}" data-modal-action="toggle-perf-lab-hud">العدّاد: ${n.perfLabHud===!1?`مخفي`:`ظاهر`}</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="reset-perf-lab" style="background:linear-gradient(135deg,#7f1d1d,#dc2626);color:#fff;">إرجاع كل شيء</button>`:``}
        </div>
        ${n.perfLabMode===!0?`
        <div class="settings-group-title" style="margin-top:6px;">كل التأثيرات تعمل الآن. أطفئ واحداً في كل مرة، وقارن رقم «أسوأ إطار».</div>
        <div class="modal-tabs-strip" style="margin-top:8px;flex-wrap:wrap;">
          <button type="button" class="modal-tab-btn focusable ${n.labNoBlur===!0?`is-active`:``}" data-modal-action="toggle-lab-blur">قطع التمويه: ${n.labNoBlur===!0?`مقطوع`:`يعمل`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.labNoShadow===!0?`is-active`:``}" data-modal-action="toggle-lab-shadow">قطع الظلال: ${n.labNoShadow===!0?`مقطوع`:`يعمل`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.labNoFocusShadowAnim===!0?`is-active`:``}" data-modal-action="toggle-lab-focus-shadow-anim">تحريك ظل التركيز: ${n.labNoFocusShadowAnim===!0?`متوقف`:`يعمل`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.labNoFilter===!0?`is-active`:``}" data-modal-action="toggle-lab-filter">الفلاتر (drop-shadow): ${n.labNoFilter===!0?`مقطوعة`:`تعمل`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.labNoMotion===!0?`is-active`:``}" data-modal-action="toggle-lab-motion">الحركات (transitions): ${n.labNoMotion===!0?`مقطوعة`:`تعمل`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.labNoAnim===!0?`is-active`:``}" data-modal-action="toggle-lab-anim">الشريط والوهج (animations): ${n.labNoAnim===!0?`مقطوعة`:`تعمل`}</button>
        </div>`:``}
      </div>
      <div class="settings-group-block" style="margin-top:6px;">
        <div class="settings-group-title">القائمة</div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${n.gridListMode===!0?`is-active`:``}"
            data-modal-action="toggle-grid-list"
            style="background:linear-gradient(135deg,#7c3aed,#a855f7);color:#fff;"
          >
            قائمة شبكة (مثل النظام): ${n.gridListMode===!0?`مُفعّلة`:`متوقفة`}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${n.simpleListMode===!0?`is-active`:``}"
            data-modal-action="toggle-simple-list"
            style="background:linear-gradient(135deg,#2563eb,#3b82f6);color:#fff;"
          >
            قائمة بسيطه (Simple List): ${n.simpleListMode===!0?`مُفعّلة`:`متوقفة`}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${n.proListMode===!0?`is-active`:``}"
            data-modal-action="toggle-pro-list"
          >
            قائمة برو (Pro List - أصلية): ${n.proListMode===!0?`مُفعّلة`:`متوقفة`}
          </button>
        </div>
      </div>
    `;else if(A.id===`location`){let e=n.draftCountryCode||O.countryCode||`PS`,t=D(e),a=E.map(t=>`<option value="${t.code}" ${t.code===e?`selected`:``}>${M(t.name)} (${t.cities.length} مدينة)</option>`).join(``),o=t.cities.map(e=>`<option value="${e.id}" ${e.id===O.cityId?`selected`:``}>${M(e.name)}</option>`).join(``),s=O.source===`gps`?`تحديد دقيق من الجهاز (GPS)`:O.source===`search`?`بحث يدوي`:`قائمة الدول والمدن`,c=typeof O.accuracyMeters==`number`&&O.accuracyMeters>0?` · الدقة ±${Math.round(O.accuracyMeters)} م`:``,l=Array.isArray(n.locationSearchResults)?n.locationSearchResults:[],u=n.locationSearching?`<div style="font-size:13px;color:var(--accent-color);padding:6px 2px;">جاري البحث عن الموقع...</div>`:l.length>0?`<div class="settings-location-results">
            ${l.map((e,t)=>`
                <div class="settings-reorder-row">
                  <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                    <span style="font-size:14px;font-weight:700;">${M(e.cityName)} — ${M(e.countryName)}</span>
                    <span style="font-size:12px;color:var(--text-muted);">${M(e.admin1||e.timeZone||``)} (${Number(e.lat).toFixed(2)}, ${Number(e.lon).toFixed(2)})</span>
                  </div>
                  <button type="button" class="settings-mini-btn is-active focusable" data-modal-action="select-searched-location" data-result-idx="${t}">
                    اعتماد الموقع
                  </button>
                </div>
              `).join(``)}
          </div>`:n.locationSearchQuery&&n.locationSearchDone?`<div style="font-size:13px;color:var(--text-muted);padding:4px 2px;">لم يتم العثور على نتائج مطابقة — جرّب كتابة اسم المدينة بالعربية أو الإنجليزية.</div>`:``;j=`
      <div class="settings-group-block">
        <div class="settings-location-summary">
          <div style="display:flex;flex-direction:column;gap:4px;">
            <div style="font-size:16px;font-weight:700;color:var(--accent-color);">
              ${M(O.cityName)} · ${M(O.countryName)}
            </div>
            <div class="settings-location-meta-row">
              <span>المصدر: ${s}${c}</span>
              <span>الإحداثيات: ${Number(O.lat).toFixed(4)}, ${Number(O.lon).toFixed(4)}</span>
              <span>المنطقة الزمنية: ${M(O.timeZone||``)}</span>
            </div>
            <div class="settings-location-meta-row">
              <span>الوقت المحلي الآن: <strong style="color:var(--text-primary);">${M(et)}</strong></span>
              <span>الطقس: ${r.weather.currentTemp}° (${r.weather.condition})</span>
              <span>الصلاة القادمة: ${i.prayer.name} (${i.prayer.adhan})</span>
            </div>
          </div>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="refresh-live-data">
            تحديث البيانات الآن
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">1. اختيار البلد العربي ثم المدينة (خطوتان متسلسلتان)</div>
        <div class="settings-location-grid">
          <label class="settings-location-field">
            <span class="settings-location-field-label">الخطوة الأولى: اختر الدولة العربية</span>
            <select id="location-country-select" class="settings-select-input focusable">
              ${a}
            </select>
          </label>
          <label class="settings-location-field">
            <span class="settings-location-field-label">الخطوة الثانية: اختر المدينة (${t.cities.length} مدينة)</span>
            <select id="location-city-select" class="settings-select-input focusable">
              ${o}
            </select>
          </label>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">2. تحديد الموقع الحالي بدقة عالية عبر الجهاز</div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable is-active"
            data-modal-action="detect-device-location"
            ${n.locationDetecting?`disabled`:``}
          >
            ${n.locationDetecting?`جاري تحديد الموقع بدقة (GPS)...`:`تحديد الموقع الحالي بدقة عبر الجهاز (GPS)`}
          </button>
        </div>
        <div class="modal-tabs-strip" style="margin-top:8px;flex-wrap:wrap;">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="open-app-info-settings">
            معلومات التطبيق (تفعيل إذن الموقع يدوياً)
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="open-location-source-settings">
            خدمات الموقع في النظام
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">3. البحث اليدوي عن الموقع (أي مدينة أو قرية)</div>
        <div class="settings-inline-form">
          <input
            type="text"
            id="location-search-input"
            class="settings-text-input focusable"
            placeholder="اكتب اسم المدينة أو القرية (مثال: نابلس، القدس، دبي، الرياض)..."
            value="${M(n.locationSearchQuery||``)}"
          />
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="search-location">
            بحث عن الموقع
          </button>
        </div>
        ${u}
      </div>
    `}else if(A.id===`appearance`){let e=_t.map((e,t)=>`
      <button
        type="button"
        class="wallpaper-thumb-btn focusable ${t===n.wallpaperIdx?`is-active`:``}"
        data-modal-action="set-wallpaper"
        data-idx="${t}"
      >
        <img src="${M(e.url)}" alt="${M(e.name)}" class="wallpaper-thumb-img" referrerpolicy="no-referrer" loading="lazy" onerror="var b=this.closest('button');if(b)b.style.display='none';" />
        <span style="font-size:13.5px;font-weight:700;">${M(e.name)}</span>
        <span style="font-size:11.5px;color:var(--text-muted);">${M(e.location||e.source||``)}</span>
      </button>
    `).join(``),t=Number(n.screenDim??0),r=Number(n.wallpaperRotateMinutes??5),i=n.themeColorMode===`custom`?`custom`:`adaptive`,a=n.customColorHex||`#38bdf8`,o=n.clockNumerals===`ar`?`ar`:`en`,c=n.clockStyle||`classic`;j=`
      <div class="settings-group-block">
        <div class="settings-group-title">الأداء والسلاسة (موصى به للتلفاز)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;">
          وضع سلاسة TV يوقف الضبابية الخلفية والظلال الثقيلة في الشريط العلوي والبطاقة والشريط المتحرك
          ليبقى التنقل سريعاً بلا تعليق، مع الحفاظ الكامل على الألوان والدرجات والشفافية.
        </div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${n.tvSmoothMode===!1?``:`is-active`}"
            data-modal-action="toggle-tv-smooth"
          >
            وضع سلاسة TV: ${n.tvSmoothMode===!1?`متوقف`:`مُفعّل`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">مصادر اختيار الخلفية (من الجهاز أو مواقع الإنترنت · صور 4K نقية ومفحوصة)</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="pick-wallpaper-file">
            اختيار صورة من الجهاز
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="pick-wallpaper-folder">
            اختيار مجلد صور كامل
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-reddit" ${T?`disabled`:``}>
            جلب من Reddit
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-bing" ${T?`disabled`:``}>
            جلب من Bing 4K
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-wiki" ${T?`disabled`:``}>
            جلب من ويكيبيديا
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-unsplash" ${T?`disabled`:``}>
            جلب من Wallhaven 4K
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-nasa" ${T?`disabled`:``}>
            جلب من NASA الفضاء
          </button>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="fetch-wp-all" ${T?`disabled`:``}>
            ${T?`جاري الفحص والجلب...`:`جلب من جميع المواقع معاً`}
          </button>
          ${_t.length>s.length?`<button type="button" class="modal-tab-btn focusable" data-modal-action="reset-wallpapers">استعادة الافتراضية</button>`:``}
        </div>
        <div class="wallpaper-picker-grid">${e}</div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">التقليب التلقائي للخلفيات (بالدقائق) وسطوع الشاشة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${r===0?`is-active`:``}" data-modal-action="set-wallpaper-rotate-min" data-min="0">
            بدون تقليب (ثابت)
          </button>
          ${[1,3,5,10,15,30].map(e=>`
              <button type="button" class="modal-tab-btn focusable ${r===e?`is-active`:``}" data-modal-action="set-wallpaper-rotate-min" data-min="${e}">
                كل ${e===1?`دقيقة`:e===10?`10 دقائق`:`${e} د`}
              </button>
            `).join(``)}
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${t===0?`is-active`:``}" data-modal-action="set-screen-dim" data-dim="0">
            سطوع 100%
          </button>
          <button type="button" class="modal-tab-btn focusable ${t===.2?`is-active`:``}" data-modal-action="set-screen-dim" data-dim="0.2">
            مريح 80%
          </button>
          <button type="button" class="modal-tab-btn focusable ${t===.4?`is-active`:``}" data-modal-action="set-screen-dim" data-dim="0.4">
            ليلي 60%
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">ألوان قائمة الإعدادات والواجهة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${i===`adaptive`?`is-active`:``}" data-modal-action="set-theme-color-mode" data-mode="adaptive">
            تكيّفية تلقائياً من الخلفية
          </button>
          <button type="button" class="modal-tab-btn focusable ${i===`custom`?`is-active`:``}" data-modal-action="set-theme-color-mode" data-mode="custom">
            لون محدد يدوياً
          </button>
        </div>
        ${i===`custom`?`<div class="settings-color-row">
                ${[{hex:`#38bdf8`,name:`سماوي`},{hex:`#fbbf24`,name:`ذهبي`},{hex:`#34d399`,name:`زمردي`},{hex:`#a78bfa`,name:`بنفسجي`},{hex:`#fb7185`,name:`وردي ياقوتي`},{hex:`#f97316`,name:`برتقالي`},{hex:`#e2e8f0`,name:`فضي`}].map(e=>`
                    <button
                      type="button"
                      class="settings-color-swatch focusable ${a.toLowerCase()===e.hex?`is-active`:``}"
                      style="background:${e.hex};"
                      title="${e.name}"
                      aria-label="اختيار لون ${e.name}"
                      data-modal-action="set-theme-color"
                      data-color-hex="${e.hex}"
                    ></button>
                  `).join(``)}
                <label class="settings-color-picker-wrap">
                  <span>لون مخصص:</span>
                  <input type="color" id="custom-theme-color-picker" class="settings-color-input" value="${M(a)}" />
                </label>
              </div>`:`<div style="font-size:12.5px;color:var(--text-secondary);">تُستخرج الألوان تلقائياً من الخلفية الحالية وتنعكس على قائمة الإعدادات والبطاقات.</div>`}
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">أشكال عرض الساعة ولغة الأرقام (عربي / إنجليزي)</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${o===`en`?`is-active`:``}" data-modal-action="set-clock-numerals" data-numerals="en">
            أرقام إنجليزية (12:45)
          </button>
          <button type="button" class="modal-tab-btn focusable ${o===`ar`?`is-active`:``}" data-modal-action="set-clock-numerals" data-numerals="ar">
            أرقام عربية (١٢:٤٥)
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.use24HourClock?`is-active`:``}" data-modal-action="toggle-clock-format">
            ${n.use24HourClock?`نظام 24 ساعة`:`نظام 12 ساعة (ص/م)`}
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${c===`classic`?`is-active`:``}" data-modal-action="set-clock-style" data-style="classic">
            كلاسيكية أنيقة
          </button>
          <button type="button" class="modal-tab-btn focusable ${c===`arabic-thin`?`is-active`:``}" data-modal-action="set-clock-style" data-style="arabic-thin">
            عربي رفيع أنيق
          </button>
          <button type="button" class="modal-tab-btn focusable ${c===`digital-bold`?`is-active`:``}" data-modal-action="set-clock-style" data-style="digital-bold">
            رقمي عريض عصري
          </button>
          <button type="button" class="modal-tab-btn focusable ${c===`classic-balanced`?`is-active`:``}" data-modal-action="set-clock-style" data-style="classic-balanced">
            كلاسيكي متوازن
          </button>
          <button type="button" class="modal-tab-btn focusable ${c===`ruqaa`?`is-active`:``}" data-modal-action="set-clock-style" data-style="ruqaa">
            خط الرقعة المزخرف
          </button>
          <button type="button" class="modal-tab-btn focusable ${c===`kufi`?`is-active`:``}" data-modal-action="set-clock-style" data-style="kufi">
            كوفي ريم الحديث
          </button>
          <button type="button" class="modal-tab-btn focusable ${c===`amiri`?`is-active`:``}" data-modal-action="set-clock-style" data-style="amiri">
            أميري نسخي فاخر
          </button>
          <button type="button" class="modal-tab-btn focusable ${c===`diwani`?`is-active`:``}" data-modal-action="set-clock-style" data-style="diwani">
            ثلث / ديواني مزخرف
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.clockAdaptiveColor?`is-active`:``}" data-modal-action="toggle-clock-adaptive-color">
            🎨 تلوين الساعة باللون التكيفي
          </button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;margin-bottom:6px;">اتجاه تدرج لون الساعة:</div>
        <div class="modal-tabs-strip">
          ${[{id:`to-left`,label:`من اليمين لليسار`},{id:`to-right`,label:`من اليسار لليمين`},{id:`to-top`,label:`من الأسفل للأعلى`},{id:`to-bottom`,label:`من الأعلى للأسفل`}].map(e=>`
            <button type="button" class="modal-tab-btn focusable ${n.clockGradientDirection===e.id?`is-active`:``}" data-modal-action="set-clock-gradient-direction" data-dir="${e.id}">
              ${e.label}
            </button>
          `).join(``)}
        </div>
      </div>
    `}else if(A.id===`topbar`){let e=Math.round((n.topbarAlpha??.62)*100),t=Math.round((n.topbarScale??1)*100),r=Array.isArray(n.hiddenTopIds)?n.hiddenTopIds:[],i=Array.isArray(n.topBarOrder)?n.topBarOrder:[`settings`,`apps`,`tools`,`wifi`],a=Array.isArray(n.toolsOrder)?n.toolsOrder:[`mushaf`,`hadith`,`radio`,`device`],o={settings:`الإعدادات`,apps:`التطبيقات`,tools:`الأدوات`,wifi:`شارة الشبكة (Wi-Fi)`,weather:`شارة الطقس العلوية`,mushaf:`أداة: المصحف`,hadith:`أداة: الحديث الشريف`,radio:`أداة: إذاعة`,device:`أداة: نبذة عن الجهاز`},s=(e,t,n,i)=>{let a=!r.includes(e),s=t!==`weather`,c=e===`settings`;return`
        <div class="settings-reorder-row">
          <span style="font-size:14px;font-weight:600;">${o[e]||e}</span>
          <div class="settings-reorder-controls">
            ${s?`
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="move-top-item"
                data-group="${t}"
                data-btn-id="${e}"
                data-dir="prev"
                ${n===0?`disabled style="opacity:0.4;"`:``}
              >يمين ►</button>
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="move-top-item"
                data-group="${t}"
                data-btn-id="${e}"
                data-dir="next"
                ${n===i-1?`disabled style="opacity:0.4;"`:``}
              >◄ يسار</button>
            `:``}
            ${c?`<span class="settings-mini-btn is-active" style="opacity:0.85;">أساسي (ظاهر)</span>`:`<button
                    type="button"
                    class="settings-mini-btn focusable ${a?`is-active`:``}"
                    data-modal-action="toggle-top-visibility"
                    data-btn-id="${e}"
                  >${a?`ظاهر`:`مخفي`}</button>`}
          </div>
        </div>
      `};j=`
      <div class="settings-group-block">
        <div class="settings-group-title">الشفافية والحجم الآمن لأزرار الشريط (${e}% عتامة · ${t}% حجم)</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="topbar-alpha-down">
            شفافية أعلى (-)
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="topbar-alpha-up">
            عتامة أعلى (+)
          </button>
          <button type="button" class="modal-tab-btn focusable ${e<=30?`is-active`:``}" data-modal-action="topbar-alpha-set" data-alpha="0.25">
            زجاجي 25%
          </button>
          <button type="button" class="modal-tab-btn focusable ${e>45&&e<=70?`is-active`:``}" data-modal-action="topbar-alpha-set" data-alpha="0.62">
            قياسي 62%
          </button>
          <button type="button" class="modal-tab-btn focusable ${e>=80?`is-active`:``}" data-modal-action="topbar-alpha-set" data-alpha="0.85">
            واضح 85%
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="topbar-scale-down">
            تصغير الحجم (-)
          </button>
          <button type="button" class="modal-tab-btn focusable ${t===100?`is-active`:``}" data-modal-action="topbar-scale-reset">
            الحجم الطبيعي (100%)
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="topbar-scale-up">
            تكبير الحجم (+) · حد أقصى 115%
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">الشكل الدائري، حالة الأدوات، وتبديل الجهة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.topbarCircularMode?`is-active`:``}" data-modal-action="toggle-topbar-circular">
            أزرار دائرية (تتسع عند التمرير): ${n.topbarCircularMode?`مُفعّل`:`متوقف`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.toolsPinnedOpen?`is-active`:``}" data-modal-action="toggle-tools-pinned">
            أزرار الأدوات: ${n.toolsPinnedOpen?`منبثقة دائماً`:`مُجمّعة في الأدوات`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.topbarSwappedSides?`is-active`:``}" data-modal-action="toggle-topbar-swap-sides">
            تبديل الجهتين (يمين ↔ يسار): ${n.topbarSwappedSides?`مُبدّل`:`قياسي`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.use24HourClock?`is-active`:``}" data-modal-action="toggle-clock-format">
            الساعة: ${n.use24HourClock?`24 ساعة`:`12 ساعة`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">ترتيب الأزرار وإظهارها أو إخفاؤها بشكل منفرد</div>
        <div class="settings-reorder-list">
          ${i.map((e,t)=>s(e,`top`,t,i.length)).join(``)}
          ${s(`weather`,`weather`,0,1)}
          ${a.map((e,t)=>s(e,`tool`,t,a.length)).join(``)}
        </div>
      </div>
    `}else if(A.id===`card`){let e=Number(n.cardRotateSeconds||10),t=Math.round((n.cardScale??1)*100),r=Math.round((n.cardAlpha??.78)*100),i=Math.round((n.cardGlow??.6)*100),a=Math.round((n.cardLight??1)*100),o=Number(n.cardFrame??1.3),s=Array.isArray(n.notesTasks)?n.notesTasks:[],c=pt(n.birthdays||[],O.timeZone),l=n.selectedNewsSources||{},u=Array.from({length:31},(e,t)=>t+1).map(e=>`<option value="${e}" ${Number(n.draftBdDay||1)===e?`selected`:``}>${e}</option>`).join(``),d=at.map((e,t)=>`<option value="${t+1}" ${Number(n.draftBdMonth||1)===t+1?`selected`:``}>${e}</option>`).join(``),g=rn.map((e,t)=>{let n=k.includes(e);return`
          <div class="settings-reorder-row">
            <div style="display:flex;align-items:center;gap:8px;min-width:0;">
              <span style="font-size:14px;font-weight:600;">${nn[e]||e}</span>
              ${e===`notes`?`<button type="button" class="settings-mini-btn is-active focusable" data-modal-action="toggle-add-note-form">+ إضافة مذكرة/مهمة</button>`:e===`birthdays`?`<button type="button" class="settings-mini-btn is-active focusable" data-modal-action="toggle-add-birthday-form">+ إضافة عيد ميلاد</button>`:``}
            </div>
            <div class="settings-reorder-controls">
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="move-card-tab"
                data-tab-key="${e}"
                data-dir="prev"
                ${t===0?`disabled style="opacity:0.4;"`:``}
              >أعلى ▲</button>
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="move-card-tab"
                data-tab-key="${e}"
                data-dir="next"
                ${t===rn.length-1?`disabled style="opacity:0.4;"`:``}
              >▼ أسفل</button>
              <button
                type="button"
                class="settings-mini-btn focusable ${n?`is-active`:``}"
                data-modal-action="toggle-card-tab"
                data-tab-key="${e}"
              >${n?`ظاهر`:`مخفي`}</button>
            </div>
          </div>
        `}).join(``),_=(e,t)=>{let n=tt[e]||[],r=Array.isArray(l[e])?l[e]:[];return`
        <div style="display:flex;flex-direction:column;gap:6px;">
          <div style="font-size:13px;color:var(--text-secondary);font-weight:600;">${t}</div>
          <div class="modal-tabs-strip">
            ${n.map(t=>`
                <button
                  type="button"
                  class="modal-tab-btn focusable ${r.includes(t.id)?`is-active`:``}"
                  data-modal-action="toggle-news-source"
                  data-group="${e}"
                  data-source-id="${t.id}"
                >
                  ${t.id===`city_local`?`أخبار ${M(O.cityName)}`:t.name}
                </button>
              `).join(``)}
          </div>
        </div>
      `},v=n.cardNoBlur?0:r,y=100-v;j=`
      <div class="settings-group-block">
        <div class="settings-group-title">حركة الرموز (أيقونة الطقس)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;margin-bottom:8px;">
          أوقف حركة الأيقونة في أي شاشة بحسب رغبتك.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.iconMotionHome===!1?``:`is-active`}" data-modal-action="toggle-icon-motion-home">
            الشاشة الرئيسية: ${n.iconMotionHome===!1?`متوقفة`:`مُفعّلة`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.iconMotionCard===!1?``:`is-active`}" data-modal-action="toggle-icon-motion-card">
            البطاقة: ${n.iconMotionCard===!1?`متوقفة`:`مُفعّلة`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.iconMotionSs===!1?``:`is-active`}" data-modal-action="toggle-icon-motion-ss">
            شاشة التوقف: ${n.iconMotionSs===!1?`متوقفة`:`مُفعّلة`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">إطار البطاقة والوهج والإضاءة</div>
          <div class="settings-counter-pill">
            الإطار: ظاهر · سمك ${o.toFixed(1)}px · ${i===0?`بدون وهج`:`الوهج: ${i}%`} · الإضاءة: ${a}%
          </div>
        </div>
        <div class="onboarding-hint" style="margin-bottom:6px;">
          تتحكّم هذه الأزرار في نحف وسمك إطار بطاقة المعلومات، وفي وهجه المحيط، وفي سطوع خلفيتها الزجاجية — دون أي تغيير في الشفافية أو الألوان.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-frame-down">إطار أنحف (-0.3px)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-frame-up">إطار أسمك (+0.3px)</button>
          <button type="button" class="modal-tab-btn focusable ${Math.abs(o-1.3)<.05?`is-active`:``}" data-modal-action="card-frame-reset">السمك الطبيعي (1.3px)</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-glow-down">تقليل الوهج (-15%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-glow-up">زيادة الوهج (+15%)</button>
          <button type="button" class="modal-tab-btn focusable ${i>=55&&i<=65?`is-active`:``}" data-modal-action="card-glow-reset">الوهج الطبيعي (60%)</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-light-down">تقليل الإضاءة (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-light-up">زيادة الإضاءة (+10%)</button>
          <button type="button" class="modal-tab-btn focusable ${a===100?`is-active`:``}" data-modal-action="card-light-reset">الإضاءة الطبيعية (100%)</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">عرض البطاقة وموقعها في الشاشة الرئيسية</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.showMainCard===!1?``:`is-active`}" data-modal-action="toggle-main-card">
            حالة البطاقة: ${n.showMainCard===!1?`مخفية بالكامل`:`ظاهرة`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.swapCenterStage?`is-active`:``}" data-modal-action="toggle-center-swap">
            تبديل الساعة مكان البطاقة: ${n.swapCenterStage?`مُبدّل (الساعة يمين)`:`قياسي (البطاقة يمين)`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">حجم البطاقة والشفافية (${t}% حجم)</div>
          <div class="settings-counter-pill" id="card-opacity-counter">
            ${n.cardNoBlur?`الشفافية: 100% · العتامة: 0% (بدون ضبابية)`:`العتامة: ${v}% · الشفافية: ${y}%`}
          </div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-scale-down">تصغير البطاقة (-)</button>
          <button type="button" class="modal-tab-btn focusable ${t===100?`is-active`:``}" data-modal-action="card-scale-reset">الحجم الطبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-scale-up">تكبير البطاقة (+) · حد 112%</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-alpha-down">شفافية أعلى (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-alpha-up">عتامة أعلى (+10%)</button>
          <button type="button" class="modal-tab-btn focusable ${!n.cardNoBlur&&r<=45?`is-active`:``}" data-modal-action="card-alpha-set" data-alpha="0.38">زجاجي 38%</button>
          <button type="button" class="modal-tab-btn focusable ${!n.cardNoBlur&&r>=70&&r<=82?`is-active`:``}" data-modal-action="card-alpha-set" data-alpha="0.78">قياسي 78%</button>
          <button type="button" class="modal-tab-btn focusable ${!n.cardNoBlur&&r>=88?`is-active`:``}" data-modal-action="card-alpha-set" data-alpha="0.92">واضح 92%</button>
          <button type="button" class="modal-tab-btn focusable ${n.cardNoBlur?`is-active`:``}" data-modal-action="toggle-card-noblur">
            شفافية كاملة بدون ضبابية (الإطارات والكتابة فقط): ${n.cardNoBlur?`مُفعّل`:`متوقف`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">التقليب التلقائي واختيار وقت التبديل</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.autoRotate?`is-active`:``}" data-modal-action="toggle-autorotate">
            التقليب التلقائي: ${n.autoRotate?`مُفعّل`:`متوقف`}
          </button>
          ${[5,8,10,15,20,30].map(t=>`
              <button type="button" class="modal-tab-btn focusable ${e===t?`is-active`:``}" data-modal-action="set-card-duration" data-sec="${t}">
                كل ${t} ث
              </button>
            `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">المذكرة والمهام وأعياد الميلاد الخاصة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.showAddNoteForm?`is-active`:``}" data-modal-action="toggle-add-note-form">
            + إضافة مذكرة أو مهمة جديدة (${s.length})
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="open-target-modal" data-target="notes">
            إدارة المهام والمذكرات
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.showAddBirthdayForm?`is-active`:``}" data-modal-action="toggle-add-birthday-form">
            + إضافة عيد ميلاد (${c.length})
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="open-target-modal" data-target="birthdays">
            عرض عداد أعياد الميلاد
          </button>
        </div>

        ${n.showAddNoteForm?`<div class="settings-inline-form">
                <input
                  type="text"
                  id="settings-note-input"
                  class="settings-text-input"
                  placeholder="أدخل نص المذكرة أو المهمة..."
                  value="${M(n.draftNoteText||``)}"
                />
                <select id="settings-note-kind" class="settings-select-input">
                  <option value="مهمة" ${n.draftNoteKind===`مذكرة`?``:`selected`}>مهمة</option>
                  <option value="مذكرة" ${n.draftNoteKind===`مذكرة`?`selected`:``}>مذكرة</option>
                </select>
                <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="save-new-note" data-form-prefix="settings">
                  حفظ الإضافة
                </button>
              </div>`:``}

        ${n.showAddBirthdayForm?`<div class="settings-inline-form">
                <input
                  type="text"
                  id="settings-bd-name"
                  class="settings-text-input"
                  placeholder="الاسم (مثال: أحمد / ذكرى زواج)..."
                  value="${M(n.draftBdName||``)}"
                />
                <select id="settings-bd-day" class="settings-select-input">${u}</select>
                <select id="settings-bd-month" class="settings-select-input">${d}</select>
                <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="save-new-birthday" data-form-prefix="settings">
                  حفظ عيد الميلاد
                </button>
              </div>`:``}

        ${c.length>0?`<div style="font-size:13px;color:var(--accent-color);">
                أقرب عيد ميلاد: ${M(c[0].name)} (${c[0].dateLabel} · ${c[0].countdownLabel})
              </div>`:``}
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">إظهار وإخفاء وإعادة ترتيب جميع التبويبات</div>
        <div class="settings-reorder-list">${g}</div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">مصادر الأخبار المختارة لتبويبات الأخبار</div>
        ${_(`worldNews`,`مصادر الأخبار العالمية`)}
        ${_(`localNews`,`مصادر الأخبار المحلية (مرتبطة بـ ${M(O.cityName)} · ${M(O.countryName)})`)}
        ${_(`techNews`,`مصادر الأخبار التقنية`)}
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">الفريق المفضل والرياضة (المحلي والدولي)</div>
          <div class="settings-counter-pill">المختار: ${M(n.favoriteTeam||`ريال مدريد`)}</div>
        </div>

        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:6px;">1. المنتخب المحلي والأندية المحلية (مرتبطة بـ ${M(O.countryName)}):</div>
        <div class="modal-tabs-strip">
          ${(()=>{let e=f[O.countryCode]||f.PS;return[e.national.name,...e.clubs].map(t=>`
                <button
                  type="button"
                  class="modal-tab-btn focusable ${n.favoriteTeam===t?`is-active`:``}"
                  data-modal-action="set-fav-team"
                  data-team="${M(t)}"
                >
                  ${t===e.national.name?`⭐ `:``}${M(t)}
                </button>
              `).join(``)})()}
        </div>

        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;">2. أشهر الأندية العالمية:</div>
        <div class="modal-tabs-strip">
          ${p.map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${n.favoriteTeam===e?`is-active`:``}"
              data-modal-action="set-fav-team"
              data-team="${M(e)}"
            >
              ${M(e)}
            </button>
          `).join(``)}
        </div>

        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;">3. منتخبات كأس العالم الشهيرة:</div>
        <div class="modal-tabs-strip">
          ${m.map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${n.favoriteTeam===e?`is-active`:``}"
              data-modal-action="set-fav-team"
              data-team="${M(e)}"
            >
              ${M(e)}
            </button>
          `).join(``)}
        </div>

        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;">4. الدوريات والبطولات العالمية والمحلية:</div>
        <div class="modal-tabs-strip">
          ${h.map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${e.id===n.leagueId?`is-active`:``}"
              data-modal-action="set-league-pref"
              data-league="${e.id}"
            >
              ${M(e.name)} (${M(e.country)})
            </button>
          `).join(``)}
        </div>

        <div style="font-size:13px;font-weight:700;color:var(--text-primary);margin-top:12px;">ملف وبيانات الفريق المفضل المختار (${M(n.favoriteTeam||`ريال مدريد`)}):</div>
        ${ii(n.favoriteTeam||`ريال مدريد`,O.countryCode)}
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">بطاقة الصور (تجربة)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;margin-bottom:8px;">
          وضع عرض: إيقاف / تبديل (صور مكان المعلومات).
        </div>
        <div style="font-size:13px;font-weight:600;margin-bottom:4px;">الشاشة الرئيسية</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.photoCardModeHome===`off`?`is-active`:``}" data-modal-action="set-photo-mode-home" data-mode="off">إيقاف</button>
          <button type="button" class="modal-tab-btn focusable ${n.photoCardModeHome===`replace`?`is-active`:``}" data-modal-action="set-photo-mode-home" data-mode="replace">تبديل</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">شاشة التوقف</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.photoCardModeSs===`off`?`is-active`:``}" data-modal-action="set-photo-mode-ss" data-mode="off">إيقاف</button>
          <button type="button" class="modal-tab-btn focusable ${n.photoCardModeSs===`replace`?`is-active`:``}" data-modal-action="set-photo-mode-ss" data-mode="replace">تبديل</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">وقت التبديل</div>
        <div class="modal-tabs-strip">
          ${[2,3,5,8,10,15,30,60].map(e=>`<button type="button" class="modal-tab-btn focusable ${Number(n.photoCardIntervalSec)===e?`is-active`:``}" data-modal-action="set-photo-interval" data-sec="${e}">${e<60?e+` ث`:`1 د`}</button>`).join(``)}
        </div>
        <div class="modal-tabs-strip" style="margin-top:8px;">
          <button type="button" class="modal-tab-btn focusable ${n.photoCardShowDots===!1?``:`is-active`}" data-modal-action="toggle-photo-dots">النقاط: ${n.photoCardShowDots===!1?`مخفي`:`ظاهر`}</button>
          <button type="button" class="modal-tab-btn focusable ${n.photoCardShowProgress===!1?``:`is-active`}" data-modal-action="toggle-photo-progress">التقدم: ${n.photoCardShowProgress===!1?`مخفي`:`ظاهر`}</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">انتقال الصور</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.photoCardTransition===`fade`?`is-active`:``}" data-modal-action="set-photo-transition" data-transition="fade">تلاشي</button>
          <button type="button" class="modal-tab-btn focusable ${n.photoCardTransition===`slide`?`is-active`:``}" data-modal-action="set-photo-transition" data-transition="slide">انزلاق</button>
          <button type="button" class="modal-tab-btn focusable ${n.photoCardTransition===`zoom`?`is-active`:``}" data-modal-action="set-photo-transition" data-transition="zoom">تكبير</button>
          <button type="button" class="modal-tab-btn focusable ${n.photoCardTransition===`none`?`is-active`:``}" data-modal-action="set-photo-transition" data-transition="none">بلا حركة</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">مصادر جلب الصور</div>
        <div class="modal-tabs-strip" style="margin-bottom:8px;">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-reddit" ${T?`disabled`:``}>Reddit</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-bing" ${T?`disabled`:``}>Bing</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-wiki" ${T?`disabled`:``}>Wikipedia</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-unsplash" ${T?`disabled`:``}>Unsplash</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-nasa" ${T?`disabled`:``}>NASA</button>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="fetch-card-all" ${T?`disabled`:``}>${T?`جاري الفحص...`:`جلب من جميع`}</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">ملاءمة الصورة</div>
        <div class="modal-tabs-strip" style="margin-bottom:8px;">
          <button type="button" class="modal-tab-btn focusable ${n.photoCardFit===`cover`?`is-active`:``}" data-modal-action="set-photo-fit" data-fit="cover">ملء</button>
          <button type="button" class="modal-tab-btn focusable ${n.photoCardFit===`contain`?`is-active`:``}" data-modal-action="set-photo-fit" data-fit="contain">احتواء</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">صور البطاقة</div>
        <div style="display:flex;gap:6px;margin-bottom:6px;">
          <input id="photo-card-url-input" type="text" placeholder="https://... أو /صورة.jpg" style="flex:1;min-width:0;padding:6px 8px;border-radius:8px;border:1px solid var(--border);background:var(--surface);color:var(--text-primary);" />
          <button type="button" class="modal-tab-btn focusable" data-modal-action="add-photo-url">إضافة</button>
        </div>
        <div class="modal-tabs-strip" style="margin-bottom:8px;">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="add-photo-urls-bulk">إضافة عدة روابط</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="add-photo-files">اختيار ملفات</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="reset-photo-images">استعادة تجربة</button>
        </div>
        <div style="max-height:110px;overflow:auto;font-size:12px;">
          ${(Array.isArray(n.photoCardImages)?n.photoCardImages:[]).map((e,t)=>`
            <div style="display:flex;align-items:center;gap:6px;padding:4px 0;border-bottom:1px solid var(--border);">
              <span style="flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${M(String(e))}</span>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="remove-photo-image" data-index="${t}">حذف</button>
            </div>
          `).join(``)||`<div style="color:var(--text-secondary);">لا توجد صور</div>`}
        </div>
      </div>
    `}else if(A.id===`modals`){let e=n.modalVeilMode||`balanced`,t=n.modalAutoRotate!==!1,r=Number(n.modalRotateSeconds||12),i=sn.map((e,t)=>{let n=!cn.includes(e);return`
          <div class="settings-reorder-row">
            <span style="font-size:14px;font-weight:700;">${t+1}. ${on[e]||e}</span>
            <div class="settings-reorder-controls">
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-modal-window" data-modal-id="${e}" data-dir="prev" ${t===0?`disabled`:``}>▲</button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-modal-window" data-modal-id="${e}" data-dir="next" ${t===sn.length-1?`disabled`:``}>▼</button>
              <button type="button" class="settings-mini-btn focusable ${n?`is-active`:``}" data-modal-action="toggle-modal-visibility" data-modal-id="${e}">
                ${n?`ظاهرة`:`مخفية`}
              </button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="open-target-modal" data-target="${e}" ${n?``:`disabled`}>
                معاينة
              </button>
            </div>
          </div>
        `}).join(``);j=`
      <div class="settings-group-block">
        <div class="settings-group-title">التقليب التلقائي لنوافذ التوسعة عند فتحها (${t?`كل ${r} ثانية`:`متوقف`})</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${t?`is-active`:``}" data-modal-action="toggle-modal-autorotate">
            التقليب التلقائي: ${t?`مُفعّل (افتراضي)`:`متوقف`}
          </button>
          ${[5,8,10,12,15,20,30].map(e=>`
              <button type="button" class="modal-tab-btn focusable ${r===e?`is-active`:``}" data-modal-action="set-modal-rotate-sec" data-sec="${e}">
                كل ${e} ث
              </button>
            `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">تعتيم الخلفية وتلميحات التحكم في نوافذ التوسعة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${e===`light`?`is-active`:``}" data-modal-action="set-modal-veil" data-veil="light">
            خلفية خفيفة 50%
          </button>
          <button type="button" class="modal-tab-btn focusable ${e===`balanced`?`is-active`:``}" data-modal-action="set-modal-veil" data-veil="balanced">
            متوازنة 68%
          </button>
          <button type="button" class="modal-tab-btn focusable ${e===`deep`?`is-active`:``}" data-modal-action="set-modal-veil" data-veil="deep">
            داكنة 82%
          </button>
          <button type="button" class="modal-tab-btn focusable ${gt?`is-active`:``}" data-modal-action="toggle-nav-hints">
            تلميحات الريموت: ${gt?`ظاهرة`:`مخفية`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">فتح ومعاينة نوافذ التوسعة المفعّلة (حسب الترتيب)</div>
        <div class="modal-tabs-strip">
          ${ln.map(e=>`
              <button type="button" class="modal-tab-btn focusable" data-modal-action="open-target-modal" data-target="${e}">
                ${on[e]||e}
              </button>
            `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">إعادة ترتيب وإظهار وإخفاء كل نافذة توسعة</div>
        <div class="settings-reorder-list">${i}</div>
      </div>
    `}else if(A.id===`dock`){let e=Math.round(Number(n.dockScale??1)*100),t=Math.round(Number(n.dockFocusScale??1.08)*100),r=Number(n.dockGlow??.45),i=Math.round(r*100),a=[`app`,`custom`].includes(n.dockGlowColorMode)?n.dockGlowColorMode:`adaptive`,o=n.dockGlowColorHex||`#38bdf8`,s=Math.min(1,Math.max(0,Number(n.dockBgAlpha??0))),c=Math.round(s*100),l=Math.round(Number(n.dockRoundness??25)),u=n.dockShape||`custom`,d=[{hex:`#38bdf8`,name:`سماوي`},{hex:`#fbbf24`,name:`ذهبي`},{hex:`#34d399`,name:`زمردي`},{hex:`#a78bfa`,name:`بنفسجي`},{hex:`#fb7185`,name:`وردي`},{hex:`#ef4444`,name:`أحمر`},{hex:`#f97316`,name:`برتقالي`},{hex:`#e2e8f0`,name:`أبيض فضي`}],f={adaptive:`تكيّفي مع الخلفية`,app:`ديناميكي بلون التطبيقات`,custom:`يدوي بلون محدد`},p={custom:`تدرج حر (${l}%)`,sharp:`مستطيل حاد`,rounded:`مستطيل ناعم`,pill:`كبسولة بيضاوية`,circle:`دائري كامل`,chamfer:`معين مشطوف`,hexagon:`سداسي هندسي`,leaf:`ورقة مائلة`},m=[{id:`sharp`,label:`مستطيل حاد`},{id:`rounded`,label:`مستطيل ناعم`},{id:`pill`,label:`كبسولة`},{id:`circle`,label:`دائري كامل`},{id:`chamfer`,label:`مشطوف`},{id:`hexagon`,label:`سداسي`},{id:`leaf`,label:`ورقة مائلة`}],h=new Map(y.map(e=>[e.id,e])),g=(Array.isArray(n.dockOrder)&&n.dockOrder.length>0?n.dockOrder:tn).filter(e=>tn.includes(e)&&h.has(e));for(let e of tn)!g.includes(e)&&h.has(e)&&g.push(e);let _=g.map((e,t)=>{let n=h.get(e);return n?`
          <div class="settings-reorder-row">
            <div style="display:flex;align-items:center;gap:10px;min-width:0;">
              <span style="display:inline-flex;align-items:center;justify-content:center;width:28px;height:28px;border-radius:8px;background:${M(n.bg)};color:${M(n.color)};flex-shrink:0;">
                ${ht(n.iconType)}
              </span>
              <span style="font-size:14px;font-weight:700;">${t+1}. ${M(n.name)}</span>
              <span style="font-size:12px;color:var(--text-muted);">${M(n.category||`مفضلة`)}</span>
            </div>
            <div class="settings-reorder-controls">
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-dock-app" data-app-id="${M(n.id)}" data-dir="prev" ${t===0?`disabled`:``}>يمين ▲</button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-dock-app" data-app-id="${M(n.id)}" data-dir="next" ${t===g.length-1?`disabled`:``}>يسار ▼</button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="remove-dock-app" data-app-id="${M(n.id)}">
                إزالة
              </button>
            </div>
          </div>
        `:``}).join(``),v=y.filter(e=>!g.includes(e.id)),b=v.length===0?`<div style="font-size:12.5px;color:var(--text-muted);">جميع التطبيقات المتوفرة مضافة حالياً إلى المفضلة.</div>`:`<div class="modal-tabs-strip">
            ${v.map(e=>`
                <button type="button" class="modal-tab-btn focusable" data-modal-action="add-dock-app" data-app-id="${M(e.id)}">
                  + إضافة ${M(e.name)}
                </button>
              `).join(``)}
          </div>`;j=`
      <div class="settings-group-block">
        <div class="settings-group-title">عرض شريط التطبيقات المفضلة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.showAppDock===!1?``:`is-active`}" data-modal-action="toggle-app-dock">
            شريط التطبيقات: ${n.showAppDock===!1?`مخفي`:`ظاهر في الواجهة`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.openAppsGridOnDockDown===!1?``:`is-active`}" data-modal-action="toggle-apps-grid-on-dock-down">
            فتح درج التطبيقات عند النزول: ${n.openAppsGridOnDockDown===!1?`متوقف`:`مُفعّل`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">حجم التطبيقات وتكبير التركيز عند التمرير</div>
          <div class="settings-counter-pill">
            الحجم: ${e}% · التركيز: ${t}%
          </div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-scale-down">تصغير التطبيقات (-)</button>
          <button type="button" class="modal-tab-btn focusable ${e===100?`is-active`:``}" data-modal-action="dock-scale-reset">الحجم الطبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-scale-up">تكبير التطبيقات (+) · حد 130%</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-focus-down">تقليل تكبير التركيز (-)</button>
          <button type="button" class="modal-tab-btn focusable ${t===106?`is-active`:``}" data-modal-action="dock-focus-reset">تركيز قياسي (106%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-focus-up">زيادة تكبير التركيز (+) · حد 124%</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">ترتيب شريط التطبيقات</div>
          <div class="settings-counter-pill">${n.dockSortByUsage===!1?`يدوي`:`حسب الاستعمال`}</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.dockSortByUsage===!1?``:`is-active`}" data-modal-action="toggle-dock-sort-by-usage">
            ترتيب حسب الاستعمال (افتراضي)
          </button>
        </div>
        <p style="font-size:12px;color:var(--text-muted);margin:6px 0 0;">عند التفعيل، تُرتَّب التطبيقات حسب كثرة الفتح (الأكثر استعمالاً أولاً). عند الإيقاف، يُستخدم الترتيب اليدوي.</p>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">شدة ولون وهج إطار التطبيقات (${f[a]})</div>
          <div class="settings-counter-pill">شدة الوهج: ${i}%</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${a===`adaptive`?`is-active`:``}" data-modal-action="set-dock-glow-mode" data-mode="adaptive">
            تكيّفي مع الخلفية
          </button>
          <button type="button" class="modal-tab-btn focusable ${a===`app`?`is-active`:``}" data-modal-action="set-dock-glow-mode" data-mode="app">
            ديناميكي بلون التطبيقات
          </button>
          <button type="button" class="modal-tab-btn focusable ${a===`custom`?`is-active`:``}" data-modal-action="set-dock-glow-mode" data-mode="custom">
            يدوي بلون محدد
          </button>
        </div>
        ${a===`custom`?`<div class="settings-color-row">
                ${d.map(e=>`
                    <button
                      type="button"
                      class="settings-color-swatch focusable ${o.toLowerCase()===e.hex?`is-active`:``}"
                      style="background:${e.hex};"
                      title="${e.name}"
                      aria-label="اختيار لون وهج ${e.name}"
                      data-modal-action="set-dock-glow-color"
                      data-color-hex="${e.hex}"
                    ></button>
                  `).join(``)}
                <label class="settings-color-picker-wrap">
                  <span>لون الوهج:</span>
                  <input type="color" id="dock-glow-color-picker" class="settings-color-input" value="${M(o)}" />
                </label>
              </div>`:`<div style="font-size:12px;color:var(--text-muted);">${a===`app`?`يتلوّن وهج كل بطاقة تطبيق تلقائياً حسب اللون المميز للتطبيق نفسه.`:`يتناغم الوهج مع اللون المستخرج من الخلفية الحالية.`}</div>`}
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-glow-down">تقليل الوهج (-20%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-glow-up">زيادة الوهج (+20%)</button>
          <button type="button" class="modal-tab-btn focusable ${i===0?`is-active`:``}" data-modal-action="dock-glow-set" data-glow="0">بدون وهج</button>
          <button type="button" class="modal-tab-btn focusable ${i>=40&&i<=55?`is-active`:``}" data-modal-action="dock-glow-set" data-glow="0.45">خفيف 45%</button>
          <button type="button" class="modal-tab-btn focusable ${i>=85&&i<=100?`is-active`:``}" data-modal-action="dock-glow-set" data-glow="0.9">متوسط 90%</button>
          <button type="button" class="modal-tab-btn focusable ${i>=130&&i<=150?`is-active`:``}" data-modal-action="dock-glow-set" data-glow="1.4">قوي 140%</button>
          <button type="button" class="modal-tab-btn focusable ${i>=170?`is-active`:``}" data-modal-action="dock-glow-set" data-glow="1.8">فائق 180%</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">شفافية خلفية شريط التطبيقات (من أقل درجة إلى أعتَم درجة)</div>
          <div class="settings-counter-pill">${c===0?`أقل درجة (شفاف 0%)`:c===100?`أعتَم درجة (100%)`:`عتامة الخلفية: ${c}%`}</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-bg-alpha-down">أقل عتامة (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-bg-alpha-up">أكثر عتامة (+10%)</button>
          <button type="button" class="modal-tab-btn focusable ${c===0?`is-active`:``}" data-modal-action="dock-bg-alpha-set" data-alpha="0">أقل درجة (شفاف 0%)</button>
          <button type="button" class="modal-tab-btn focusable ${c===25?`is-active`:``}" data-modal-action="dock-bg-alpha-set" data-alpha="0.25">خفيف 25%</button>
          <button type="button" class="modal-tab-btn focusable ${c===50?`is-active`:``}" data-modal-action="dock-bg-alpha-set" data-alpha="0.5">متوسط 50%</button>
          <button type="button" class="modal-tab-btn focusable ${c===75?`is-active`:``}" data-modal-action="dock-bg-alpha-set" data-alpha="0.75">داكن 75%</button>
          <button type="button" class="modal-tab-btn focusable ${c===95?`is-active`:``}" data-modal-action="dock-bg-alpha-set" data-alpha="0.95">أعتم 95%</button>
          <button type="button" class="modal-tab-btn focusable ${c===100?`is-active`:``}" data-modal-action="dock-bg-alpha-set" data-alpha="1">أعتَم درجة 100%</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">شكل أزرار التطبيقات (تدرج من مستطيل إلى دائري + أشكال هندسية)</div>
          <div class="settings-counter-pill">${p[u]||p.custom}</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-round-down">أقرب للمستطيل (-)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-round-up">أقرب للدائري (+)</button>
        </div>
        <div class="modal-tabs-strip">
          ${m.map(e=>`
              <button
                type="button"
                class="modal-tab-btn focusable ${u===e.id?`is-active`:``}"
                data-modal-action="set-dock-shape"
                data-shape="${e.id}"
              >
                ${e.label}
              </button>
            `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">ترتيب وإزالة التطبيقات المفضلة (${g.length})</div>
        <div class="settings-reorder-list">${_}</div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">إضافة إلى المفضلة أو إنشاء اختصار تطبيق جديد</div>
        ${b}
        <div class="settings-inline-form">
          <input
            type="text"
            id="custom-app-name-input"
            class="settings-text-input focusable"
            placeholder="اسم التطبيق المراد إضافته (مثال: شاهد أطفال، Kodi)..."
            value="${M(n.draftCustomAppName||``)}"
          />
          <select id="custom-app-icon-select" class="settings-select-input focusable" aria-label="أيقونة التطبيق">
            <option value="play" ${n.draftCustomAppIcon===`play`?`selected`:``}>تشغيل فيديو</option>
            <option value="tv" ${n.draftCustomAppIcon===`tv`?`selected`:``}>بث وقنوات</option>
            <option value="film" ${n.draftCustomAppIcon===`film`?`selected`:``}>أفلام وسينما</option>
            <option value="music" ${n.draftCustomAppIcon===`music`?`selected`:``}>صوتيات</option>
            <option value="trophy" ${n.draftCustomAppIcon===`trophy`?`selected`:``}>رياضة</option>
            <option value="book" ${n.draftCustomAppIcon===`book`?`selected`:``}>محتوى ديني</option>
            <option value="globe" ${n.draftCustomAppIcon===`globe`?`selected`:``}>أخبار وويب</option>
          </select>
          <select id="custom-app-color-select" class="settings-select-input focusable" aria-label="لون بطاقة التطبيق">
            <option value="blue" ${n.draftCustomAppColor===`blue`?`selected`:``}>أزرق ليلي</option>
            <option value="emerald" ${n.draftCustomAppColor===`emerald`?`selected`:``}>زمردي</option>
            <option value="crimson" ${n.draftCustomAppColor===`crimson`?`selected`:``}>ياقوتي</option>
            <option value="violet" ${n.draftCustomAppColor===`violet`?`selected`:``}>بنفسجي</option>
            <option value="amber" ${n.draftCustomAppColor===`amber`?`selected`:``}>ذهبي داكن</option>
          </select>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="add-custom-dock-app">
            + إضافة للمفضلة
          </button>
        </div>
      </div>
    `,n.experimentalMode===!0&&(j+=`
      <div class="settings-group-block">
        <div class="settings-group-title">الوضع التجريبي — خيارات البطاقات</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.expShowAppNames===!1?``:`is-active`}" data-modal-action="toggle-exp-show-names">
            اسم التطبيق: ${n.expShowAppNames===!1?`مخفي`:`ظاهر`}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="cycle-exp-focus-effect">
            تأثير التركيز: ${{none:`بدون تأثير`,shadow:`ظل ساقط`,glow:`وهج مضيء`}[n.expFocusEffect]||`وهج مضيء`}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="cycle-exp-glow-shape">
            شكل الوهج: ${{static:`ثابت`,"pulse-fast":`نبض سريع`,breathe:`تنفس هادئ`,border:`إطار متحرك`}[n.expGlowShape]||`تنفس هادئ`}
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-scale-down">حجم -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-scale-up">حجم + (${Math.round((n.expCardScale||1.08)*100)}%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-gap-down">مسافة -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-gap-up">مسافة + (${n.expCardGap||12}px)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-radius-down">استدارة -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-radius-up">استدارة + (${n.expCardRadius||16}px)</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-glow-spread-down">انتشار وهج -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-glow-spread-up">انتشار وهج + (${n.expGlowSpread??18}px)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-glow-opacity-down">قوة الوهج -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-glow-opacity-up">قوة الوهج + (${Math.round((n.expGlowOpacity??.85)*100)}%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="cycle-exp-glow-color">لون الوهج: ${n.expGlowColorMode===`unified`?`موحد`:`ديناميكي`}</button>
        </div>
      </div>
      `)}else if(A.id===`infobar`){let e=[{id:`prayer`,label:`الصلاة القادمة والإقامة`},{id:`islamicEvents`,label:`المناسبات الدينية القادمة (رمضان والأعياد)`},{id:`match`,label:`المباراة القادمة لفرقك`},{id:`notes`,label:`المذكرة والمهام`},{id:`birthdays`,label:`أعياد الميلاد القادمة (بالعداد)`},{id:`nationalEvents`,label:`المناسبات الوطنية`},{id:`globalEvents`,label:`المناسبات العالمية`},{id:`weather`,label:`حالة الطقس الحالية`}],t=[`المكان الأول (يمين)`,`المكان الثاني (الوسط)`,`المكان الثالث (يسار)`],r=un.map((n,r)=>{let i=n.visible!==!1,a=e.map(e=>`<option value="${e.id}" ${n.type===e.id?`selected`:``}>${e.label}</option>`).join(``);return`
          <div class="settings-slot-row">
            <span class="settings-slot-badge">${t[r]||`الخانة ${r+1}`}</span>
            <select
              class="settings-select-input settings-slot-select info-slot-select focusable"
              data-slot-idx="${r}"
              aria-label="${t[r]||`الخانة ${r+1}`}"
            >
              ${a}
            </select>
            <div class="settings-reorder-controls">
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-info-slot" data-slot-idx="${r}" data-dir="prev" ${r===0?`disabled`:``}>يمين ▲</button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-info-slot" data-slot-idx="${r}" data-dir="next" ${r===un.length-1?`disabled`:``}>يسار ▼</button>
              <button type="button" class="settings-mini-btn focusable ${i?`is-active`:``}" data-modal-action="toggle-info-slot-visibility" data-slot-idx="${r}">
                ${i?`ظاهرة`:`مخفية`}
              </button>
            </div>
          </div>
        `}).join(``);j=`
      <div class="settings-group-block">
        <div class="settings-group-title">إظهار شريط المعلومات المختصر (فوق الشريط المتحرك)</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.showCompactBar===!1?``:`is-active`}" data-modal-action="toggle-compact-bar">
            شريط المعلومات: ${n.showCompactBar===!1?`مخفي`:`ظاهر`}
          </button>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">شفافية شريط المعلومات (الشاشة الرئيسية)</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="compact-bar-alpha-down">شفافية أعلى (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="compact-bar-alpha-up">عتامة أعلى (+10%)</button>
          <span class="settings-counter-pill">العتامة: ${n.compactBarNoBlur?`0%`:Math.round((n.compactBarAlpha??.78)*100)+`%`}</span>
          <button type="button" class="modal-tab-btn focusable ${n.compactBarNoBlur?`is-active`:``}" data-modal-action="toggle-compact-bar-noblur">
            شفافية كاملة بدون ضبابية: ${n.compactBarNoBlur?`مُفعّل`:`متوقف`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.compactBarGlass?`is-active`:``}" data-modal-action="toggle-compact-bar-glass">
            نمط زجاجي (مثل شاشة التوقف): ${n.compactBarGlass?`مُفعّل`:`متوقف`}
          </button>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">تبديل أماكن الخانات الـ 3 واستبدال كل معلومة وإظهارها أو إخفائها</div>
        <div class="settings-reorder-list">${r}</div>
      </div>
    `}else if(A.id===`ticker`){let e=Number(n.tickerSpeed||45),t=Math.round(pn*100),r=Math.round(fn*100),i=n.tickerNoBlur?0:r,a=100-i,o=n.tickerSections||{markets:!0,localNews:!0,worldNews:!0,techNews:!0,sportsNews:!0},s=Array.isArray(n.forexItems)&&n.forexItems.length>0?n.forexItems:S,c=new Map((Array.isArray(nt)?nt:[]).map(e=>[e.id||e.label,e])),l=lt.currencyCode||`ILS`,u=lt.currencyName||`العملة المحلية`,d=lt.currencySymbol||l,f=n.draftForexBase||`USD`,p=n.draftForexQuote||l,m=x.map(e=>`<option value="${e.code}" ${e.code===f?`selected`:``}>${M(e.name)} (${e.code})</option>`).join(``),h=x.map(e=>`<option value="${e.code}" ${e.code===p?`selected`:``}>${M(e.name)} (${e.code})</option>`).join(``),g=[{key:`markets`,label:`الأسواق والفوركس والعملات`},{key:`localNews`,label:`الأخبار المحلية (${M(lt.name)})`},{key:`worldNews`,label:`الأخبار العالمية`},{key:`techNews`,label:`الأخبار التقنية`},{key:`sportsNews`,label:`أخبار الرياضة`}],_=s.map((e,t)=>{let n=c.get(e.id)||c.get(e.label),r=n?.value||e.value||`مباشر`,i=n?.delta||e.delta||``;return`
          <div class="settings-reorder-row">
            <div style="display:flex;align-items:center;gap:10px;min-width:0;flex-wrap:wrap;">
              <span style="font-size:14px;font-weight:700;">${t+1}. ${M(e.label)}</span>
              <span style="font-size:12.5px;color:var(--accent-color);font-weight:700;">${M(r)}</span>
              ${i?`<span style="font-size:12px;color:var(--text-muted);">${M(i)}</span>`:``}
            </div>
            <button type="button" class="settings-mini-btn focusable" data-modal-action="remove-forex-item" data-item-id="${M(e.id)}">
              إزالة
            </button>
          </div>
        `}).join(``);j=`
      <div class="settings-group-block">
        <div class="settings-group-title">إظهار الشريط المتحرك وسرعة الحركة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.showTickerBar===!1?``:`is-active`}" data-modal-action="toggle-ticker-bar">
            الشريط المتحرك: ${n.showTickerBar===!1?`مخفي`:`ظاهر`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${e===30?`is-active`:``}" data-modal-action="set-ticker-speed" data-speed="30">هادئة</button>
          <button type="button" class="modal-tab-btn focusable ${e===45?`is-active`:``}" data-modal-action="set-ticker-speed" data-speed="45">قياسية</button>
          <button type="button" class="modal-tab-btn focusable ${e===65?`is-active`:``}" data-modal-action="set-ticker-speed" data-speed="65">سريعة</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">حجم الشريط والشفافية (${t}% حجم)</div>
          <div class="settings-counter-pill" id="ticker-opacity-counter">
            ${n.tickerNoBlur?`الشفافية: 100% · العتامة: 0% (بدون ضبابية)`:`العتامة: ${i}% · الشفافية: ${a}%`}
          </div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="ticker-scale-down">تصغير الشريط (-)</button>
          <button type="button" class="modal-tab-btn focusable ${t===100?`is-active`:``}" data-modal-action="ticker-scale-reset">الحجم الطبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="ticker-scale-up">تكبير الشريط (+) · حد 135%</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="ticker-alpha-down">شفافية أعلى (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="ticker-alpha-up">عتامة أعلى (+10%)</button>
          <button type="button" class="modal-tab-btn focusable ${!n.tickerNoBlur&&r<=45?`is-active`:``}" data-modal-action="ticker-alpha-set" data-alpha="0.38">زجاجي 38%</button>
          <button type="button" class="modal-tab-btn focusable ${!n.tickerNoBlur&&r>=70&&r<=82?`is-active`:``}" data-modal-action="ticker-alpha-set" data-alpha="0.76">قياسي 76%</button>
          <button type="button" class="modal-tab-btn focusable ${!n.tickerNoBlur&&r>=88?`is-active`:``}" data-modal-action="ticker-alpha-set" data-alpha="0.92">واضح 92%</button>
          <button type="button" class="modal-tab-btn focusable ${n.tickerNoBlur?`is-active`:``}" data-modal-action="toggle-ticker-noblur">
            شفافية كاملة بدون ضبابية (الخط والإطار فقط): ${n.tickerNoBlur?`مُفعّل`:`متوقف`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.tickerAdaptiveColor===!1?``:`is-active`}" data-modal-action="toggle-ticker-adaptive-color">
            اللون المتكيف (من الخلفية): ${n.tickerAdaptiveColor===!1?`متوقف`:`مُفعّل`}
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="color-pull-down">تقليل سحب اللون (-10%)</button>
          <button type="button" class="modal-tab-btn focusable ${Math.round((n.colorPullDegree??1)*100)===100?`is-active`:``}" data-modal-action="color-pull-reset">طبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="color-pull-up">زيادة سحب اللون (+10%)</button>
          <span class="settings-counter-pill">الدرجة: ${Math.round((n.colorPullDegree??1)*100)}%</span>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">المحتوى المعروض داخل الشريط المتحرك (اختر ما تريد دمجه)</div>
        <div class="modal-tabs-strip">
          ${g.map(e=>`
              <button
                type="button"
                class="modal-tab-btn focusable ${o[e.key]?`is-active`:``}"
                data-modal-action="toggle-ticker-section"
                data-section="${e.key}"
              >
                ${e.label}
              </button>
            `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">الفوركس والعملة المحلية (${M(u)} · ${M(l)} ${M(d)})</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="add-local-forex-pairs">
            + إضافة أزواج ${M(u)} (${M(l)}) مقابل العملات المشهورة
          </button>
        </div>
        <div class="settings-inline-form">
          <select id="forex-base-select" class="settings-select-input focusable" aria-label="العملة الأساسية">
            ${m}
          </select>
          <span style="font-size:13px;color:var(--text-secondary);font-weight:700;">مقابل</span>
          <select id="forex-quote-select" class="settings-select-input focusable" aria-label="عملة المقابل">
            ${h}
          </select>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="add-custom-forex-pair">
            + إضافة الزوج
          </button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">إضافة أو إزالة سلع ومؤشرات عالمية بالعربية:</div>
        <div class="modal-tabs-strip">
          ${ee.map(e=>{let t=s.some(t=>t.id===e.id);return`
              <button
                type="button"
                class="modal-tab-btn focusable ${t?`is-active`:``}"
                data-modal-action="toggle-forex-commodity"
                data-item-id="${e.id}"
              >
                ${t?`✓ `:`+ `}${M(e.label)}
              </button>
            `}).join(``)}
        </div>
        <div class="settings-reorder-list">${_||`<div style="font-size:13px;color:var(--text-muted);padding:4px 2px;">لا توجد أزواج مضافة حالياً</div>`}</div>
      </div>
    `}else if(A.id===`fonts`){let e=n.fontUi||`tajawal`,t=n.fontSacred||`amiri`,r=n.fontClock||`tajawal`,i=Math.round(Number(n.fontScale??1)*100),a=Number(n.fontWeightMode??400),o=oe.find(t=>t.id===e)||oe[0],s=se.find(e=>e.id===t)||se[0],c=ce.find(e=>e.id===r)||ce[0];j=`
      <div class="settings-group-block">
        <div class="settings-group-title">معاينة حيّة للخطوط المختارة</div>
        <div class="font-preview-card">
          <div style="font-family:${o.css};font-size:${Math.round(i/100*16)}px;font-weight:${Math.max(500,a)};color:var(--text-primary);">
            نموذج خط الواجهة: ${M(O.cityName)} · مواقيت الصلاة والأخبار العاجلة
          </div>
          <div style="font-family:${s.css};font-size:${Math.round(i/100*20)}px;color:var(--text-primary);line-height:1.8;">
            ${ri(`﴿وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ﴾`)}
          </div>
          <div style="display:flex;align-items:center;justify-content:space-between;gap:12px;">
            <span style="font-size:12.5px;color:var(--text-muted);">خط الساعة الرئيسية وشاشة التوقف:</span>
            <span style="font-family:${c.css};font-size:28px;font-weight:700;color:var(--accent-color);font-variant-numeric:tabular-nums;" dir="ltr">
              ${M(et||`12:45`)}
            </span>
          </div>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">1. خط الواجهة العام (القوائم، البطاقات، الشريط العلوي والمتحرك)</div>
        <div class="font-option-grid">
          ${oe.map(t=>`
            <button
              type="button"
              class="font-option-btn focusable ${e===t.id?`is-active`:``}"
              style="font-family:${t.css};"
              data-modal-action="set-font-ui"
              data-font-id="${t.id}"
            >
              <span style="font-size:14px;font-weight:700;">${M(t.label)}</span>
              <span style="font-size:12px;color:var(--text-secondary);">${M(t.sample)}</span>
            </button>
          `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">2. خط الآيات القرآنية والأحاديث والمصحف</div>
        <div class="font-option-grid">
          ${se.map(e=>`
            <button
              type="button"
              class="font-option-btn focusable ${t===e.id?`is-active`:``}"
              style="font-family:${e.css};"
              data-modal-action="set-font-sacred"
              data-font-id="${e.id}"
            >
              <span style="font-size:14px;font-weight:700;">${M(e.label)}</span>
              <span style="font-size:13.5px;color:var(--accent-color);">${M(e.sample)}</span>
            </button>
          `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">3. خط الساعة الرئيسية وشاشة التوقف</div>
        <div class="modal-tabs-strip">
          ${ce.map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${r===e.id?`is-active`:``}"
              style="font-family:${e.css};"
              data-modal-action="set-font-clock"
              data-font-id="${e.id}"
            >
              ${M(e.label)}
            </button>
          `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">4. حجم وسماكة الخط العام</div>
          <div class="settings-counter-pill">الحجم: ${i}% · السماكة: ${a}</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="font-scale-down">تصغير الخط (-5%)</button>
          <button type="button" class="modal-tab-btn focusable ${i===100?`is-active`:``}" data-modal-action="font-scale-reset">الحجم القياسي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="font-scale-up">تكبير الخط (+5%) · حد 125%</button>
          <button type="button" class="modal-tab-btn focusable ${a===400?`is-active`:``}" data-modal-action="set-font-weight" data-weight="400">وزن عادي</button>
          <button type="button" class="modal-tab-btn focusable ${a===500?`is-active`:``}" data-modal-action="set-font-weight" data-weight="500">وزن متوسط</button>
          <button type="button" class="modal-tab-btn focusable ${a===700?`is-active`:``}" data-modal-action="set-font-weight" data-weight="700">وزن سميك</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="reset-fonts">استعادة الافتراضي</button>
        </div>
      </div>
    `}else if(A.id===`radioWorship`){let e=rt.find(e=>e.id===n.radioStationId)||rt[0]||w[0],t=Math.round(Number(n.radioVolume??.8)*100),a=n.radioPlaybackScope||`both`,o=n.radioCatalogTab||`general`,s=String(n.radioSearchQuery||``).trim().toLowerCase(),c=Array.isArray(n.favoriteRadioIds)?n.favoriteRadioIds:[],l=rt.filter(e=>e.group===`general`),u=rt.filter(e=>e.group===`local`),d=rt.filter(e=>e.group===`reciters`),f=rt.filter(e=>e.group===`custom`),p=rt.filter(e=>c.includes(e.id)),m=l;s?m=rt.filter(e=>String(e.name||``).toLowerCase().includes(s)||String(e.city||``).toLowerCase().includes(s)||String(e.category||``).toLowerCase().includes(s)):o===`local`?m=u:o===`reciters`?m=d:o===`favorites`&&(m=[...p,...f.filter(e=>!c.includes(e.id))]);let h=[{id:`both`,label:`في الرئيسية وشاشة التوقف معاً`},{id:`screensaver`,label:`في شاشة التوقف فقط`},{id:`main`,label:`في الشاشة الرئيسية فقط`},{id:`off`,label:`إيقاف الإذاعة`}],g=n.adhanEnabled===!1?`off`:n.adhanScope||`both`;n.adhanAutoPlay;let _=n.adhanPlayMode===`snippet`?`snippet`:`full`,v=Number(n.adhanSnippetSeconds??25),y=!!n.adhanReminderEnabled,b=Number(n.adhanReminderMinutes??10),x=!!n.adhanReminderSound,ee=!!n.adhanDuaEnabled,te=Math.round(Number(n.adhanVolume??.8)*100),S=Math.round(Number(n.adhanDuckLevel??.1)*100),ne=n.selectedAdhanId||de[0].id,re=de.find(e=>e.id===ne)||de[0],C=n.selectedFajrAdhanId||fe[0].id,ie=fe.find(e=>e.id===C)||fe[0],ae=String(n.prayerMethod||`auto`),oe=D(O.countryCode||`PS`),se=he.find(e=>e.id===String(oe.method||3))||he[1],ce=he.find(e=>e.id===ae)||he[0],le=ae===`auto`?`تلقائي: ${se.label}`:ce.label,ue=n.adhanPrayerModes&&typeof n.adhanPrayerModes==`object`?n.adhanPrayerModes:{fajr:`full`,dhuhr:`full`,asr:`full`,maghrib:`full`,isha:`full`},pe=[{id:`fajr`,label:`الفجر`},{id:`dhuhr`,label:`الظهر`},{id:`asr`,label:`العصر`},{id:`maghrib`,label:`المغرب`},{id:`isha`,label:`العشاء`}],ge={full:`كامل`,snippet:`مقطع`,silent:`صامت`,off:`إيقاف`},T=n.prayerOffsets&&typeof n.prayerOffsets==`object`?n.prayerOffsets:{fajr:0,sunrise:0,dhuhr:0,asr:0,maghrib:0,isha:0},_e=[{id:`fajr`,label:`الفجر`},{id:`sunrise`,label:`الشروق`},{id:`dhuhr`,label:`الظهر`},{id:`asr`,label:`العصر`},{id:`maghrib`,label:`المغرب`},{id:`isha`,label:`العشاء`}],tt=_e.some(e=>Number(T[e.id]||0)!==0),nt=Array.isArray(n.adhanHistoryLog)?n.adhanHistoryLog:[],E=String(n.adhanSubPanel||`main`),at=m.length===0?`<div style="font-size:13px;color:var(--text-muted);padding:8px 2px;">
            ${o===`favorites`?`لم تضف إذاعات لقائمتك المفضلة بعد — اضغط "☆ مفضلة" بجانب أي إذاعة أو قارئ لإضافته هنا.`:`لا توجد محطات مطابقة لبحثك — جرّب كلمة أخرى أو اضغط جلب محطات البلد/القرّاء.`}
          </div>`:`<div class="radio-station-compact-list">
            ${m.map(t=>{let r=t.id===e.id,i=r&&n.radioPlaying,a=c.includes(t.id);return`
                  <div class="radio-station-compact-card ${r?`is-active`:``}">
                    <div style="display:flex;flex-direction:column;gap:2px;min-width:0;flex:1;">
                      <span style="font-size:13.5px;font-weight:700;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">
                        ${M(t.name)}
                      </span>
                      <span style="font-size:11.5px;color:var(--text-muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">
                        ${M(t.city)} · ${M(t.category)}
                      </span>
                    </div>
                    <div style="display:flex;align-items:center;gap:5px;flex-shrink:0;">
                      <button
                        type="button"
                        class="settings-mini-btn focusable ${r?`is-active`:``}"
                        data-modal-action="select-radio-station"
                        data-station-id="${M(t.id)}"
                      >
                        ${i?`يبث الآن`:r?`مختارة`:`تشغيل`}
                      </button>
                      <button
                        type="button"
                        class="settings-mini-btn focusable ${a?`is-active`:``}"
                        data-modal-action="toggle-radio-favorite"
                        data-station-id="${M(t.id)}"
                        title="إضافة أو إزالة من قائمتي المفضلة"
                      >
                        ${a?`★`:`☆`}
                      </button>
                    </div>
                  </div>
                `}).join(``)}
          </div>`;j=`
      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">1. مشغّل الإذاعة المباشرة (الزر العلوي للتشغيل والإيقاف السريع)</div>
          <div class="settings-counter-pill">${M(e.name)} · ${M(me)} · ${t}%</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.radioPlaying?`is-active`:``}" data-modal-action="toggle-radio">
            ${n.radioPlaying?`إيقاف البث الآن`:`تشغيل المحطة المختارة`}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="radio-vol-down">خفض الصوت (-15%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="radio-vol-up">رفع الصوت (+15%)</button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">أين تعمل الإذاعة تلقائياً:</div>
        <div class="modal-tabs-strip">
          ${h.map(e=>`
              <button
                type="button"
                class="modal-tab-btn focusable ${a===e.id?`is-active`:``}"
                data-modal-action="set-radio-scope"
                data-scope="${e.id}"
              >
                ${e.label}
              </button>
            `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">2. الإذاعات المحلية لـ ${M(O.countryName)} وقرّاء القرآن المشهورون</div>
          <div class="settings-counter-pill">إجمالي المتاح: ${rt.length} محطة وقارئ</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${o===`general`&&!s?`is-active`:``}" data-modal-action="set-radio-catalog-tab" data-tab="general">
            الإذاعات العامة والقرآنية (${l.length})
          </button>
          <button type="button" class="modal-tab-btn focusable ${o===`local`&&!s?`is-active`:``}" data-modal-action="set-radio-catalog-tab" data-tab="local">
            إذاعات ${M(O.countryName)} (${u.length})
          </button>
          <button type="button" class="modal-tab-btn focusable ${o===`reciters`&&!s?`is-active`:``}" data-modal-action="set-radio-catalog-tab" data-tab="reciters">
            قرّاء القرآن المشهورون (${d.length})
          </button>
          <button type="button" class="modal-tab-btn focusable ${o===`favorites`&&!s?`is-active`:``}" data-modal-action="set-radio-catalog-tab" data-tab="favorites">
            قائمتي المفضلة (${p.length})
          </button>
        </div>
        <div class="settings-inline-form">
          <input
            type="text"
            id="radio-search-input"
            class="settings-text-input focusable"
            placeholder="ابحث عن قارئ أو إذاعة محلية..."
            value="${M(n.radioSearchQuery||``)}"
          />
          <button type="button" class="modal-tab-btn focusable" data-modal-action="load-more-local-radios">
            جلب محليات ${M(O.countryName)}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="load-all-reciters">
            توسيع قائمة القراء (177+)
          </button>
        </div>
        ${at}
        <div class="settings-inline-form" style="margin-top:4px;">
          <input
            type="text"
            id="custom-radio-name-input"
            class="settings-text-input focusable"
            placeholder="اسم إذاعة جديدة تريد إضافتها..."
            value="${M(n.draftCustomRadioName||``)}"
          />
          <input
            type="text"
            id="custom-radio-url-input"
            class="settings-text-input focusable"
            placeholder="رابط البث المباشر (https://...)"
            value="${M(n.draftCustomRadioUrl||``)}"
          />
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="add-custom-radio">
            + إضافة إذاعة
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">3. الأذان والصلاة (مربوط بدقة بموقع: ${M(O.cityName)} · ${M(O.countryName)})</div>
          <div class="settings-counter-pill">
            ${g===`off`?`متوقف`:`يعمل · التالي: ${i.prayer.name} ${M(i.prayer.adhan)}`} · ${M(et)} · ${st?`الصوت التلقائي جاهز`:`اضغط أي زر لتفعيل الصوت`}
          </div>
        </div>

        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${E===`main`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="main">
            الإعدادات الأساسية
          </button>
          <button type="button" class="modal-tab-btn focusable ${E===`prayers`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="prayers">
            الصلوات الخمس
          </button>
          <button type="button" class="modal-tab-btn focusable ${E===`muezzin`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="muezzin">
            صوت المؤذن (${de.length})
          </button>
          <button type="button" class="modal-tab-btn focusable ${E===`fajr`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="fajr">
            صوت أذان الفجر
          </button>
          <button type="button" class="modal-tab-btn focusable ${E===`method`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="method">
            طريقة الحساب
          </button>
          <button type="button" class="modal-tab-btn focusable ${E===`adjust`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="adjust">
            تعديل الأوقات${tt?` (معدّل)`:``}
          </button>
          <button type="button" class="modal-tab-btn focusable ${E===`log`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="log">
            سجل الأذان (${nt.length})
          </button>
        </div>

        ${E===`prayers`?`
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
              <span style="font-size:12.5px;color:var(--text-secondary);">اضغط على أي صلاة لتبديل وضعها (كامل ← مقطع ← صامت ← إيقاف):</span>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="set-all-prayers-full">
                الصلوات الخمس: الأذان كاملاً
              </button>
            </div>
            <div class="modal-tabs-strip">
              ${pe.map(e=>{let t=ue[e.id]||`full`;return`
                  <button
                    type="button"
                    class="modal-tab-btn focusable ${t===`off`?``:`is-active`}"
                    data-modal-action="cycle-adhan-prayer-mode"
                    data-prayer-id="${e.id}"
                  >
                    ${e.label}: ${ge[t]||`كامل`}
                  </button>
                `}).join(``)}
            </div>
            <div style="font-size:12.5px;color:var(--text-secondary);">مدة المقطع القصير (عند اختيار مقطع):</div>
            <div class="modal-tabs-strip">
              <button type="button" class="modal-tab-btn focusable ${_===`full`?`is-active`:``}" data-modal-action="set-adhan-play-mode" data-mode="full">
                الافتراضي: الأذان كاملاً
              </button>
              <button type="button" class="modal-tab-btn focusable ${_===`snippet`?`is-active`:``}" data-modal-action="set-adhan-play-mode" data-mode="snippet">
                الافتراضي: مقطع (${v} ث)
              </button>
              ${[15,25,40].map(e=>`
                <button type="button" class="modal-tab-btn focusable ${v===e?`is-active`:``}" data-modal-action="set-adhan-snippet-sec" data-sec="${e}">
                  ${e} ث
                </button>
              `).join(``)}
            </div>
          `:E===`muezzin`?`
            <div style="font-size:12.5px;color:var(--text-secondary);">صوت المؤذن (أذان ويكيميديا كومنز والشيخ أحمد الحداد في رأس القائمة):</div>
            <div class="radio-station-compact-list" style="max-height:250px;">
              ${de.map(e=>`
                <button
                  type="button"
                  class="radio-station-compact-card focusable ${ne===e.id?`is-active`:``}"
                  data-modal-action="select-adhan-voice"
                  data-adhan-id="${e.id}"
                >
                  <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                    <span style="font-size:13px;font-weight:700;">${M(e.name)}</span>
                    <span style="font-size:11.5px;color:var(--text-muted);">${M(e.muezzin)} · ${M(e.city)}</span>
                  </div>
                  <span class="radio-status-badge">${ne===e.id?`مختار`:`اختيار`}</span>
                </button>
              `).join(``)}
            </div>
          `:E===`fajr`?`
            <div style="font-size:12.5px;color:var(--text-secondary);">صوت أذان الفجر (مخصص لنداء «الصلاة خير من النوم» عند صلاة الفجر):</div>
            <div class="radio-station-compact-list" style="max-height:240px;">
              ${fe.map(e=>`
                <button
                  type="button"
                  class="radio-station-compact-card focusable ${C===e.id?`is-active`:``}"
                  data-modal-action="select-fajr-adhan-voice"
                  data-adhan-id="${e.id}"
                >
                  <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                    <span style="font-size:13px;font-weight:700;">${M(e.name)}</span>
                    <span style="font-size:11.5px;color:var(--text-muted);">${M(e.muezzin)} · ${M(e.city)}</span>
                  </div>
                  <span class="radio-status-badge">${C===e.id?`مختار`:`اختيار`}</span>
                </button>
              `).join(``)}
            </div>
          `:E===`method`?`
            <div style="font-size:12.5px;color:var(--text-secondary);">طريقة الحساب لمواقيت الصلاة (الحالية: ${M(le)}):</div>
            <div class="radio-station-compact-list" style="max-height:250px;">
              ${he.map(e=>{let t=e.id===`auto`?`تلقائي: ${se.label}`:e.label;return`
                <button
                  type="button"
                  class="radio-station-compact-card focusable ${ae===e.id?`is-active`:``}"
                  data-modal-action="set-prayer-method"
                  data-method-id="${e.id}"
                >
                  <span style="font-size:13.5px;font-weight:700;">${M(t)}</span>
                  <span class="radio-status-badge">${ae===e.id?`مختارة`:`اختيار`}</span>
                </button>
              `}).join(``)}
            </div>
          `:E===`adjust`?`
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
              <span style="font-size:12.5px;color:var(--text-secondary);">تعديل الأوقات يدوياً بالدقائق (لتطابق مسجدك المحلي بدقة تامة):</span>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="reset-prayer-offsets">
                بدون تعديل (تصفير الكل)
              </button>
            </div>
            <div class="radio-station-compact-list" style="max-height:245px;">
              ${_e.map(e=>{let t=Number(T[e.id]||0),n=(r?.prayers||[]).find(t=>t.id===e.id)?.adhan||``,i=t===0?`0 د`:t>0?`+${t} د`:`${t} د`;return`
                  <div class="radio-station-compact-card">
                    <div style="display:flex;flex-direction:column;gap:2px;">
                      <span style="font-size:13.5px;font-weight:700;">${e.label} (${M(n)})</span>
                      <span style="font-size:11.5px;color:var(--text-muted);">التعديل: ${i}</span>
                    </div>
                    <div style="display:flex;align-items:center;gap:6px;">
                      <button type="button" class="settings-mini-btn focusable" data-modal-action="adjust-prayer-offset" data-prayer-id="${e.id}" data-delta="-1">-1 د</button>
                      <button type="button" class="settings-mini-btn focusable" data-modal-action="adjust-prayer-offset" data-prayer-id="${e.id}" data-delta="1">+1 د</button>
                    </div>
                  </div>
                `}).join(``)}
            </div>
          `:E===`log`?`
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
              <span style="font-size:12.5px;color:var(--text-secondary);">سجل الأذان (آخر عشرة أذانات وما حدث في كل منها):</span>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="clear-adhan-log">مسح السجل</button>
            </div>
            ${nt.length===0?`<div style="font-size:13px;color:var(--text-muted);padding:10px 4px;">لا توجد أذانات مسجلة بعد — يمكنك الضغط على «تجربة الأذان الآن» للتحقق والتسجيل.</div>`:`<div class="radio-station-compact-list" style="max-height:245px;">
                    ${nt.map(e=>`
                      <div class="radio-station-compact-card">
                        <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                          <span style="font-size:13px;font-weight:700;">${M(e.prayerName)} (${M(e.scheduledTime)}) · ${M(e.cityName)}</span>
                          <span style="font-size:11.5px;color:var(--text-muted);">${M(e.timeLabel)} · ${M(e.modeLabel)} · ${M(e.voiceName||``)}</span>
                        </div>
                        <span class="radio-status-badge">${M(e.statusText)}</span>
                      </div>
                    `).join(``)}
                  </div>`}
          `:`
            <div style="font-size:12.5px;color:var(--text-secondary);">موضع وحالة تشغيل الأذان عند دخول الوقت:</div>
            <div class="modal-tabs-strip">
              <button type="button" class="modal-tab-btn focusable ${g===`both`?`is-active`:``}" data-modal-action="set-adhan-scope" data-scope="both">
                في الرئيسية وشاشة التوقف معاً
              </button>
              <button type="button" class="modal-tab-btn focusable ${g===`screensaver`?`is-active`:``}" data-modal-action="set-adhan-scope" data-scope="screensaver">
                في شاشة التوقف فقط
              </button>
              <button type="button" class="modal-tab-btn focusable ${g===`main`?`is-active`:``}" data-modal-action="set-adhan-scope" data-scope="main">
                في الشاشة الرئيسية فقط
              </button>
              <button type="button" class="modal-tab-btn focusable ${g===`off`?`is-active`:``}" data-modal-action="set-adhan-scope" data-scope="off">
                إيقاف الأذان
              </button>
            </div>

            <div style="font-size:12.5px;color:var(--text-secondary);">طريقة التشغيل عند دخول الوقت (لكل الصلوات الخمس):</div>
            <div class="onboarding-hint" style="margin-bottom:4px;">
              يشغّل الأذان تلقائياً عند دخول الوقت. إذا منع المتصفح أو النظام التشغيل التلقائي قبل أي لمسة على الشاشة فسيظهر إشعار بزر تشغيل — اضغط أي زر مرة واحدة بعد التشغيل لتفعيل الصوت تلقائياً لبقية الأوقات.
            </div>

            <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
              <span style="font-size:12.5px;color:var(--text-secondary);">مستوى صوت الأذان (${te}%) وحد الصوت عند الأذان (${S===0?`كتم الصوت`:`${S}%`}):</span>
              <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
                <button type="button" class="settings-mini-btn focusable" data-modal-action="adhan-vol-down">صوت الأذان -10%</button>
                <button type="button" class="settings-mini-btn focusable" data-modal-action="adhan-vol-up">صوت الأذان +10%</button>
                ${[0,10,20,30].map(e=>`
                  <button type="button" class="settings-mini-btn focusable ${S===e?`is-active`:``}" data-modal-action="set-adhan-duck" data-pct="${e}">
                    حد الصوت: ${e===0?`كتم`:`${e}%`}
                  </button>
                `).join(``)}
              </div>
            </div>

            <div style="font-size:12.5px;color:var(--text-secondary);">تذكير قبل الأذان ودعاء بعد الأذان:</div>
            <div class="modal-tabs-strip">
              <button type="button" class="modal-tab-btn focusable ${y?`is-active`:``}" data-modal-action="toggle-adhan-reminder">
                تذكير قبل الأذان: ${y?`قبل ${b} د`:`متوقف`}
              </button>
              ${[5,10,15,20,30].map(e=>`
                <button type="button" class="modal-tab-btn focusable ${b===e?`is-active`:``}" data-modal-action="set-adhan-reminder-min" data-min="${e}">
                  ${e} د
                </button>
              `).join(``)}
              <button type="button" class="modal-tab-btn focusable ${x?``:`is-active`}" data-modal-action="toggle-adhan-reminder-sound">
                التذكير: ${x?`شريط + نغمة تنبيه`:`شريط على الشاشة فقط`}
              </button>
              <button type="button" class="modal-tab-btn focusable ${ee?`is-active`:``}" data-modal-action="toggle-adhan-dua">
                دعاء بعد الأذان: ${ee?`مُفعّل`:`متوقف`}
              </button>
            </div>

            <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;margin-top:4px;">
              <span style="font-size:12.5px;color:var(--text-secondary);">
                المؤذن: ${M(re.name)} · الفجر: ${M(ie.name)} · الحساب: ${M(le)}
              </span>
              <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
                <button type="button" class="modal-tab-btn focusable ${it?`is-active`:``}" data-modal-action="${it?`stop-adhan`:`test-adhan`}">
                  ${it?`إيقاف التجربة (${M(ot)})`:`تجربة الأذان الآن`}
                </button>
                <button type="button" class="modal-tab-btn focusable" data-modal-action="test-fajr-adhan">
                  تجربة أذان الفجر
                </button>
                <button type="button" class="modal-tab-btn focusable" data-modal-action="test-adhan-reminder">
                  تجربة إشعار التذكير
                </button>
                <button type="button" class="modal-tab-btn focusable" data-modal-action="request-overlay-permission">
                  السماح بالعرض فوق التطبيقات
                </button>
                <button type="button" class="modal-tab-btn focusable" data-modal-action="check-overlay-permission">
                  فحص إذن النافذة
                </button>
                <button type="button" class="modal-tab-btn focusable" data-modal-action="open-app-info-settings">
                  معلومات التطبيق (الأذونات)
                </button>
              </div>
            </div>
            <div class="radio-station-compact-list" style="max-height:175px;">
              ${de.map(e=>`
                <button
                  type="button"
                  class="radio-station-compact-card focusable ${ne===e.id?`is-active`:``}"
                  data-modal-action="select-adhan-voice"
                  data-adhan-id="${e.id}"
                >
                  <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                    <span style="font-size:13px;font-weight:700;">${M(e.name)}</span>
                    <span style="font-size:11.5px;color:var(--text-muted);">${M(e.muezzin)} · ${M(e.city)}</span>
                  </div>
                  <span class="radio-status-badge">${ne===e.id?`مختار`:`اختيار`}</span>
                </button>
              `).join(``)}
            </div>
          `}
      </div>
    `}else if(A.id===`notifications`){let e=n.notificationsEnabled!==!1,t=Number(n.notifLeadDays??1),r=Number(n.notifLeadHours??0),i=Number(n.notifRepeatCount??2),a=Number(n.notifRepeatEveryMinutes??30),o=Number(n.notifTasksReminderHour??20),s=!!n.notifQuietEnabled,c=Number(n.notifQuietStart??23),l=Number(n.notifQuietEnd??7),u=n.notifSound!==!1,d=[{flag:`notifTasks`,label:`⏰ التذكيرات والمهام اليومية`,active:n.notifTasks!==!1},{flag:`notifBirthdays`,label:`🎂 أعياد الميلاد القادمة`,active:n.notifBirthdays!==!1},{flag:`notifNational`,label:`🏳️ المناسبات الوطنية`,active:n.notifNational!==!1},{flag:`notifGlobal`,label:`🌍 المناسبات العالمية`,active:n.notifGlobal!==!1},{flag:`notifIslamic`,label:`🕌 المناسبات الدينية`,active:n.notifIslamic!==!1}],f=d.filter(e=>e.active).length,p=[];n.notifBirthdays!==!1&&pt(n.birthdays||[],O.timeZone).slice(0,2).forEach(e=>{p.push({label:`عيد ميلاد ${e.name}`,meta:`${e.dateLabel} · ${e.countdownLabel}`,days:e.daysLeft})}),n.notifNational!==!1&&ft(O.countryCode,O.countryName,O.timeZone).slice(0,2).forEach(e=>{p.push({label:e.name,meta:`${e.gregDateLabel} · ${e.countdownLabel}`,days:e.daysLeft})}),n.notifGlobal!==!1&&dt(O.timeZone).slice(0,2).forEach(e=>{p.push({label:e.name,meta:`${e.gregDateLabel} · ${e.countdownLabel}`,days:e.daysLeft})}),n.notifIslamic!==!1&&ut(O.timeZone).slice(0,2).forEach(e=>{p.push({label:e.name,meta:`${e.gregDateLabel} · ${e.countdownLabel}`,days:e.daysLeft})}),p.sort((e,t)=>e.days-t.days);let m=p.slice(0,4),h=e=>`${String(e).padStart(2,`0`)}:00`,g=e=>e===0?`يوم الحدث`:e===1?`يوم واحد`:e===2?`يومان`:e<=10?`${e} أيام`:`${e} يوماً`,_=e=>e===0?`بدون ساعات`:e===1?`ساعة واحدة`:e===2?`ساعتان`:e<=10?`${e} ساعات`:`${e} ساعة`,v=e=>e===1?`مرة واحدة`:e===2?`مرتان`:e<=10?`${e} مرات`:`${e} مرة`,y=e=>e>=60?e===60?`ساعة واحدة`:e===120?`ساعتان`:`${e/60} ساعات`:`${e} دقيقة`,b=(e,t,n,r)=>`<button type="button" class="modal-tab-btn focusable ${n?`is-active`:``}" data-modal-action="set-notif-option" data-key="${e}" data-value="${t}">${r}</button>`;j=`
      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">التشغيل العام للإشعارات</div>
          <div class="settings-counter-pill">${e?`مُشغّلة · ${f} فئات`:`ملغاة بالكامل`}</div>
        </div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${e?`is-active`:``}"
            data-modal-action="toggle-notif-flag"
            data-flag="notificationsEnabled"
          >
            ${e?`✓ الإشعارات مفعّلة (اضغط للإلغاء)`:`الإشعارات ملغاة (اضغط للتفعيل)`}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${u?`is-active`:``}"
            data-modal-action="toggle-notif-flag"
            data-flag="notifSound"
          >
            نغمة التنبيه: ${u?`مُفعّلة`:`صامتة`}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="test-notification">
            إرسال إشعار تجريبي الآن
          </button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">
          تظهر الإشعارات في شريط التنبيه العلوي مع نغمة اختيارية، ويُحترم وقت ساعات الهدوء أدناه. الإلغاء العام يوقف كل الفئات فوراً.
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">فئات الإشعارات (تفعيل أو إلغاء منفرد لكل فئة)</div>
        <div class="modal-tabs-strip">
          ${d.map(e=>`
              <button
                type="button"
                class="modal-tab-btn focusable ${e.active?`is-active`:``}"
                data-modal-action="toggle-notif-flag"
                data-flag="${e.flag}"
              >
                ${e.label}: ${e.active?`مفعّلة`:`ملغاة`}
              </button>
            `).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">ساعة التذكير اليومي بالمهام والمذكرات المعلّقة:</div>
        <div class="modal-tabs-strip">
          ${[6,8,12,15,18,20,21,22].map(e=>b(`notifTasksReminderHour`,e,o===e,h(e))).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">وقت ظهور الإشعار قبل الحدث (بالأيام والساعات)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);">عدد الأيام قبل الحدث:</div>
        <div class="modal-tabs-strip">
          ${[0,1,2,3,5,7,14].map(e=>b(`notifLeadDays`,e,t===e,g(e))).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">عدد الساعات الإضافية قبل الحدث:</div>
        <div class="modal-tabs-strip">
          ${[0,1,2,3,6,12].map(e=>b(`notifLeadHours`,e,r===e,_(e))).join(``)}
        </div>
        <div class="settings-counter-pill">
          يبدأ التنبيه قبل الموعد بـ ${g(t)} و ${_(r)} (الموعد المرجعي 9:00 صباحاً من يوم الحدث)
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">عدد مرات التكرار والفاصل بين التنبيهات</div>
        <div style="font-size:12.5px;color:var(--text-secondary);">عدد مرات ظهور الإشعار للحدث نفسه:</div>
        <div class="modal-tabs-strip">
          ${[1,2,3,4,5].map(e=>b(`notifRepeatCount`,e,i===e,v(e))).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">الفاصل الزمني بين كل تكرار:</div>
        <div class="modal-tabs-strip">
          ${[10,15,30,60,120].map(e=>b(`notifRepeatEveryMinutes`,e,a===e,y(e))).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">
          يتوقف التكرار تلقائياً بعد بلوغ العدد المحدد، ويعود من جديد عند بداية نافذة الحدث التالي.
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">ساعات الهدوء (إيقاف الإشعارات مؤقتاً)</div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${s?`is-active`:``}"
            data-modal-action="toggle-notif-flag"
            data-flag="notifQuietEnabled"
          >
            ساعات الهدوء: ${s?`مفعّلة (${h(c)} — ${h(l)})`:`متوقفة`}
          </button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">تبدأ من الساعة:</div>
        <div class="modal-tabs-strip">
          ${[20,21,22,23,0].map(e=>b(`notifQuietStart`,e,c===e,h(e))).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">وتنتهي عند الساعة:</div>
        <div class="modal-tabs-strip">
          ${[5,6,7,8,9].map(e=>b(`notifQuietEnd`,e,l===e,h(e))).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">أقرب الإشعارات القادمة حسب إعداداتك</div>
        <div class="settings-reorder-list">
          ${m.length===0?`<div style="font-size:13px;color:var(--text-muted);">لا توجد مناسبات مفعّلة قريبة حالياً — فعّل فئة من الأعلى أو أضف عيد ميلاد من قسم البطاقة.</div>`:m.map(e=>`
                    <div class="settings-reorder-row">
                      <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                        <span style="font-size:14px;font-weight:600;">${M(e.label)}</span>
                        <span style="font-size:12px;color:var(--text-muted);">${M(e.meta)}</span>
                      </div>
                      <span class="settings-counter-pill">${g(e.days)}</span>
                    </div>
                  `).join(``)}
        </div>
      </div>
    `}else if(A.id===`screensaver`){let e=Number(n.screensaverTimeout??5),t=Number(n.screensaverSleepTimeout??0),r=!!(n.screensaverOledProtection??!0),i=Number(n.screensaverRotateSeconds??10),a=Number(n.screensaverFontSize??1),o=Number(n.screensaverCardAlpha??.8),s=n.screensaverClockStyle||`analog-simple`,c=Number(n.screensaverClockScale??1.1),l=Number(n.screensaverClockAlpha??0),u=n.screensaverTickerMode||`all`,d=n.screensaverShowInfobar!==!1,f=!!n.screensaverSwapLayout,p=[{id:`analog-simple`,label:`عقارب بسيطة (سهم ناعم)`},{id:`analog-classic`,label:`عقارب كلاسيكية (أرقام عربية)`},{id:`ruqaa`,label:`خط الرقعة المزخرف`},{id:`kufi`,label:`كوفي ريم الحديث`},{id:`amiri`,label:`أميري نسخي فاخر`},{id:`diwani`,label:`ثلث / ديواني مزخرف`},{id:`arabic-thin`,label:`عربي رفيع أنيق`},{id:`digital-bold`,label:`رقمي عريض عصري`},{id:`classic-balanced`,label:`كلاسيكي متوازن`},{id:`digital-modern`,label:`رقمية حديثة`},{id:`digital-wide`,label:`رقمية عريضة`},{id:`digital-arabic`,label:`رقمية بأرقام عربية`}],m=[{id:`prayer`,label:`مواقيت الصلاة`},{id:`weather`,label:`الطقس`},{id:`sacred`,label:`آية وحديث`},{id:`standings`,label:`ترتيب الدوري`},{id:`matches`,label:`جدول المباريات`},{id:`worldNews`,label:`الأخبار العالمية`},{id:`localNews`,label:`الأخبار المحلية`},{id:`techNews`,label:`الأخبار التقنية`},{id:`notes`,label:`المذكرة والمهام`},{id:`birthdays`,label:`أعياد الميلاد`}],h=Array.isArray(n.screensaverTabs)?n.screensaverTabs:[...n.enabledTabs];j=`
      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div>
            <div class="settings-group-title">1. معاينة شاشة التوقف الآن</div>
            <div style="font-size:12px;color:var(--text-secondary);margin-top:2px;">
              شاهد شاشة التوقف فوراً بتنسيقها المحيطي (مع استثناء شريط التطبيقات) لاختبار المظهر وحركة العناصر.
            </div>
          </div>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="start-screensaver-preview">
            ▶ شاهد شاشة التوقف الآن
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">2. بدء شاشة التوقف تلقائياً عند عدم الاستخدام بعد</div>
          <div class="settings-counter-pill">${e===0?`متوقفة`:`${e} دقيقة`}</div>
        </div>
        <div class="modal-tabs-strip">
          ${[1,2,5,10,15,30].map(t=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${e===t?`is-active`:``}"
              data-modal-action="set-screensaver-timeout"
              data-val="${t}"
            >
              ${t} د
            </button>
          `).join(``)}
          <button
            type="button"
            class="modal-tab-btn focusable ${e===0?`is-active`:``}"
            data-modal-action="set-screensaver-timeout"
            data-val="0"
          >
            إيقاف
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">3. إيقاف التلفاز / السكون التام بعد</div>
          <div class="settings-counter-pill">${t===0?`متوقف`:t>=60?`${t/60} ساعة`:`${t} دقيقة`}</div>
        </div>
        <div class="modal-tabs-strip">
          ${[30,60,120,240].map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${t===e?`is-active`:``}"
              data-modal-action="set-screensaver-sleep"
              data-val="${e}"
            >
              ${e>=60?`${e/60} ساعة`:`${e} د`}
            </button>
          `).join(``)}
          <button
            type="button"
            class="modal-tab-btn focusable ${t===0?`is-active`:``}"
            data-modal-action="set-screensaver-sleep"
            data-val="0"
          >
            إيقاف
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div>
            <div class="settings-group-title">4. تبديل أماكن العناصر كل ساعة (حماية شاشات OLED)</div>
            <div style="font-size:12px;color:var(--text-secondary);margin-top:2px;">
              لشاشات OLED: يبدّل مكان الساعة والبطاقة كل ساعة لمنع ثبات البكسلات والتطبيع نهائياً.
            </div>
          </div>
          <button
            type="button"
            class="modal-tab-btn focusable ${r?`is-active`:``}"
            data-modal-action="toggle-screensaver-oled"
          >
            ${r?`مُفعّل (حماية OLED نشطة)`:`متوقف`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">5. البطاقات المعروضة في شاشة التوقف ومدة التبديل</div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-bottom:6px;">مدة كل بطاقة عند التقليب:</div>
        <div class="modal-tabs-strip">
          ${[5,8,10,15,20,30].map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${i===e?`is-active`:``}"
              data-modal-action="set-screensaver-rotate-seconds"
              data-sec="${e}"
            >
              ${e} ثوانٍ
            </button>
          `).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;margin-bottom:6px;">التبويبات المسموح بتقليبها في شاشة التوقف:</div>
        <div class="modal-tabs-strip">
          ${m.map(e=>{let t=h.includes(e.id);return`
              <button
                type="button"
                class="modal-tab-btn focusable ${t?`is-active`:``}"
                data-modal-action="toggle-screensaver-tab"
                data-tab-id="${e.id}"
              >
                ${t?`✓ `:`✕ `}${e.label}
              </button>
            `}).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">6. حجم خط البطاقات وشفافيتها في شاشة التوقف</div>
          <div class="settings-counter-pill">حجم الخط: ${Math.round(a*100)}% · عتامة: ${Math.round(o*100)}%</div>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:4px;">حجم خط البطاقات:</div>
        <div class="modal-tabs-strip">
          ${[.85,1,1.15,1.3].map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${Math.abs(a-e)<.05?`is-active`:``}"
              data-modal-action="set-screensaver-font-scale"
              data-scale="${e}"
            >
              ${Math.round(e*100)}%
            </button>
          `).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:6px;">شفافية البطاقات:</div>
        <div class="modal-tabs-strip">
          ${[.35,.5,.65,.8,.95].map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${Math.abs(o-e)<.05?`is-active`:``}"
              data-modal-action="set-screensaver-card-alpha"
              data-alpha="${e}"
            >
              ${Math.round(e*100)}%
            </button>
          `).join(``)}
          <button
            type="button"
            class="modal-tab-btn focusable ${o===0?`is-active`:``}"
            data-modal-action="set-screensaver-card-alpha"
            data-alpha="0"
          >
            بدون ضبابية (إطارات فقط)
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">7. شكل وحجم وشفافية الساعة في شاشة التوقف</div>
          <div class="settings-counter-pill">${p.find(e=>e.id===s)?.label||`عقارب`}</div>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:4px;">شكل الساعة:</div>
        <div class="modal-tabs-strip">
          ${p.map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${s===e.id?`is-active`:``}"
              data-modal-action="set-screensaver-clock-style"
              data-style="${e.id}"
            >
              ${e.label}
            </button>
          `).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:6px;">حجم الساعة:</div>
        <div class="modal-tabs-strip">
          ${[.8,1,1.2,1.4].map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${Math.abs(c-e)<.05?`is-active`:``}"
              data-modal-action="set-screensaver-clock-scale"
              data-scale="${e}"
            >
              ${Math.round(e*100)}%
            </button>
          `).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:6px;">شفافية الساعة:</div>
        <div class="modal-tabs-strip">
          ${[0,.2,.4,.6].map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${Math.abs(l-e)<.05?`is-active`:``}"
              data-modal-action="set-screensaver-clock-alpha"
              data-alpha="${e}"
            >
              ${e===0?`افتراضي (0%)`:`${Math.round(e*100)}%`}
            </button>
          `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">8. مكان البطاقة والساعة في شاشة التوقف</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;">
          الافتراضي: الساعة يسار الشاشة والبطاقة يمينها. استخدم الزر لعكس المكانين.
        </div>
        <div class="modal-tabs-strip" style="margin-top:8px;">
          <button
            type="button"
            class="modal-tab-btn focusable ${f?`is-active`:``}"
            data-modal-action="toggle-screensaver-layout"
          >
            تبديل مكان البطاقة والساعة: ${f?`البطاقة يسار · الساعة يمين`:`الساعة يسار · البطاقة يمين`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">9. الشريط السفلي وشريط المعلومات والخلفية في شاشة التوقف</div>
        <div style="font-size:12.5px;color:var(--text-secondary);">الشريط السفلي المتحرك في شاشة التوقف:</div>
        <div class="modal-tabs-strip">
          ${[{id:`markets`,label:`الأسواق فقط`},{id:`news`,label:`الأخبار فقط`},{id:`all`,label:`الكل (الأسواق والأخبار)`},{id:`hidden`,label:`إخفاء`}].map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${u===e.id?`is-active`:``}"
              data-modal-action="set-screensaver-ticker-mode"
              data-mode="${e.id}"
            >
              ${e.label}
            </button>
          `).join(``)}
        </div>
        <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;margin-top:8px;">
          <span style="font-size:12.5px;color:var(--text-secondary);">شريط المعلومات المختصر (المواقيت والمهام):</span>
          <button
            type="button"
            class="modal-tab-btn focusable ${d?`is-active`:``}"
            data-modal-action="toggle-screensaver-infobar"
          >
            شريط المعلومات في شاشة التوقف: ${d?`مُفعّل`:`مخفي`}
          </button>
        </div>
        <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;margin-top:8px;">
          <span style="font-size:12.5px;color:var(--text-secondary);">صوت الأذان في شاشة التوقف:</span>
          <span class="settings-counter-pill" style="color:var(--accent-color);">
            مربوط بإعدادات العبادة والأذان · يُرفع الأذان تلقائياً مع خفض الصوت المحيطي
          </span>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">إطار وشفافية كبسولة الطقس في شاشة التوقف</div>
          <div class="settings-counter-pill">سمك الإطار: ${n.weatherBorderThickness??1.5}px · شفافية: ${Math.round((n.weatherBgAlpha??.62)*100)}%</div>
        </div>
                  <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;margin-bottom:6px;">سمك إطار كبسولة الطقس (0 - 3px):</div>
          <div class="modal-tabs-strip">
            ${[0,.5,1,1.5,2,2.5,3].map(e=>`
              <button
                type="button"
                class="modal-tab-btn focusable ${Math.abs((n.weatherBorderThickness??1.5)-e)<.26?`is-active`:``}"
                data-modal-action="set-weather-border-thickness"
                data-thickness="${e}"
              >
                ${e===0?`0`:e+`px`}
              </button>
            `).join(``)}
          </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;margin-bottom:6px;">شفافية خلفية كبسولة الطقس (0% - 100%):</div>
        <div class="modal-tabs-strip">
          ${[0,.25,.5,.75,1].map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${Math.abs((n.weatherBgAlpha??.62)-e)<.13?`is-active`:``}"
              data-modal-action="set-weather-bg-alpha"
              data-alpha="${e}"
            >
              ${Math.round(e*100)}%
            </button>
          `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">10. مصدر المعلومات في شاشة التوقف</div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-bottom:8px;">اختر «مثل الرئيسية» لتستخدم نفس الخانات، أو «مخصص» لاختيار أنواع خاصة.</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n.screensaverInfoSource===`custom`?``:`is-active`}" data-modal-action="set-screensaver-info-source" data-source="main">
            مثل الرئيسية
          </button>
          <button type="button" class="modal-tab-btn focusable ${n.screensaverInfoSource===`custom`?`is-active`:``}" data-modal-action="set-screensaver-info-source" data-source="custom">
            مخصص
          </button>
        </div>
        ${n.screensaverInfoSource===`custom`?`
          <div style="margin-top:8px;">
            ${(()=>{let e=[{id:`prayer`,label:`الصلاة القادمة`},{id:`islamicEvents`,label:`المناسبات الدينية`},{id:`match`,label:`المباريات`},{id:`notes`,label:`المهام`},{id:`birthdays`,label:`أعياد الميلاد`},{id:`nationalEvents`,label:`الوطنية`},{id:`globalEvents`,label:`العالمية`},{id:`weather`,label:`الطقس`}],t=[`المكان الأول`,`المكان الثاني`,`المكان الثالث`];return(Array.isArray(n.screensaverSlots)?n.screensaverSlots:[]).map((n,r)=>`
                <div class="settings-slot-row">
                  <span class="settings-slot-badge">${t[r]||`خانة ${r+1}`}</span>
                  <select class="settings-select-input settings-slot-select focusable" data-ss-slot-idx="${r}" aria-label="${t[r]}">
                    ${e.map(e=>`<option value="${e.id}" ${n.type===e.id?`selected`:``}>${e.label}</option>`).join(``)}
                  </select>
                  <div class="settings-reorder-controls">
                    <button type="button" class="settings-mini-btn focusable" data-modal-action="set-screensaver-slot" data-slot-idx="${r}">تطبيق</button>
                    <button type="button" class="settings-mini-btn focusable ${n.visible===!1?``:`is-active`}" data-modal-action="toggle-screensaver-slot-vis" data-slot-idx="${r}">
                      ${n.visible===!1?`مخفية`:`ظاهرة`}
                    </button>
                  </div>
                </div>
              `).join(``)})()}
          </div>
        `:``}
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <span style="font-size:12.5px;color:var(--text-secondary);">سطر الصلاة القادمة بجانب الساعة في شاشة التوقف:</span>
          <button type="button" class="modal-tab-btn focusable ${n.screensaverShowPrayerLine===!1?``:`is-active`}" data-modal-action="toggle-screensaver-prayer-line">
            ${n.screensaverShowPrayerLine===!1?`مخفي`:`مُفعّل`}
          </button>
        </div>
      </div>
    `}else if(A.id===`backup`){let e=Array.isArray(n.selfCheckResults)?n.selfCheckResults:[];j=`
      <div class="settings-group-block">
        <div class="settings-group-title">نسخة احتياطية للإعدادات</div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-bottom:8px;">
          تنزيل ملف JSON يحتوي كل إعداداتك. استخدمه لنقلها إلى جهاز آخر أو للحفظ.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="download-settings-backup">تنزيل نسخة</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="restore-settings-backup">استعادة من ملف</button>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">إعادة ضبط</div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-bottom:8px;">
          يمسح التفضيلات ويعيد التطبيق إلى حالتها الأولى. اضغط مرتين للتأكيد.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="reset-all-settings">إعادة ضبط كل الإعدادات</button>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">فحص داخلي</div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-bottom:8px;">
          يفحص التخزين، العناصر، الأذان، والجهاز، ويعرض النتيجة.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="run-self-check">تشغيل الفحص</button>
        </div>
        <div style="margin-top:10px;">${e.length?e.map(e=>`
        <div style="display:flex;justify-content:space-between;gap:10px;padding:6px 0;border-bottom:1px solid rgba(255,255,255,.06);">
          <span>${e.ok?`✅`:`❌`} ${M(e.label)}</span>
          <span style="color:var(--text-secondary);font-size:12px;">${M(e.detail)}</span>
        </div>`).join(``):`<div style="font-size:12.5px;color:var(--text-secondary);">اضغط «تشغيل الفحص» لعرض النتائج.</div>`}</div>
      </div>
    `}else A.id===`setup`?j=`
      <div class="settings-group-block">
        <div class="settings-group-title">الإعداد الكامل (Full Setup عبر ADB المحلي)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-bottom:8px;">
          يتطلب تفعيل تصحيح USB (USB debugging) على التلفاز. يُنفّذ تلقائياً ويُتيح التراجع ومؤقت أمان 300 ثانية.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="run-full-setup">جهّز كل شي</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="undo-full-setup">تراجع</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="set-default-screensaver">تعيين شاشة التوقف</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="set-default-launcher">تعيين كواجهة أساسية</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="grant-overlay-permission">منح إذن الأذان فوق التطبيقات</button>
        </div>
      </div>
    `:A.id===`device`&&(j=``);if(n.proListMode===!0){let e=A.id===`device`?`<button type="button" class="modal-tab-btn focusable is-active" data-modal-action="open-real-device-settings">فتح إعدادات الجهاز</button>`:``;return`
      ${N(`الإعدادات · تخصيص الواجهة الرئيسية`,-1,6,gt)}
      <div class="settings-split-layout">
        <aside class="settings-nav-pane" aria-label="أقسام الإعدادات الرئيسية">
          ${_n}
        </aside>
        <section class="settings-detail-pane" aria-live="polite">
          <div class="settings-detail-header">
            <div>
              <div class="settings-detail-title">${A.label}</div>
              <div class="settings-detail-link-note">مرتبط بـ: ${A.linkedArea}</div>
            </div>
            <button
              type="button"
              class="settings-link-jump-btn focusable"
              data-modal-action="focus-linked-section"
              data-section-id="${A.id}"
            >
              ${A.jumpLabel}
            </button>
          </div>
          ${j}${e}
        </section>
      </div>
    `}let tr=n.settingsView===`detail`&&A.id!==`device`,nr=tr&&j?si(j):[],rr=tr&&n.settingsGroupSec===A.id&&Number.isInteger(n.settingsGroupIdx)?Number(n.settingsGroupIdx):null,ir=rr!==null&&nr[rr]?rr:null,ar=tr&&nr.length>1&&ir===null;if(!tr){let e=hn.map((e,t)=>`
        <button
          type="button"
          class="settings-nav-item focusable"
          data-modal-action="${e.id===`device`?`open-real-device-settings`:`select-settings-section`}"
          ${e.id===`device`?``:`data-idx="${t}"`}
        >
          <span class="settings-nav-label"><span class="settings-nav-icon">${er[e.id]||`⚙️`}</span>${e.label}</span>
        </button>
      `).join(``)+`
        <button
          type="button"
          class="settings-nav-item focusable"
          data-modal-action="onboarding-open-wizard"
        >
          <span class="settings-nav-label">✨ معالج الترحيب ${n.onboardingDone===!1?`(لم يكتمل)`:`(إعادة)`}</span>
        </button>
      `;return`
      ${N(`الإعدادات`,-1,6,gt)}
      <div class="settings-accordion-list ${n.gridListMode===!0?`is-grid-list`:n.simpleListMode===!0?`is-simple-list`:`is-pro-list`}" aria-label="أقسام الإعدادات">
        ${e}
      </div>
    `}let or=A.id===`device`?`<button type="button" class="modal-tab-btn focusable is-active" data-modal-action="open-real-device-settings">فتح إعدادات الجهاز</button>`:``,sr=`<span class="settings-nav-icon">${er[A.id]||`⚙️`}</span> ${A.label}`;if(ar)return`
      ${N(`الإعدادات`,-1,6,gt)}
      <div class="settings-detail-view">
        <button type="button" class="settings-back-btn focusable" data-modal-action="settings-back">◀ رجوع</button>
        <div class="settings-detail-title">${sr}</div>
        <div class="settings-group-list ${n.gridListMode===!0?`is-grid`:``}" aria-label="عناوين ${M(A.label)}">
          ${nr.map((e,t)=>`
            <button
              type="button"
              class="settings-group-item focusable ${t===n.settingsLastGroup?`is-last`:``}"
              data-modal-action="select-settings-group"
              data-group="${t}"
              data-section-id="${A.id}"
            >
              <span class="settings-group-item-label">${M(e.title)}</span>
              <span class="settings-group-item-count">${e.count>0?`${e.count} خيار`:`معلومات`}</span>
            </button>
          `).join(``)}
        </div>
      </div>
    `;let cr=ir===null?null:nr[ir],lr=cr?cr.html:j;return`
    ${N(`الإعدادات`,-1,6,gt)}
    <div class="settings-detail-view">
      <button type="button" class="settings-back-btn focusable" data-modal-action="settings-back">◀ رجوع</button>
      <div class="settings-detail-title">${sr}</div>
      ${cr?`<div class="settings-group-crumb">${M(cr.title)}</div>`:``}
      <div class="settings-inline-body${cr?` is-single-group`:``}${cr&&cr.dense?` is-dense-grid`:``}">${lr}${or}</div>
    </div>
  `}function si(e){if(!e||typeof document>`u`)return[];let t=document.createElement(`div`);t.innerHTML=e;let n=[],r=[],i=(e,t)=>{let r=e.querySelectorAll(`.focusable`).length,i=(e.textContent||``).trim().length>=12;if(r===0&&!i)return;let a=r>=10&&!e.querySelector(`input, select, textarea`)&&!!e.querySelector(`.settings-reorder-list`);n.push({title:t,count:r,html:e.outerHTML,dense:a})},a=()=>{if(r.length===0)return;let e=document.createElement(`div`);e.className=`settings-group-block`,r.forEach(t=>e.appendChild(t)),r=[],i(e,`الخيارات العامة`)};Array.from(t.children).forEach(e=>{let t=e;if(!t.classList.contains(`settings-group-block`)){r.push(t);return}a();let n=t.querySelector(`.settings-group-title`),o=n?(n.textContent||``).trim():``;n&&o&&n.remove(),i(t,o||`الخيارات العامة`)}),a();let o=new Map;return n.forEach(e=>{let t=(o.get(e.title)||0)+1;o.set(e.title,t),t>1&&(e.title=`${e.title} (${t})`)}),n}var ci={device:`إعدادات الجهاز`,modes:`الأوضاع`,location:`الموقع`,appearance:`الخلفيات والساعة`,topbar:`الشريط العلوي`,card:`البطاقة والتبويبات`,modals:`نوافذ التوسعة`,dock:`شريط التطبيقات المفضلة`,infobar:`شريط المعلومات`,ticker:`الشريط المتحرك`,fonts:`الخطوط`,radioWorship:`الإذاعة والعبادة`,notifications:`الإشعارات`,screensaver:`شاشة التوقف`,setup:`الإعداد الكامل`,backup:`النسخ الاحتياطي والفحص`},li=[`prayer`,`imsakiyyah`,`weather`,`news`,`standings`,`matches`,`sacred`,`notes`,`birthdays`,`islamicEvents`,`nationalEvents`,`globalEvents`,`worldNews`,`localNews`,`techNews`],ui={prayer:`مواقيت اليوم`,imsakiyyah:`إمساكية رمضان`,weather:`الطقس`,news:`الأخبار`,standings:`ترتيب الدوري`,matches:`مباريات فرقك`,sacred:`آية اليوم / حديث اليوم`,notes:`المذكرة والمهام`,birthdays:`أعياد الميلاد الخاصة`,islamicEvents:`المناسبات الدينية`,nationalEvents:`المناسبات الوطنية`,globalEvents:`المناسبات العالمية`,worldNews:`الأخبار العالمية`,localNews:`الأخبار المحلية`,techNews:`الأخبار التقنية`},di=`mihwar_tv_launcher_prefs_v1`,fi=[`search`,`settings`,`apps`,`tools`,`wifi`],pi=[`mushaf`,`hadith`,`radio`,`device`],mi=.15,hi=.95,gi=.85,_i=1.15,ea=.85,ta=1.12,na=.25,ra=.95,ia=0,aa=2,oa=.5,sa=1.6,ca=.5,la=4,ua=.15,da=.95,fa=.8,pa=1.35,ma=.75,ha=1.3,ga=1,_a=1.24,eo=0,to=1.8,no=.85,ro=1.25,io={sharp:0,rounded:25,pill:60,circle:100,chamfer:15,hexagon:50,leaf:40},ao={blue:{bg:`linear-gradient(135deg, #0f172a 0%, #1d4ed8 100%)`,color:`#eff6ff`,glowRgb:`59, 130, 246`},emerald:{bg:`linear-gradient(135deg, #064e3b 0%, #059669 100%)`,color:`#ecfdf5`,glowRgb:`16, 185, 129`},crimson:{bg:`linear-gradient(135deg, #450a0a 0%, #dc2626 100%)`,color:`#fef2f2`,glowRgb:`239, 68, 68`},violet:{bg:`linear-gradient(135deg, #2e1065 0%, #7c3aed 100%)`,color:`#f5f3ff`,glowRgb:`139, 92, 246`},amber:{bg:`linear-gradient(135deg, #451a03 0%, #d97706 100%)`,color:`#fffbeb`,glowRgb:`245, 158, 11`}},oo=[`prayer`,`weather`,`notes`,`birthdays`,`islamicEvents`,`nationalEvents`,`globalEvents`,`standings`,`matches`,`sacred`,`worldNews`,`localNews`,`techNews`,`news`],so=[`prayer`,`islamicEvents`,`match`,`notes`,`birthdays`,`nationalEvents`,`globalEvents`,`weather`],co=[{id:`slot-1`,type:`prayer`,visible:!0},{id:`slot-2`,type:`islamicEvents`,visible:!0},{id:`slot-3`,type:`match`,visible:!0}],lo={markets:!0,localNews:!0,worldNews:!0,techNews:!0,sportsNews:!0},uo={worldNews:tt.worldNews.map(e=>e.id),localNews:tt.localNews.map(e=>e.id),techNews:tt.techNews.map(e=>e.id)};function P(e){return String(e||``).replace(/&/g,`&amp;`).replace(/</g,`&lt;`).replace(/>/g,`&gt;`).replace(/"/g,`&quot;`)}function fo(e){let t=String(e||``).replace(`#`,``).trim();if(t.length!==6)return`96, 178, 224`;let n=parseInt(t.slice(0,2),16),r=parseInt(t.slice(2,4),16),i=parseInt(t.slice(4,6),16);return[n,r,i].some(e=>Number.isNaN(e))?`96, 178, 224`:`${n}, ${r}, ${i}`}function po(e,t){if(!Array.isArray(e))return[...t];let n=e.filter((n,r)=>typeof n==`string`&&t.includes(n)&&e.indexOf(n)===r);for(let e of t)n.includes(e)||n.push(e);return n}var mo=new URLSearchParams(window.location.search||``),ho=!!(mo.get(`modal`)||mo.get(`onboarding`)===`1`),go=mo.get(`dream`)===`1`;ho&&document.documentElement.classList.add(`is-modal-only-activity`);try{let e=window.AndroidSettings&&typeof window.AndroidSettings.getPrefs==`function`?window.AndroidSettings.getPrefs():``;e&&localStorage.setItem(di,e)}catch{}var F=gc(),I=null,_o=!1,es=0,ts=0,ns=0,rs=!1,L=null,is=0,as=null,os=new WeakMap,ss=performance.now(),cs=`a`,ls=null,us={dominantRgb:[28,72,114],accentRgb:[96,178,224]},R=null,ds=`متوقف`,fs=!1,z=null,B=null,ps=!1,ms=!1,hs=.8,gs=.85,_s=!1,ec=!1,tc=null,nc=``,rc=!1,V=null,ic=null,ac=null,oc=``,sc={},cc=``,H=null,lc=!1,uc=0,dc=0,fc=`جاهز`,pc={},mc=null;function hc(e=`jericho`){let{country:t,city:n}=it(e);return{countryCode:t.code,countryName:t.name,cityId:n.id,cityName:n.name,lat:n.lat,lon:n.lon,timeZone:n.timeZone||t.timeZone,method:t.method,gl:t.gl,ceid:t.ceid,source:`catalog`,accuracyMeters:null}}function gc(){let e=hc(`jericho`),t={cityId:`jericho`,location:e,draftCountryCode:e.countryCode,locationSearchQuery:``,locationSearchResults:[],locationSearching:!1,locationSearchDone:!1,locationDetecting:!1,locationStatusText:``,wallpaperIdx:0,wallpaperRotateMinutes:5,autoRotateWallpapers:!0,customWallpapers:[],themeColorMode:`adaptive`,tickerAdaptiveColor:!0,colorPullDegree:1,customColorHex:`#38bdf8`,clockNumerals:`en`,clockStyle:`classic`,clockAdaptiveColor:!1,clockGradientDirection:`to-bottom`,dateFormat:`both`,adhkarAlpha:.78,screensaverDateFormat:`both`,screensaverAdhkarAlpha:.78,pageBgTheme:`adaptive`,pageBgCustomHex:`#0e1524`,activeTabIdx:0,tabOrder:[...li],enabledTabs:[...li],cardRotateSeconds:10,cardScale:1,cardAlpha:.78,cardNoBlur:!1,cardFocusGlow:!0,tvSmoothMode:!0,ultraSmoothMode:!0,balancedSmoothMode:!1,safePackMode:!1,balancedPackMode:!1,perfPackMode:!1,proMode:!1,customMode:!1,experimentalMode:!1,simpleListMode:!0,gridListMode:!1,iconMotionHome:!0,iconMotionCard:!0,iconMotionSs:!0,proListMode:!1,expShowAppNames:!0,expCardScale:1.08,expCardGap:12,expCardRadius:16,expCardAlpha:.78,expFocusEffect:`glow`,expGlowShape:`breathe`,expGlowSpread:18,expGlowColorMode:`dynamic`,expGlowOpacity:.85,expAppHidden:[],customShadows:!0,customGlow:!0,customBlur:!0,customMotion:!0,customTickerFast:!1,customPerf:!0,perfLabMode:!1,perfLabHud:!0,perfLabPrevModes:null,labNoBlur:!1,labNoShadow:!1,labNoFocusShadowAnim:!1,labNoFilter:!1,labNoMotion:!1,labNoAnim:!1,cardGlow:.6,cardLight:1,cardFrame:1.3,showMainCard:!0,photoCardModeHome:`off`,photoCardModeSs:`off`,photoCardIntervalSec:5,photoCardShowDots:!0,photoCardShowProgress:!0,photoCardFit:`cover`,photoCardTransition:`fade`,photoCardImages:[`https://picsum.photos/seed/wael1/900/600`,`https://picsum.photos/seed/wael2/900/600`,`https://picsum.photos/seed/wael3/900/600`,`https://picsum.photos/seed/wael4/900/600`],photoCardIndex:0,uiSoundsEnabled:!0,uiSoundsMenu:!0,uiSoundsTopbar:!0,uiSoundsApps:!0,swapCenterStage:!1,notesTasks:structuredClone(ge),birthdays:structuredClone(T),selectedNewsSources:structuredClone(uo),showAddNoteForm:!1,showAddBirthdayForm:!1,draftNoteText:``,draftNoteKind:`مهمة`,draftBdName:``,draftBdDay:1,draftBdMonth:1,newsCategoryIdx:0,newsArticleIdx:0,leagueId:`laliga`,favoriteTeam:`ريال مدريد`,sacredIdx:0,hadithModalIdx:0,hadithTopicFilter:`الكل`,hadithSourceFilter:`الكل`,hadithFavoritesOnly:!1,hadithSearchOpen:!1,hadithSearchQuery:``,selectedHadithId:`h-niyyah`,favoriteHadithIds:[],activeSurahNum:1,mushafBookmarkSurah:1,mushafBookmarkAyah:1,mushafSidebarMode:`surahs`,mushafFullscreen:!1,mushafSearchOpen:!1,mushafSearchQuery:``,mushafReciterId:C[0].id,mushafAutoNext:!0,fontUi:`tajawal`,fontSacred:`amiri`,fontClock:`tajawal`,fontScale:1,fontWeightMode:400,radioStationId:w[0].id,radioPlaying:!1,radioVolume:.8,radioPlaybackScope:`both`,radioCatalogTab:`general`,radioSearchQuery:``,favoriteRadioIds:[`quran-cairo`,`quran-makkah`,`rec-maher`,`rec-alafasy`],customRadioStations:[],draftCustomRadioName:``,draftCustomRadioUrl:``,adhanEnabled:!0,adhanScope:`both`,adhanAutoPlay:`auto`,adhanPlayMode:`full`,adhanSnippetSeconds:25,adhanReminderEnabled:!0,adhanReminderMinutes:10,adhanReminderSound:!1,adhanDuaEnabled:!1,adhanVolume:.8,adhanDuckLevel:.1,selectedAdhanId:de[0].id,selectedFajrAdhanId:fe[0].id,prayerMethod:`auto`,prayerOffsets:{fajr:0,sunrise:0,dhuhr:0,asr:0,maghrib:0,isha:0},adhanPrayers:{fajr:!0,dhuhr:!0,asr:!0,maghrib:!0,isha:!0},adhanPrayerModes:{fajr:`full`,dhuhr:`full`,asr:`full`,maghrib:`full`,isha:`full`},adhanHistoryLog:[],adhanSubPanel:`main`,screenDim:0,use24HourClock:!1,imsakOffsetMinutes:10,hijriOffsetDays:0,showWifiBadge:!0,showTopWeather:!0,topbarAlpha:.62,topbarScale:1,toolsPinnedOpen:!1,topbarCircularMode:!1,topbarSwappedSides:!1,topBarOrder:[...fi],toolsOrder:[...pi],hiddenTopIds:[],modalVeilMode:`balanced`,modalAutoRotate:!0,modalRotateSeconds:12,modalOrder:[...oo],hiddenModalIds:[],showNavHints:!0,showAppDock:!0,openAppsGridOnDockDown:!0,appsGridVisible:8,appsSearchQuery:``,customApps:[],appOptionsId:``,enabledAppIds:[...b],dockOrder:y.map(e=>e.id),dockScale:1,dockFocusScale:1.08,dockGlow:.45,dockGlowColorMode:`adaptive`,dockGlowColorHex:`#38bdf8`,dockBgAlpha:0,dockShape:`rounded`,dockRoundness:25,dockSortByUsage:!0,draftCustomAppName:``,draftCustomAppIcon:`play`,draftCustomAppColor:`blue`,showCompactBar:!0,compactBarAlpha:.78,compactBarNoBlur:!1,compactBarGlass:!1,compactBarSlots:structuredClone(co),showCompactPrayer:!0,showCompactOccasion:!0,showCompactMatch:!0,showTickerBar:!0,tickerSpeed:45,tickerAlpha:.76,tickerScale:1,tickerNoBlur:!1,tickerSections:{...lo},forexItems:S.map(e=>e.kind===`forex`?{...e,isAutoLocal:!0}:{...e}),draftForexBase:`USD`,draftForexQuote:`ILS`,settingsSectionIdx:0,settingsView:`list`,settingsGroupIdx:null,settingsGroupSec:null,settingsLastGroup:null,onboardingDone:!1,onboardingStep:0,notificationsEnabled:!0,notifTasks:!0,notifBirthdays:!0,notifNational:!0,notifGlobal:!0,notifIslamic:!0,notifLeadDays:1,notifLeadHours:0,notifRepeatCount:2,notifRepeatEveryMinutes:30,notifTasksReminderHour:20,notifQuietEnabled:!1,notifQuietStart:23,notifQuietEnd:7,notifSound:!0,autoRotate:!0,tickerMode:`all`,modalType:null,screensaver:!1,screensaverEnabled:!0,screensaverTimeout:5,screensaverSleepTimeout:0,screensaverOledProtection:!0,screensaverRotateSeconds:10,screensaverFontSize:1,screensaverCardAlpha:.8,screensaverClockStyle:`analog-simple`,screensaverClockScale:1.1,screensaverClockAlpha:0,screensaverClockGradientDirection:`to-bottom`,screensaverTickerMode:`all`,screensaverShowInfobar:!0,screensaverSwapLayout:!1,screensaverTabs:[...li],screensaverInfoSource:`main`,screensaverSlots:structuredClone(co),screensaverShowPrayerLine:!0,weatherAdaptiveBorder:!0,weatherBorderThickness:1.5,weatherBgAlpha:.62,ssWeatherBorderWidth:1.5,ssWeatherBgAlpha:.62,weatherIconMotion:`default`,smartFavoritesEnabled:!0,appLaunchCounts:{},searchOpen:!1,searchQuery:``,searchIndex:0,perfHintShown:!1,resetArmed:!1,selfCheckResults:[],mushafSelectedAyah:null,matchesFilterMode:`all`,toolsOpen:!1,adhkarRemaining:Object.fromEntries(v.map(e=>[e.id,e.count]))};try{let n=localStorage.getItem(di);if(!n)return t;let r=JSON.parse(n),i=Array.isArray(r.tabOrder)&&r.tabOrder.includes(`nationalEvents`),a=po(r.tabOrder,li),o=Array.isArray(r.enabledTabs)?r.enabledTabs.filter(e=>li.includes(e)):t.enabledTabs;!i&&!o.includes(`nationalEvents`)&&(o=[...o,`nationalEvents`]);let c=e;if(r.location&&typeof r.location==`object`&&typeof r.location.lat==`number`&&typeof r.location.lon==`number`&&r.location.cityName){let e=D(r.location.countryCode||`PS`);c={countryCode:String(r.location.countryCode||e.code).toUpperCase(),countryName:String(r.location.countryName||e.name),cityId:String(r.location.cityId||`jericho`),cityName:String(r.location.cityName),lat:Number(r.location.lat),lon:Number(r.location.lon),timeZone:String(r.location.timeZone||e.timeZone||`Asia/Hebron`),method:Number(r.location.method??e.method??3),gl:String(r.location.gl||e.gl||`PS`),ceid:String(r.location.ceid||e.ceid||`PS:ar`),source:r.location.source||`catalog`,accuracyMeters:typeof r.location.accuracyMeters==`number`?r.location.accuracyMeters:null}}else r.cityId&&(c=hc(r.cityId));let l=Array.isArray(r.customApps)?r.customApps.filter(e=>e&&typeof e.id==`string`&&typeof e.name==`string`&&typeof e.bg==`string`):[],u=[...y,...l],d=Array.isArray(r.enabledAppIds)?r.enabledAppIds.filter(e=>u.some(t=>t.id===e)):t.enabledAppIds,f=po(r.dockOrder,u.map(e=>e.id)),p=[`apps`,`tools`,`wifi`,`weather`,...pi],m=Array.isArray(r.hiddenTopIds)?r.hiddenTopIds.filter(e=>p.includes(e)):[];Array.isArray(r.hiddenTopIds)||(r.showWifiBadge===!1&&m.push(`wifi`),r.showTopWeather===!1&&m.push(`weather`));let h=typeof r.topbarAlpha==`number`?r.topbarAlpha:.62,g=typeof r.topbarScale==`number`?r.topbarScale:1,_=typeof r.cardScale==`number`?r.cardScale:1,v=typeof r.cardAlpha==`number`?r.cardAlpha:.78,b=typeof r.cardGlow==`number`?r.cardGlow:.6,ne=typeof r.cardLight==`number`?r.cardLight:1,re=typeof r.cardFrame==`number`?r.cardFrame:1.3,ie=!!r.toolsPinnedOpen,ae={worldNews:[...uo.worldNews],localNews:[...uo.localNews],techNews:[...uo.techNews]};r.selectedNewsSources&&typeof r.selectedNewsSources==`object`&&[`worldNews`,`localNews`,`techNews`].forEach(e=>{let t=e,n=r.selectedNewsSources[t];if(Array.isArray(n)){let e=n.filter(e=>tt[t].some(t=>t.id===e));e.length>0&&(ae[t]=e)}});let le=Array.isArray(r.customWallpapers)?r.customWallpapers.filter(e=>e&&typeof e.url==`string`).slice(0,84):[],ue=s.length+le.length,pe=typeof r.wallpaperRotateMinutes==`number`?r.wallpaperRotateMinutes:r.autoRotateWallpapers===!1?0:5,me=po(r.modalOrder,oo),ge=Array.isArray(r.hiddenModalIds)?r.hiddenModalIds.filter(e=>oo.includes(e)):[],T=structuredClone(co);Array.isArray(r.compactBarSlots)&&r.compactBarSlots.length===3?T=r.compactBarSlots.map((e,t)=>({id:String(e?.id||`slot-${t+1}`),type:so.includes(e?.type)?e.type:co[t].type,visible:typeof e?.visible!=`boolean`||e.visible})):(T[0].visible=r.showCompactPrayer!==!1,T[1].visible=r.showCompactOccasion!==!1,T[2].visible=r.showCompactMatch!==!1);let _e=typeof r.tickerAlpha==`number`?r.tickerAlpha:.76,et=typeof r.tickerScale==`number`?r.tickerScale:1,nt={...lo};if(r.tickerSections&&typeof r.tickerSections==`object`)for(let e of Object.keys(lo)){let t=e;typeof r.tickerSections[t]==`boolean`&&(nt[t]=r.tickerSections[t])}else r.tickerMode===`markets`?(nt.localNews=!1,nt.worldNews=!1,nt.techNews=!1,nt.sportsNews=!1):r.tickerMode===`news`&&(nt.markets=!1);let E=D(c.countryCode||`PS`),rt=x.find(e=>e.code===E.currencyCode)?.shortName||E.currencyName,it=Array.isArray(r.forexItems)&&r.forexItems.length>0?r.forexItems.filter(e=>e&&typeof e.id==`string`):E.code===`PS`?S.map(e=>e.kind===`forex`?{...e,isAutoLocal:!0}:{...e}):[...te(E.currencyCode||`USD`,rt,E.currencySymbol,[`USD`,`JOD`,`EUR`,`SAR`,`EGP`,`AED`,`KWD`,`QAR`,`TRY`]),...ee.filter(e=>[`cmd-gold`,`cmd-silver`,`cmd-brent`].includes(e.id))];return{...t,cityId:c.cityId,location:c,draftCountryCode:c.countryCode,customWallpapers:le,wallpaperIdx:typeof r.wallpaperIdx==`number`?Math.max(0,r.wallpaperIdx%Math.max(1,ue)):0,wallpaperRotateMinutes:[0,1,3,5,10,15,30].includes(pe)?pe:5,autoRotateWallpapers:pe>0,themeColorMode:r.themeColorMode===`custom`?`custom`:`adaptive`,tickerAdaptiveColor:r.tickerAdaptiveColor!==!1,colorPullDegree:typeof r.colorPullDegree==`number`?Math.max(0,Math.min(2,r.colorPullDegree)):1,customColorHex:typeof r.customColorHex==`string`?r.customColorHex:`#38bdf8`,clockNumerals:r.clockNumerals===`ar`?`ar`:`en`,clockStyle:[`classic`,`ruqaa`,`kufi`,`amiri`,`diwani`,`arabic-thin`,`digital-bold`,`classic-balanced`].includes(r.clockStyle)?r.clockStyle:`classic`,clockAdaptiveColor:typeof r.clockAdaptiveColor==`boolean`?r.clockAdaptiveColor:r.clockStyle===`accent`,clockGradientDirection:[`to-left`,`to-right`,`to-top`,`to-bottom`].includes(r.clockGradientDirection)?r.clockGradientDirection:`to-bottom`,dateFormat:[`both`,`hijri`,`gregorian`].includes(r.dateFormat)?r.dateFormat:`both`,adhkarAlpha:typeof r.adhkarAlpha==`number`?Math.max(.08,Math.min(1,r.adhkarAlpha)):.78,screensaverDateFormat:[`both`,`hijri`,`gregorian`].includes(r.screensaverDateFormat)?r.screensaverDateFormat:`both`,screensaverAdhkarAlpha:typeof r.screensaverAdhkarAlpha==`number`?Math.max(.08,Math.min(1,r.screensaverAdhkarAlpha)):.78,pageBgTheme:[`adaptive`,`dark`,`custom`].includes(r.pageBgTheme)?r.pageBgTheme:`adaptive`,pageBgCustomHex:typeof r.pageBgCustomHex==`string`?r.pageBgCustomHex:`#0e1524`,tabOrder:a,enabledTabs:o.length>0?o:t.enabledTabs,cardRotateSeconds:[5,8,10,15,20,30].includes(r.cardRotateSeconds)?r.cardRotateSeconds:10,cardScale:Math.min(ta,Math.max(ea,_)),cardAlpha:Math.min(ra,Math.max(na,v)),cardNoBlur:!!r.cardNoBlur,cardFocusGlow:r.cardFocusGlow!==!1,compactBarAlpha:Math.min(ra,Math.max(na,typeof r.compactBarAlpha==`number`?r.compactBarAlpha:.78)),compactBarNoBlur:!!r.compactBarNoBlur,compactBarGlass:!!r.compactBarGlass,tvSmoothMode:r.tvSmoothMode!==!1,ultraSmoothMode:r.ultraSmoothMode!==!1,balancedSmoothMode:r.balancedSmoothMode===!0,safePackMode:r.safePackMode===!0,balancedPackMode:r.balancedPackMode===!0,perfPackMode:r.perfPackMode===!0,proMode:r.proMode===!0,iconMotionHome:r.iconMotionHome!==!1,iconMotionCard:r.iconMotionCard!==!1,iconMotionSs:r.iconMotionSs!==!1,customMode:r.customMode===!0,experimentalMode:r.experimentalMode===!0,simpleListMode:r.simpleListMode!==!1&&r.gridListMode!==!0&&r.proListMode!==!0,gridListMode:r.gridListMode===!0,proListMode:r.proListMode===!0&&r.simpleListMode!==!0&&r.gridListMode!==!0,expShowAppNames:r.expShowAppNames!==!1,expCardScale:Math.min(1.6,Math.max(.6,typeof r.expCardScale==`number`?r.expCardScale:1.08)),expCardGap:Math.min(40,Math.max(4,typeof r.expCardGap==`number`?r.expCardGap:12)),expCardRadius:Math.min(40,Math.max(4,typeof r.expCardRadius==`number`?r.expCardRadius:16)),expCardAlpha:Math.min(1,Math.max(.2,typeof r.expCardAlpha==`number`?r.expCardAlpha:.78)),expFocusEffect:[`none`,`shadow`,`glow`].includes(r.expFocusEffect)?r.expFocusEffect:`glow`,expGlowShape:[`static`,`pulse-fast`,`breathe`,`border`].includes(r.expGlowShape)?r.expGlowShape:`breathe`,expGlowSpread:Math.min(60,Math.max(0,typeof r.expGlowSpread==`number`?r.expGlowSpread:18)),expGlowColorMode:[`unified`,`dynamic`].includes(r.expGlowColorMode)?r.expGlowColorMode:`dynamic`,expGlowOpacity:Math.min(1,Math.max(.1,typeof r.expGlowOpacity==`number`?r.expGlowOpacity:.85)),expAppHidden:Array.isArray(r.expAppHidden)?r.expAppHidden:[],customShadows:r.customShadows!==!1,customGlow:r.customGlow!==!1,customBlur:r.customBlur!==!1,customMotion:r.customMotion!==!1,customTickerFast:r.customTickerFast===!0,customPerf:r.customPerf!==!1,perfLabMode:r.perfLabMode===!0,perfLabHud:r.perfLabHud!==!1,labNoBlur:r.labNoBlur===!0,labNoShadow:r.labNoShadow===!0,labNoFocusShadowAnim:r.labNoFocusShadowAnim===!0,labNoFilter:r.labNoFilter===!0,labNoMotion:r.labNoMotion===!0,labNoAnim:r.labNoAnim===!0,cardGlow:Math.min(aa,Math.max(ia,b)),cardLight:Math.min(sa,Math.max(oa,ne)),cardFrame:Math.min(la,Math.max(ca,re)),showMainCard:typeof r.showMainCard!=`boolean`||r.showMainCard,photoCardModeHome:r.photoCardModeHome===`replace`?`replace`:`off`,photoCardModeSs:r.photoCardModeSs===`replace`?`replace`:`off`,photoCardIntervalSec:[2,3,5,8,10,15,30,60].includes(Number(r.photoCardIntervalSec))?Number(r.photoCardIntervalSec):5,photoCardShowDots:r.photoCardShowDots!==!1,photoCardShowProgress:r.photoCardShowProgress!==!1,photoCardFit:[`cover`,`contain`].includes(r.photoCardFit)?r.photoCardFit:`cover`,photoCardTransition:[`fade`,`slide`,`zoom`,`none`].includes(r.photoCardTransition)?r.photoCardTransition:`fade`,photoCardImages:Array.isArray(r.photoCardImages)&&r.photoCardImages.length?r.photoCardImages:F.photoCardImages,photoCardIndex:0,uiSoundsEnabled:r.uiSoundsEnabled!==!1,uiSoundsMenu:r.uiSoundsMenu!==!1,uiSoundsTopbar:r.uiSoundsTopbar!==!1,uiSoundsApps:r.uiSoundsApps!==!1,swapCenterStage:!!r.swapCenterStage,notesTasks:Array.isArray(r.notesTasks)?r.notesTasks.filter(e=>e&&e.id!==`note-1`&&e.id!==`note-2`):[],birthdays:Array.isArray(r.birthdays)?r.birthdays:t.birthdays,selectedNewsSources:ae,leagueId:r.leagueId===`epl`?`epl`:`laliga`,favoriteTeam:r.favoriteTeam||t.favoriteTeam,autoRotate:typeof r.autoRotate!=`boolean`||r.autoRotate,tickerMode:r.tickerMode||`all`,tickerSpeed:[30,45,65].includes(r.tickerSpeed)?r.tickerSpeed:45,tickerAlpha:Math.min(da,Math.max(ua,_e)),tickerScale:Math.min(pa,Math.max(fa,et)),tickerNoBlur:!!r.tickerNoBlur,tickerSections:nt,forexItems:it,draftForexBase:typeof r.draftForexBase==`string`?r.draftForexBase:`USD`,draftForexQuote:typeof r.draftForexQuote==`string`?r.draftForexQuote:E.currencyCode||`ILS`,screenDim:typeof r.screenDim==`number`?r.screenDim:0,use24HourClock:!!r.use24HourClock,imsakOffsetMinutes:Math.min(30,Math.max(5,typeof r.imsakOffsetMinutes==`number`?r.imsakOffsetMinutes:10)),hijriOffsetDays:Math.min(3,Math.max(-3,typeof r.hijriOffsetDays==`number`?r.hijriOffsetDays:0)),showWifiBadge:!m.includes(`wifi`),showTopWeather:!m.includes(`weather`),topbarAlpha:Math.min(hi,Math.max(mi,h)),topbarScale:Math.min(_i,Math.max(gi,g)),toolsPinnedOpen:ie,toolsOpen:ie,topbarCircularMode:!!r.topbarCircularMode,topbarSwappedSides:!!r.topbarSwappedSides,topBarOrder:po(r.topBarOrder,fi),toolsOrder:po(r.toolsOrder,pi),hiddenTopIds:m,modalVeilMode:[`light`,`balanced`,`deep`].includes(r.modalVeilMode)?r.modalVeilMode:`balanced`,modalAutoRotate:typeof r.modalAutoRotate!=`boolean`||r.modalAutoRotate,modalRotateSeconds:[5,8,10,12,15,20,30].includes(Number(r.modalRotateSeconds))?Number(r.modalRotateSeconds):12,modalOrder:me,hiddenModalIds:ge,showNavHints:typeof r.showNavHints!=`boolean`||r.showNavHints,showAppDock:typeof r.showAppDock!=`boolean`||r.showAppDock,openAppsGridOnDockDown:typeof r.openAppsGridOnDockDown!=`boolean`||r.openAppsGridOnDockDown,onboardingDone:typeof r.onboardingDone==`boolean`&&r.onboardingDone,onboardingStep:0,notificationsEnabled:typeof r.notificationsEnabled!=`boolean`||r.notificationsEnabled,notifTasks:typeof r.notifTasks!=`boolean`||r.notifTasks,notifBirthdays:typeof r.notifBirthdays!=`boolean`||r.notifBirthdays,notifNational:typeof r.notifNational!=`boolean`||r.notifNational,notifGlobal:typeof r.notifGlobal!=`boolean`||r.notifGlobal,notifIslamic:typeof r.notifIslamic!=`boolean`||r.notifIslamic,notifLeadDays:[0,1,2,3,5,7,14].includes(Number(r.notifLeadDays))?Number(r.notifLeadDays):1,notifLeadHours:[0,1,2,3,6,12].includes(Number(r.notifLeadHours))?Number(r.notifLeadHours):0,notifRepeatCount:[1,2,3,4,5].includes(Number(r.notifRepeatCount))?Number(r.notifRepeatCount):2,notifRepeatEveryMinutes:[10,15,30,60,120].includes(Number(r.notifRepeatEveryMinutes))?Number(r.notifRepeatEveryMinutes):30,notifTasksReminderHour:Number.isFinite(Number(r.notifTasksReminderHour))?Math.min(23,Math.max(0,Number(r.notifTasksReminderHour))):20,notifQuietEnabled:!!r.notifQuietEnabled,notifQuietStart:Number.isFinite(Number(r.notifQuietStart))?Math.min(23,Math.max(0,Number(r.notifQuietStart))):23,notifQuietEnd:Number.isFinite(Number(r.notifQuietEnd))?Math.min(23,Math.max(0,Number(r.notifQuietEnd))):7,notifSound:typeof r.notifSound!=`boolean`||r.notifSound,customApps:l,enabledAppIds:d.length>0?d:t.enabledAppIds,dockOrder:f,dockScale:typeof r.dockScale==`number`?Math.min(ha,Math.max(ma,r.dockScale)):1,dockFocusScale:typeof r.dockFocusScale==`number`?Math.min(_a,Math.max(ga,r.dockFocusScale)):1.08,dockGlow:typeof r.dockGlow==`number`?Math.min(to,Math.max(eo,r.dockGlow)):.45,dockGlowColorMode:[`adaptive`,`app`,`custom`].includes(r.dockGlowColorMode)?r.dockGlowColorMode:`adaptive`,dockGlowColorHex:typeof r.dockGlowColorHex==`string`&&/^#[0-9a-f]{6}$/i.test(r.dockGlowColorHex)?r.dockGlowColorHex:`#38bdf8`,dockBgAlpha:typeof r.dockBgAlpha==`number`?Math.min(1,Math.max(0,r.dockBgAlpha)):0,dockShape:[`custom`,`sharp`,`rounded`,`pill`,`circle`,`chamfer`,`hexagon`,`leaf`].includes(r.dockShape)?r.dockShape:`rounded`,dockSortByUsage:r.dockSortByUsage!==!1,dockRoundness:typeof r.dockRoundness==`number`?Math.min(100,Math.max(0,r.dockRoundness)):25,showCompactBar:typeof r.showCompactBar!=`boolean`||r.showCompactBar,compactBarSlots:T,showCompactPrayer:typeof r.showCompactPrayer!=`boolean`||r.showCompactPrayer,showCompactOccasion:typeof r.showCompactOccasion!=`boolean`||r.showCompactOccasion,showCompactMatch:typeof r.showCompactMatch!=`boolean`||r.showCompactMatch,showTickerBar:typeof r.showTickerBar!=`boolean`||r.showTickerBar,fontUi:oe.some(e=>e.id===r.fontUi)?r.fontUi:`tajawal`,fontSacred:se.some(e=>e.id===r.fontSacred)?r.fontSacred:`amiri`,fontClock:ce.some(e=>e.id===r.fontClock)?r.fontClock:`tajawal`,fontScale:typeof r.fontScale==`number`?Math.min(ro,Math.max(no,r.fontScale)):1,fontWeightMode:[400,500,700].includes(Number(r.fontWeightMode))?Number(r.fontWeightMode):400,radioStationId:typeof r.radioStationId==`string`&&r.radioStationId?r.radioStationId:w[0].id,radioVolume:typeof r.radioVolume==`number`?r.radioVolume:.8,radioPlaybackScope:[`both`,`screensaver`,`main`,`off`].includes(r.radioPlaybackScope)?r.radioPlaybackScope:`both`,radioCatalogTab:[`general`,`local`,`reciters`,`favorites`].includes(r.radioCatalogTab)?r.radioCatalogTab:`general`,favoriteRadioIds:Array.isArray(r.favoriteRadioIds)?r.favoriteRadioIds.filter(e=>typeof e==`string`):t.favoriteRadioIds,customRadioStations:Array.isArray(r.customRadioStations)?r.customRadioStations.filter(e=>e&&typeof e.id==`string`&&typeof e.name==`string`&&typeof e.streamUrl==`string`&&/^https?:\/\//i.test(e.streamUrl)).slice(0,40):[],adhanEnabled:typeof r.adhanEnabled!=`boolean`||r.adhanEnabled,adhanScope:[`both`,`screensaver`,`main`,`off`].includes(r.adhanScope)?r.adhanScope:`both`,adhanAutoPlay:`auto`,adhanPlayMode:r.adhanPlayMode===`snippet`?`snippet`:`full`,adhanSnippetSeconds:[15,25,40].includes(Number(r.adhanSnippetSeconds))?Number(r.adhanSnippetSeconds):25,adhanReminderEnabled:typeof r.adhanReminderEnabled!=`boolean`||r.adhanReminderEnabled,adhanReminderMinutes:[5,10,15,20,30].includes(Number(r.adhanReminderMinutes))?Number(r.adhanReminderMinutes):10,adhanReminderSound:!!r.adhanReminderSound,adhanDuaEnabled:!!r.adhanDuaEnabled,adhanVolume:typeof r.adhanVolume==`number`&&r.adhanVolume>=.1&&r.adhanVolume<=1?r.adhanVolume:.8,adhanDuckLevel:typeof r.adhanDuckLevel==`number`&&r.adhanDuckLevel>=0&&r.adhanDuckLevel<=.5?r.adhanDuckLevel:.1,selectedAdhanId:de.some(e=>e.id===r.selectedAdhanId)?r.selectedAdhanId:de[0].id,selectedFajrAdhanId:fe.some(e=>e.id===r.selectedFajrAdhanId)?r.selectedFajrAdhanId:fe[0].id,prayerMethod:he.some(e=>e.id===String(r.prayerMethod))?String(r.prayerMethod):`auto`,prayerOffsets:r.prayerOffsets&&typeof r.prayerOffsets==`object`?{fajr:Math.max(-15,Math.min(15,Number(r.prayerOffsets.fajr)||0)),sunrise:Math.max(-15,Math.min(15,Number(r.prayerOffsets.sunrise)||0)),dhuhr:Math.max(-15,Math.min(15,Number(r.prayerOffsets.dhuhr)||0)),asr:Math.max(-15,Math.min(15,Number(r.prayerOffsets.asr)||0)),maghrib:Math.max(-15,Math.min(15,Number(r.prayerOffsets.maghrib)||0)),isha:Math.max(-15,Math.min(15,Number(r.prayerOffsets.isha)||0))}:{fajr:0,sunrise:0,dhuhr:0,asr:0,maghrib:0,isha:0},adhanPrayers:r.adhanPrayers&&typeof r.adhanPrayers==`object`?{fajr:r.adhanPrayers.fajr!==!1,dhuhr:r.adhanPrayers.dhuhr!==!1,asr:r.adhanPrayers.asr!==!1,maghrib:r.adhanPrayers.maghrib!==!1,isha:r.adhanPrayers.isha!==!1}:{fajr:!0,dhuhr:!0,asr:!0,maghrib:!0,isha:!0},adhanPrayerModes:r.adhanPrayerModes&&typeof r.adhanPrayerModes==`object`?{fajr:[`full`,`snippet`,`silent`,`off`].includes(r.adhanPrayerModes.fajr)?r.adhanPrayerModes.fajr:`full`,dhuhr:[`full`,`snippet`,`silent`,`off`].includes(r.adhanPrayerModes.dhuhr)?r.adhanPrayerModes.dhuhr:`full`,asr:[`full`,`snippet`,`silent`,`off`].includes(r.adhanPrayerModes.asr)?r.adhanPrayerModes.asr:`full`,maghrib:[`full`,`snippet`,`silent`,`off`].includes(r.adhanPrayerModes.maghrib)?r.adhanPrayerModes.maghrib:`full`,isha:[`full`,`snippet`,`silent`,`off`].includes(r.adhanPrayerModes.isha)?r.adhanPrayerModes.isha:`full`}:{fajr:r.adhanPrayers?.fajr===!1?`off`:`full`,dhuhr:r.adhanPrayers?.dhuhr===!1?`off`:`full`,asr:r.adhanPrayers?.asr===!1?`off`:`full`,maghrib:r.adhanPrayers?.maghrib===!1?`off`:`full`,isha:r.adhanPrayers?.isha===!1?`off`:`full`},adhanHistoryLog:Array.isArray(r.adhanHistoryLog)?r.adhanHistoryLog.slice(0,10):[],adhanSubPanel:`main`,mushafReciterId:C.some(e=>e.id===r.mushafReciterId)?r.mushafReciterId:C[0].id,mushafAutoNext:typeof r.mushafAutoNext!=`boolean`||r.mushafAutoNext,mushafBookmarkSurah:typeof r.mushafBookmarkSurah==`number`&&r.mushafBookmarkSurah>=1&&r.mushafBookmarkSurah<=114?r.mushafBookmarkSurah:1,mushafBookmarkAyah:typeof r.mushafBookmarkAyah==`number`&&r.mushafBookmarkAyah>=1?r.mushafBookmarkAyah:1,favoriteHadithIds:Array.isArray(r.favoriteHadithIds)?r.favoriteHadithIds.filter(e=>typeof e==`string`):[],screensaverEnabled:typeof r.screensaverEnabled!=`boolean`||r.screensaverEnabled,screensaverTimeout:typeof r.screensaverTimeout==`number`?r.screensaverTimeout:5,screensaverSleepTimeout:typeof r.screensaverSleepTimeout==`number`?r.screensaverSleepTimeout:0,screensaverOledProtection:typeof r.screensaverOledProtection!=`boolean`||r.screensaverOledProtection,screensaverRotateSeconds:typeof r.screensaverRotateSeconds==`number`?r.screensaverRotateSeconds:10,screensaverFontSize:typeof r.screensaverFontSize==`number`?r.screensaverFontSize:1,screensaverCardAlpha:typeof r.screensaverCardAlpha==`number`?r.screensaverCardAlpha:.8,screensaverClockStyle:(()=>{let e=r.screensaverClockStyle;return e===`digital`||e===`digital-gradient`?`digital-modern`:[`analog-simple`,`analog-classic`,`ruqaa`,`kufi`,`amiri`,`diwani`,`arabic-thin`,`digital-bold`,`classic-balanced`,`digital-modern`,`digital-wide`,`digital-arabic`].includes(e)?e:`analog-simple`})(),screensaverClockScale:typeof r.screensaverClockScale==`number`?r.screensaverClockScale:1.1,screensaverClockAlpha:typeof r.screensaverClockAlpha==`number`?r.screensaverClockAlpha:0,screensaverClockGradientDirection:(()=>{let e=r.ssClockGradientDirection??r.screensaverClockGradientDirection;return[`to-left`,`to-right`,`to-top`,`to-bottom`].includes(e)?e:`to-bottom`})(),ssClockGradientDirection:(()=>{let e=r.ssClockGradientDirection??r.screensaverClockGradientDirection;return[`to-left`,`to-right`,`to-top`,`to-bottom`].includes(e)?e:`to-bottom`})(),screensaverTickerMode:r.screensaverTickerMode||`all`,screensaverShowInfobar:typeof r.screensaverShowInfobar!=`boolean`||r.screensaverShowInfobar,screensaverSwapLayout:!!r.screensaverSwapLayout,screensaverInfoSource:r.screensaverInfoSource===`custom`?`custom`:`main`,screensaverSlots:Array.isArray(r.screensaverSlots)&&r.screensaverSlots.length===3?r.screensaverSlots:structuredClone(co),screensaverShowPrayerLine:r.screensaverShowPrayerLine!==!1,weatherAdaptiveBorder:r.weatherAdaptiveBorder!==!1,weatherBorderThickness:r.weatherBorderThickness!==void 0&&r.weatherBorderThickness!==null&&Number.isFinite(Number(r.weatherBorderThickness))?Math.max(0,Math.min(3,Number(r.weatherBorderThickness))):r.weatherAdaptiveBorder===!1?0:1.5,weatherBgAlpha:r.weatherBgAlpha!==void 0&&r.weatherBgAlpha!==null&&Number.isFinite(Number(r.weatherBgAlpha))?Math.max(0,Math.min(1,Number(r.weatherBgAlpha))):.62,ssWeatherBorderWidth:r.ssWeatherBorderWidth!==void 0&&r.ssWeatherBorderWidth!==null&&Number.isFinite(Number(r.ssWeatherBorderWidth))?Math.max(0,Math.min(3,Number(r.ssWeatherBorderWidth))):1.5,ssWeatherBgAlpha:r.ssWeatherBgAlpha!==void 0&&r.ssWeatherBgAlpha!==null&&Number.isFinite(Number(r.ssWeatherBgAlpha))?Math.max(0,Math.min(1,Number(r.ssWeatherBgAlpha))):.62,weatherIconMotion:[`default`,`static`,`pulse`,`float`].includes(r.weatherIconMotion)?r.weatherIconMotion:`default`,smartFavoritesEnabled:r.smartFavoritesEnabled!==!1,appLaunchCounts:r.appLaunchCounts&&typeof r.appLaunchCounts==`object`?r.appLaunchCounts:{},perfHintShown:r.perfHintShown===!0,screensaverTabs:Array.isArray(r.screensaverTabs)?r.screensaverTabs:[...o],matchesFilterMode:r.matchesFilterMode===`fav`?`fav`:`all`}}catch{return t}}function U(){try{let e=Array.isArray(F.customWallpapers)?F.customWallpapers:[],t=e.filter(e=>e&&typeof e.url==`string`&&/^https?:/i.test(e.url)).slice(-80),n=[...e.filter(e=>e&&typeof e.url==`string`&&e.url.startsWith(`data:`)&&e.url.length<4e5).slice(-8),...t];localStorage.setItem(di,JSON.stringify({cityId:F.cityId,location:F.location,wallpaperIdx:F.wallpaperIdx,wallpaperRotateMinutes:F.wallpaperRotateMinutes,autoRotateWallpapers:Number(F.wallpaperRotateMinutes??5)>0,customWallpapers:n,themeColorMode:F.themeColorMode,tickerAdaptiveColor:F.tickerAdaptiveColor!==!1,colorPullDegree:F.colorPullDegree,customColorHex:F.customColorHex,clockNumerals:F.clockNumerals,clockStyle:F.clockStyle,clockAdaptiveColor:!!F.clockAdaptiveColor,clockGradientDirection:F.clockGradientDirection||`to-bottom`,tabOrder:F.tabOrder,enabledTabs:F.enabledTabs,cardRotateSeconds:F.cardRotateSeconds,cardScale:F.cardScale,cardAlpha:F.cardAlpha,cardNoBlur:F.cardNoBlur,cardFocusGlow:F.cardFocusGlow!==!1,compactBarAlpha:F.compactBarAlpha,compactBarNoBlur:F.compactBarNoBlur,compactBarGlass:F.compactBarGlass,tvSmoothMode:F.tvSmoothMode!==!1,ultraSmoothMode:F.ultraSmoothMode!==!1,balancedSmoothMode:F.balancedSmoothMode===!0,iconMotionHome:F.iconMotionHome!==!1,iconMotionCard:F.iconMotionCard!==!1,iconMotionSs:F.iconMotionSs!==!1,safePackMode:F.safePackMode===!0,balancedPackMode:F.balancedPackMode===!0,perfPackMode:F.perfPackMode===!0,proMode:F.proMode===!0,customMode:F.customMode===!0,experimentalMode:F.experimentalMode===!0,simpleListMode:F.simpleListMode===!0,gridListMode:F.gridListMode===!0,proListMode:F.proListMode!==!1&&F.simpleListMode!==!0&&F.gridListMode!==!0,expShowAppNames:F.expShowAppNames!==!1,expCardScale:F.expCardScale,expCardGap:F.expCardGap,expCardRadius:F.expCardRadius,expCardAlpha:F.expCardAlpha,expFocusEffect:F.expFocusEffect,expGlowShape:F.expGlowShape,expGlowSpread:F.expGlowSpread,expGlowColorMode:F.expGlowColorMode,expGlowOpacity:F.expGlowOpacity,expAppHidden:F.expAppHidden,customShadows:F.customShadows!==!1,customGlow:F.customGlow!==!1,customBlur:F.customBlur!==!1,customMotion:F.customMotion!==!1,customTickerFast:F.customTickerFast===!0,customPerf:F.customPerf!==!1,perfLabMode:F.perfLabMode===!0,perfLabHud:F.perfLabHud!==!1,labNoBlur:F.labNoBlur===!0,labNoShadow:F.labNoShadow===!0,labNoFocusShadowAnim:F.labNoFocusShadowAnim===!0,labNoFilter:F.labNoFilter===!0,labNoMotion:F.labNoMotion===!0,labNoAnim:F.labNoAnim===!0,cardGlow:F.cardGlow,cardLight:F.cardLight,cardFrame:F.cardFrame,showMainCard:F.showMainCard,photoCardModeHome:F.photoCardModeHome,photoCardModeSs:F.photoCardModeSs,photoCardIntervalSec:F.photoCardIntervalSec,photoCardShowDots:F.photoCardShowDots,photoCardShowProgress:F.photoCardShowProgress,photoCardFit:F.photoCardFit,photoCardTransition:F.photoCardTransition,photoCardImages:F.photoCardImages,uiSoundsEnabled:F.uiSoundsEnabled,uiSoundsMenu:F.uiSoundsMenu,uiSoundsTopbar:F.uiSoundsTopbar,uiSoundsApps:F.uiSoundsApps,swapCenterStage:F.swapCenterStage,notesTasks:F.notesTasks,birthdays:F.birthdays,selectedNewsSources:F.selectedNewsSources,leagueId:F.leagueId,favoriteTeam:F.favoriteTeam,autoRotate:F.autoRotate,tickerMode:F.tickerMode,tickerSpeed:F.tickerSpeed,tickerAlpha:F.tickerAlpha,tickerScale:F.tickerScale,tickerNoBlur:F.tickerNoBlur,tickerSections:F.tickerSections,forexItems:F.forexItems,draftForexBase:F.draftForexBase,draftForexQuote:F.draftForexQuote,screenDim:F.screenDim,use24HourClock:F.use24HourClock,imsakOffsetMinutes:F.imsakOffsetMinutes,hijriOffsetDays:F.hijriOffsetDays,showWifiBadge:F.showWifiBadge,showTopWeather:F.showTopWeather,topbarAlpha:F.topbarAlpha,topbarScale:F.topbarScale,toolsPinnedOpen:F.toolsPinnedOpen,topbarCircularMode:F.topbarCircularMode,topbarSwappedSides:F.topbarSwappedSides,topBarOrder:F.topBarOrder,toolsOrder:F.toolsOrder,hiddenTopIds:F.hiddenTopIds,modalVeilMode:F.modalVeilMode,modalAutoRotate:F.modalAutoRotate,modalRotateSeconds:F.modalRotateSeconds,modalOrder:F.modalOrder,hiddenModalIds:F.hiddenModalIds,showNavHints:F.showNavHints,showAppDock:F.showAppDock,openAppsGridOnDockDown:F.openAppsGridOnDockDown,customApps:F.customApps,enabledAppIds:F.enabledAppIds,dockOrder:F.dockOrder,dockScale:F.dockScale,dockFocusScale:F.dockFocusScale,dockGlow:F.dockGlow,dockGlowColorMode:F.dockGlowColorMode,dockGlowColorHex:F.dockGlowColorHex,dockBgAlpha:F.dockBgAlpha,dockShape:F.dockShape,dockSortByUsage:F.dockSortByUsage!==!1,dockRoundness:F.dockRoundness,showCompactBar:F.showCompactBar,compactBarSlots:F.compactBarSlots,showCompactPrayer:F.showCompactPrayer,showCompactOccasion:F.showCompactOccasion,showCompactMatch:F.showCompactMatch,showTickerBar:F.showTickerBar,fontUi:F.fontUi,fontSacred:F.fontSacred,fontClock:F.fontClock,fontScale:F.fontScale,fontWeightMode:F.fontWeightMode,radioStationId:F.radioStationId,radioVolume:F.radioVolume,radioPlaybackScope:F.radioPlaybackScope,radioCatalogTab:F.radioCatalogTab,favoriteRadioIds:F.favoriteRadioIds,customRadioStations:F.customRadioStations,adhanEnabled:F.adhanEnabled,adhanScope:F.adhanScope,adhanPlayMode:F.adhanPlayMode,adhanSnippetSeconds:F.adhanSnippetSeconds,adhanReminderEnabled:F.adhanReminderEnabled,adhanReminderMinutes:F.adhanReminderMinutes,adhanReminderSound:F.adhanReminderSound,adhanDuaEnabled:F.adhanDuaEnabled,adhanVolume:F.adhanVolume,adhanAutoPlay:F.adhanAutoPlay,adhanDuckLevel:F.adhanDuckLevel,selectedAdhanId:F.selectedAdhanId,selectedFajrAdhanId:F.selectedFajrAdhanId,prayerMethod:F.prayerMethod,prayerOffsets:F.prayerOffsets,adhanPrayers:F.adhanPrayers,adhanPrayerModes:F.adhanPrayerModes,adhanHistoryLog:F.adhanHistoryLog,mushafReciterId:F.mushafReciterId,mushafAutoNext:F.mushafAutoNext,mushafBookmarkSurah:F.mushafBookmarkSurah,mushafBookmarkAyah:F.mushafBookmarkAyah,favoriteHadithIds:F.favoriteHadithIds,screensaverEnabled:F.screensaverEnabled,screensaverTimeout:F.screensaverTimeout,screensaverSleepTimeout:F.screensaverSleepTimeout,screensaverOledProtection:F.screensaverOledProtection,screensaverRotateSeconds:F.screensaverRotateSeconds,screensaverFontSize:F.screensaverFontSize,screensaverCardAlpha:F.screensaverCardAlpha,screensaverClockStyle:F.screensaverClockStyle,screensaverClockScale:F.screensaverClockScale,screensaverClockAlpha:F.screensaverClockAlpha,screensaverClockGradientDirection:F.ssClockGradientDirection??F.screensaverClockGradientDirection??`to-bottom`,ssClockGradientDirection:F.ssClockGradientDirection??F.screensaverClockGradientDirection??`to-bottom`,screensaverTickerMode:F.screensaverTickerMode,screensaverShowInfobar:F.screensaverShowInfobar,screensaverSwapLayout:F.screensaverSwapLayout,screensaverInfoSource:F.screensaverInfoSource===`custom`?`custom`:`main`,screensaverSlots:F.screensaverSlots,screensaverShowPrayerLine:F.screensaverShowPrayerLine!==!1,weatherAdaptiveBorder:Number(F.weatherBorderThickness??1.5)>0,weatherBorderThickness:Number.isFinite(Number(F.weatherBorderThickness))?Number(F.weatherBorderThickness):1.5,weatherBgAlpha:Number.isFinite(Number(F.weatherBgAlpha))?Number(F.weatherBgAlpha):.62,ssWeatherBorderWidth:Number.isFinite(Number(F.ssWeatherBorderWidth))?Number(F.ssWeatherBorderWidth):1.5,ssWeatherBgAlpha:Number.isFinite(Number(F.ssWeatherBgAlpha))?Number(F.ssWeatherBgAlpha):.62,weatherIconMotion:F.weatherIconMotion??`default`,smartFavoritesEnabled:F.smartFavoritesEnabled!==!1,appLaunchCounts:F.appLaunchCounts,perfHintShown:F.perfHintShown===!0,screensaverTabs:F.screensaverTabs,matchesFilterMode:F.matchesFilterMode,onboardingDone:F.onboardingDone,notificationsEnabled:F.notificationsEnabled,notifTasks:F.notifTasks,notifBirthdays:F.notifBirthdays,notifNational:F.notifNational,notifGlobal:F.notifGlobal,notifIslamic:F.notifIslamic,notifLeadDays:F.notifLeadDays,notifLeadHours:F.notifLeadHours,notifRepeatCount:F.notifRepeatCount,notifRepeatEveryMinutes:F.notifRepeatEveryMinutes,notifTasksReminderHour:F.notifTasksReminderHour,notifQuietEnabled:F.notifQuietEnabled,notifQuietStart:F.notifQuietStart,notifQuietEnd:F.notifQuietEnd,notifSound:F.notifSound}));try{window.AndroidSettings&&typeof window.AndroidSettings.setPrefs==`function`&&window.AndroidSettings.setPrefs(localStorage.getItem(di)||`{}`)}catch{}}catch{}}function W(){let e=po(F.tabOrder,li),t=F.screensaver&&Array.isArray(F.screensaverTabs)?F.screensaverTabs:F.enabledTabs,n=e.filter(e=>t.includes(e));return n.length>0?n:[e[0]||`prayer`]}function _c(){let e=window.AndroidTV;return!!(e&&typeof e.getInstalledApps==`function`)}var el=null,tl=``;function nl(){let e=Array.isArray(F.customApps)?F.customApps:[],t=JSON.stringify([_c(),e.length,Array.isArray(K.deviceApps)?K.deviceApps.length:0]);if(el&&t===tl)return el;if(tl=t,_c()){let t=(Array.isArray(K.deviceApps)?K.deviceApps:[]).map(e=>({id:`device:`+e.packageName,name:e.name,packageName:e.packageName,iconUrl:e.icon||``,banner:e.banner||``,iconType:e.iconType||(e.banner?`banner`:`adaptive`),dominantColor:e.dominantColor||``,category:`تطبيق مثبّت`,bg:e.dominantColor?e.dominantColor:`#1e293b`,color:`#f8fafc`,glowRgb:e.dominantColor?fo(e.dominantColor):`96, 178, 224`,badgeText:e.name}));return el=[...e,...t]}return el=[...y,...e]}function rl(e){if(!e&&Array.isArray(K.deviceApps)&&K.deviceApps.length>0)return K.deviceApps;let t=window.AndroidTV;if(!t||typeof t.getInstalledApps!=`function`){try{let e=JSON.parse(localStorage.getItem(`wael_device_apps_cache_v1`)||`[]`);if(Array.isArray(e)&&e.length>0)return K.deviceApps=e,e}catch{}return Array.isArray(K.deviceApps)?K.deviceApps:[]}try{let e=JSON.parse(t.getInstalledApps());if(!Array.isArray(e))return[];let n=e.filter(e=>e&&typeof e.packageName==`string`&&typeof e.name==`string`);if(n.length>0){K.deviceApps=n;try{localStorage.setItem(`wael_device_apps_cache_v1`,JSON.stringify(n))}catch{}}return n}catch{return Array.isArray(K.deviceApps)?K.deviceApps:[]}}function il(e){if(!_c())return;let t=nl(),n=new Set(t.map(e=>e.id));if((Array.isArray(F.enabledAppIds)?F.enabledAppIds:[]).filter(e=>n.has(e)).length>0)return;let r=(Array.isArray(e)?e:[]).slice(0,4).map(e=>`device:`+e.packageName);r.length!==0&&(F.enabledAppIds=r,F.dockOrder=[...r],X(),U())}function al(e){if(!e)return null;let t=nl().find(t=>t.id===e);if(t)return t;if(e.startsWith(`device:`)){let t=e.slice(7),n=(Array.isArray(K.deviceApps)?K.deviceApps:[]).find(e=>e.packageName===t);if(n)return{id:e,name:n.name,packageName:t,iconUrl:n.icon||``,banner:n.banner||``,iconType:n.iconType||(n.banner?`banner`:`adaptive`),dominantColor:n.dominantColor||``,category:`تطبيق مثبّت`,bg:n.dominantColor?n.dominantColor:`#1e293b`,color:`#f8fafc`,glowRgb:n.dominantColor?fo(n.dominantColor):`96, 178, 224`,badgeText:n.name}}return null}function ol(e){let t=al(e);t&&rv(e);let n=window.AndroidTV;if(!t?.packageName||!n||typeof n.launchApp!=`function`)return!1;try{return!!n.launchApp(t.packageName)}catch{return!1}}function sl(){let e=nl(),t=new Set(e.map(e=>e.id)),n=(Array.isArray(F.enabledAppIds)?F.enabledAppIds:b).filter(e=>t.has(e)),r=(Array.isArray(F.dockOrder)?F.dockOrder:[]).filter(e=>n.includes(e));for(let e of n)r.includes(e)||r.push(e);if(F.dockSortByUsage!==!1){let e=F.appLaunchCounts||{};r.sort((t,n)=>Number(e[n]||0)-Number(e[t]||0))}return r}function cl(){let e=Array.isArray(F.hiddenModalIds)?F.hiddenModalIds:[];return W().filter(t=>!e.includes(t))}function ll(){return F.screensaver?Number(F.screensaverRotateSeconds||10)*1e3:Number(F.cardRotateSeconds||10)*1e3}function ul(){return F.customMode===!0&&F.customTickerFast===!0?90:Number(F.tickerSpeed||45)}var dl=null;function fl(){let e=Array.isArray(F.photoCardImages)?F.photoCardImages:[];if(!e.length)return;typeof F.photoCardIndex!=`number`&&(F.photoCardIndex=0),F.photoCardIndex=Math.max(0,Math.min(e.length-1,F.photoCardIndex));let t=e[F.photoCardIndex],n=document.getElementById(`photo-card-img`),r=document.getElementById(`photo-strip-img`);n&&(n.src=t,n.style.objectFit=F.photoCardFit||`cover`),r&&(r.src=t,r.style.objectFit=F.photoCardFit||`cover`);let i=document.getElementById(`photo-card-dots`);i&&(i.innerHTML=e.map((e,t)=>`<span class="card-dot ${t===F.photoCardIndex?`is-active`:``}"></span>`).join(``),i.style.display=F.photoCardShowDots===!1?`none`:``);let a=document.getElementById(`photo-strip-dots`);a&&(a.innerHTML=e.map((e,t)=>`<span class="${t===F.photoCardIndex?`is-active`:``}"></span>`).join(``));let o=document.getElementById(`photo-card-progress`)?.parentElement;if(o&&(o.style.display=F.photoCardShowProgress===!1?`none`:``),pl(),e.length>1){let t=(F.photoCardIndex+1)%e.length,n=new Image;n.src=e[t]}}function pl(){let e=document.getElementById(`photo-card-progress`),t=document.getElementById(`photo-strip-progress`),n=Number(F.photoCardIntervalSec||5);[e,t].forEach(e=>{e&&(e.style.setProperty(`transition`,`none`,`important`),e.style.width=`0%`,e.offsetWidth,e.style.setProperty(`transition`,`width ${n}s linear`,`important`),e.style.width=`100%`)})}function ml(e){let t=F.photoCardImages||[];if(!t.length){e&&e();return}let n=F.photoCardTransition||`fade`,r=document.getElementById(`photo-card`),i=document.getElementById(`photo-strip`),a=((F.photoCardIndex||0)+1)%t.length;n===`none`?(F.photoCardIndex=a,fl(),e&&e()):(r&&r.classList.add(`is-photo-changing`),i&&i.classList.add(`is-photo-changing`),setTimeout(()=>{F.photoCardIndex=a,fl(),r&&r.classList.remove(`is-photo-changing`),i&&i.classList.remove(`is-photo-changing`),e&&e()},220))}function hl(){gl();let e=Number(F.photoCardIntervalSec||5);pl(),dl=setTimeout(function e(){ml(()=>{let t=Number(F.photoCardIntervalSec||5);dl=setTimeout(e,t*1e3)})},e*1e3)}function gl(){dl&&=(clearTimeout(dl),null)}function _l(){let e=document.getElementById(`app`);if(!e)return;e.setAttribute(`data-screensaver-swap`,F.screensaverSwapLayout?`true`:`false`);let t=Number(F.screensaverCardAlpha??.8),n=Number(F.screensaverFontSize??1);e.style.setProperty(`--ss-card-alpha`,String(Math.max(0,Math.min(1,t)))),e.style.setProperty(`--ss-font-scale`,String(n>0?n:1)),e.setAttribute(`data-ss-card-alpha`,t<=.01?`0`:`on`),e.setAttribute(`data-ss-ticker`,F.screensaverTickerMode||`all`),e.setAttribute(`data-ss-infobar`,F.screensaverShowInfobar===!1?`false`:`true`),e.setAttribute(`data-oled-protection`,F.screensaverOledProtection===!1?`false`:`true`),F.screensaver&&F.screensaverOledProtection!==!1?ru():function(){eu&&=(clearInterval(eu),null),tu=0;let e=document.getElementById(`app`);e&&(e.style.setProperty(`--oled-drift-x`,`0px`),e.style.setProperty(`--oled-drift-y`,`0px`))}()}var eu=null,tu=0,nu=[[2,0],[2,2],[0,2],[-2,2],[-2,0],[-2,-2],[0,-2],[2,-2]];function ru(){eu||=window.setInterval(()=>{let e=document.getElementById(`app`);if(!e||!F.screensaver||F.screensaverOledProtection===!1)return;let[t,n]=nu[tu%nu.length];tu+=1,e.style.setProperty(`--oled-drift-x`,`${t}px`),e.style.setProperty(`--oled-drift-y`,`${n}px`)},18e4)}function iu(){return F.perfPackMode===!0}var au={"toggle-lab-blur":`labNoBlur`,"toggle-lab-shadow":`labNoShadow`,"toggle-lab-focus-shadow-anim":`labNoFocusShadowAnim`,"toggle-lab-filter":`labNoFilter`,"toggle-lab-motion":`labNoMotion`,"toggle-lab-anim":`labNoAnim`},ou={settingsRebuilds:0},su=null,cu=0;function lu(){if(su&&su.isConnected)return su;if(!document.body)return null;let e=document.createElement(`div`);return e.id=`perf-lab-hud`,e.setAttribute(`aria-hidden`,`true`),document.body.appendChild(e),su=e,e}function uu(){cu&&cancelAnimationFrame(cu),cu=0,su&&(su.style.display=`none`)}function du(){if(cu)return;let e=lu();if(!e)return;e.style.display=`block`;let t=performance.now(),n=t,r=0,i=0,a=0,o=s=>{if(F.perfLabMode!==!0||F.perfLabHud===!1){uu();return}let c=s-t;t=s,c>0&&c<400&&(s-n>=1e4&&(n=s,r=0,i=0),c>r&&(r=c),c>32&&(i+=1)),s-a>250&&(a=s,e.textContent=`الإطار ${Math.round(c)}ms · أسوأ ${Math.round(r)}ms · بطيء ${i} · إعادة إعدادات ${ou.settingsRebuilds}`),cu=requestAnimationFrame(o)};cu=requestAnimationFrame(o)}function fu(){let e=document.documentElement,t=F.perfLabMode===!0;e.classList.toggle(`is-perf-lab`,t),e.classList.toggle(`lab-on`,t),e.classList.toggle(`lab-no-blur`,t&&F.labNoBlur===!0),e.classList.toggle(`lab-no-shadow`,t&&F.labNoShadow===!0),e.classList.toggle(`lab-no-focus-shadow-anim`,t&&F.labNoFocusShadowAnim===!0),e.classList.toggle(`lab-no-filter`,t&&F.labNoFilter===!0),e.classList.toggle(`lab-no-motion`,t&&F.labNoMotion===!0),e.classList.toggle(`lab-no-anim`,t&&F.labNoAnim===!0),t&&F.perfLabHud!==!1?du():uu()}function pu(){let e=document.documentElement,t=F.experimentalMode===!0;e.classList.toggle(`is-experimental`,t),t?(e.dataset.expFocus=F.expFocusEffect||`glow`,e.dataset.expGlowShape=F.expGlowShape||`breathe`,e.style.setProperty(`--exp-card-gap`,(F.expCardGap??12)+`px`),e.style.setProperty(`--exp-card-radius`,(F.expCardRadius??16)+`px`),e.style.setProperty(`--exp-focus-scale`,String(F.expCardScale||1.08)),e.style.setProperty(`--exp-glow-spread`,(F.expGlowSpread??18)+`px`),e.style.setProperty(`--exp-glow-opacity`,String(F.expGlowOpacity??.85))):(e.removeAttribute(`data-exp-focus`),e.removeAttribute(`data-exp-glow-shape`))}function mu(){let e=(e,t,n)=>{document.querySelectorAll(`[data-modal-action="${e}"]`).forEach(e=>{let r=e;r.textContent!==t&&(r.textContent=t),n!==null&&r.classList.toggle(`is-active`,n)})};e(`toggle-exp-show-names`,`اسم التطبيق: ${F.expShowAppNames===!1?`مخفي`:`ظاهر`}`,F.expShowAppNames!==!1),e(`cycle-exp-focus-effect`,`تأثير التركيز: ${{none:`بدون تأثير`,shadow:`ظل ساقط`,glow:`وهج مضيء`}[F.expFocusEffect]||`وهج مضيء`}`,null),e(`cycle-exp-glow-shape`,`شكل الوهج: ${{static:`ثابت`,"pulse-fast":`نبض سريع`,breathe:`تنفس هادئ`,border:`إطار متحرك`}[F.expGlowShape]||`تنفس هادئ`}`,null),e(`exp-card-scale-up`,`حجم + (${Math.round((F.expCardScale||1.08)*100)}%)`,null),e(`exp-card-gap-up`,`مسافة + (${F.expCardGap??12}px)`,null),e(`exp-card-radius-up`,`استدارة + (${F.expCardRadius??16}px)`,null),e(`exp-glow-spread-up`,`انتشار وهج + (${F.expGlowSpread??18}px)`,null),e(`exp-glow-opacity-up`,`قوة الوهج + (${Math.round((F.expGlowOpacity??.85)*100)}%)`,null),e(`exp-glow-opacity-down`,`قوة الوهج -`,null),e(`cycle-exp-glow-color`,`لون الوهج: ${F.expGlowColorMode===`unified`?`موحد`:`ديناميكي`}`,null)}function G(){F.perfLabMode===!0&&(F.ultraSmoothMode=!1,F.balancedSmoothMode=!1,F.proMode=!1,F.customMode=!1,F.tvSmoothMode=!1,F.safePackMode=!1,F.balancedPackMode=!1,F.perfPackMode=!1),F.ultraSmoothMode!==!1&&(F.balancedSmoothMode=!1,F.proMode=!1,F.customMode=!1,F.tvSmoothMode=!0),F.balancedSmoothMode===!0&&(F.ultraSmoothMode=!1,F.proMode=!1,F.customMode=!1,F.tvSmoothMode=!0),F.proMode===!0&&(F.ultraSmoothMode=!1,F.balancedSmoothMode=!1,F.customMode=!1,F.tvSmoothMode=!1);let e=F.customMode===!0;e&&(F.ultraSmoothMode=!1,F.balancedSmoothMode=!1,F.proMode=!1,F.tvSmoothMode=!1),document.documentElement.classList.toggle(`is-tv-smooth`,F.tvSmoothMode!==!1),document.documentElement.classList.toggle(`is-ultra-smooth`,F.ultraSmoothMode!==!1),document.documentElement.classList.toggle(`is-balanced-smooth`,F.balancedSmoothMode===!0),document.documentElement.classList.toggle(`is-safe-pack`,F.safePackMode===!0||F.balancedPackMode===!0),document.documentElement.classList.toggle(`is-balanced-pack`,F.balancedPackMode===!0),document.documentElement.classList.toggle(`is-perf-pack`,iu()),document.documentElement.classList.toggle(`is-pro-mode`,F.proMode===!0),document.documentElement.classList.toggle(`is-custom-mode`,e),document.documentElement.classList.toggle(`is-experimental`,F.experimentalMode===!0),pu(),document.documentElement.classList.toggle(`custom-no-shadows`,e&&F.customShadows!==!0),document.documentElement.classList.toggle(`custom-no-glow`,e&&F.customGlow!==!0),document.documentElement.classList.toggle(`custom-no-blur`,e&&F.customBlur!==!0),document.documentElement.classList.toggle(`custom-no-motion`,e&&F.customMotion!==!0),document.documentElement.classList.toggle(`custom-ticker-fast`,e&&F.customTickerFast===!0),document.documentElement.classList.toggle(`custom-perf`,e&&F.customPerf!==!1),fu(),document.documentElement.classList.toggle(`no-icon-motion-home`,F.iconMotionHome===!1),document.documentElement.classList.toggle(`no-icon-motion-card`,F.iconMotionCard===!1),document.documentElement.classList.toggle(`no-icon-motion-ss`,F.iconMotionSs===!1);let t=[`default`,`static`,`pulse`,`float`].includes(F.weatherIconMotion)?F.weatherIconMotion:`default`;document.documentElement.setAttribute(`data-weather-motion`,t);let n=!!F.screensaver,i=n?F.ssWeatherBgAlpha:F.weatherBgAlpha,a=n?F.ssWeatherBorderWidth:F.weatherBorderThickness,o=Math.max(0,Math.min(1,i!=null&&Number.isFinite(Number(i))?Number(i):.62)),s=Math.max(0,Math.min(3,a!=null&&Number.isFinite(Number(a))?Number(a):1.5)),c=s>.01&&o>.01,l={"to-left":`270deg`,"to-right":`90deg`,"to-top":`0deg`,"to-bottom":`180deg`},u=n?F.ssClockGradientDirection??F.screensaverClockGradientDirection??`to-bottom`:F.clockGradientDirection??`to-bottom`;document.documentElement.style.setProperty(`--clock-gradient-dir`,l[u]||`180deg`),document.documentElement.style.setProperty(`--weather-bg-alpha`,String(o)),document.documentElement.style.setProperty(`--weather-border-thickness`,c?s+`px`:`0px`);let d=document.getElementById(`btn-weather`),f=document.querySelector(`#screensaver-overlay .ss-weather`);for(let e of[d,f]){if(!e)continue;let t=o<=.01;e.classList.toggle(`has-adaptive-border`,c),e.classList.toggle(`no-adaptive-border`,!c),e.classList.toggle(`is-weather-transparent`,t),c?(e.style.border=``,e.style.boxShadow=``,e.style.outline=``):(e.style.border=`none`,e.style.boxShadow=`none`,e.style.outline=`none`),t?e.style.background=`transparent`:e.style.background=``}_l();let p=document.getElementById(`top-bar`),m=document.getElementById(`top-actions`),h=document.getElementById(`tools-inline-bar`),g=Array.isArray(F.hiddenTopIds)?F.hiddenTopIds:[];F.showWifiBadge=!g.includes(`wifi`),F.showTopWeather=!g.includes(`weather`),p&&(p.style.setProperty(`--topbar-bg-alpha`,String(F.topbarAlpha??.62)),p.style.setProperty(`--topbar-scale`,String(Math.min(1.08,Math.max(.8,Number(F.topbarScale??1))))),p.classList.toggle(`is-circular-mode`,!!F.topbarCircularMode),p.classList.remove(`is-swapped`));let _={search:document.getElementById(`btn-search`),settings:document.getElementById(`btn-settings`),apps:document.getElementById(`btn-apps`),tools:document.getElementById(`btn-tools`),wifi:document.getElementById(`wifi-badge`)},v=document.getElementById(`btn-weather`);if(m){let e=po(F.topBarOrder,fi);for(let t of e){let e=_[t];e&&m.appendChild(e),t===`tools`&&h&&m.appendChild(h)}}let y={mushaf:document.getElementById(`tool-btn-mushaf`),hadith:document.getElementById(`tool-btn-hadith`),radio:document.getElementById(`tool-btn-radio`),device:document.getElementById(`tool-btn-device`)};if(h){let e=po(F.toolsOrder,pi);for(let t of e){let e=y[t];e&&h.appendChild(e)}}_.search&&(_.search.hidden=g.includes(`search`)),_.settings&&(_.settings.hidden=!1),_.apps&&(_.apps.hidden=g.includes(`apps`)),_.tools&&(_.tools.hidden=g.includes(`tools`)),_.wifi&&(_.wifi.hidden=g.includes(`wifi`)),v&&(v.hidden=g.includes(`weather`));for(let[e,t]of Object.entries(y))t&&(t.hidden=g.includes(e));F.toolsPinnedOpen&&(F.toolsOpen=!0),hh(!1);let b=document.getElementById(`center-stage`),x=document.getElementById(`card-column`),ee=document.getElementById(`main-info-card`),te=document.getElementById(`dock-wrapper`),S=document.getElementById(`compact-info-bar`),ne=document.getElementById(`ticker-bar`),re=!!F.screensaver,C=re?F.photoCardModeSs||`off`:F.photoCardModeHome||`off`,ie=F.showMainCard!==!1||C!==`off`;x&&(x.hidden=!ie),b&&(b.classList.toggle(`is-card-hidden`,!ie),b.classList.toggle(`is-swapped`,!!F.swapCenterStage)),ee&&(ee.classList.toggle(`is-no-blur`,!!F.cardNoBlur),document.documentElement.classList.toggle(`no-card-focus-glow`,F.cardFocusGlow===!1),ee.hidden=F.showMainCard===!1||C===`replace`);let ae=document.getElementById(`photo-card`);ae&&ae.classList.toggle(`is-no-blur`,!!F.cardNoBlur);let w=document.getElementById(`photo-card`),le=document.getElementById(`photo-strip`);w&&(w.hidden=C!==`replace`),le&&(le.hidden=!0);let ue=F.photoCardTransition||`fade`;[`fade`,`slide`,`zoom`,`none`].forEach(e=>{w&&w.classList.toggle(`photo-transition-`+e,e===ue),le&&le.classList.toggle(`photo-transition-`+e,e===ue)}),C===`off`?gl():hl(),fl(),te&&(te.hidden=F.showAppDock===!1),S&&(S.hidden=F.showCompactBar===!1,S.classList.toggle(`is-no-blur`,!!F.compactBarNoBlur),S.classList.toggle(`is-glass`,!!F.compactBarGlass)),document.documentElement.style.setProperty(`--compact-bar-bg-alpha`,F.compactBarNoBlur?`0`:String(F.compactBarAlpha??.78)),ne&&(ne.hidden=F.showTickerBar===!1,ne.classList.toggle(`is-no-blur`,!!F.tickerNoBlur)),document.documentElement.style.setProperty(`--modal-veil-alpha`,{light:`0.94`,balanced:`0.97`,deep:`0.99`}[F.modalVeilMode]||`0.68`),document.documentElement.style.setProperty(`--screen-dim`,String(F.screenDim||0)),document.documentElement.style.setProperty(`--card-scale`,String(F.cardScale??1)),document.documentElement.style.setProperty(`--card-bg-alpha`,F.cardNoBlur?`0`:String(F.cardAlpha??.78));let de=re?Math.max(.08,Math.min(1,Number(F.screensaverAdhkarAlpha??F.adhkarAlpha??.78))):Math.max(.08,Math.min(1,Number(F.adhkarAlpha??.78)));document.documentElement.style.setProperty(`--adhkar-alpha`,String(de));let fe=Math.min(aa,Math.max(ia,Number(F.cardGlow??.6))),pe=Math.min(sa,Math.max(oa,Number(F.cardLight??1))),me=Math.min(la,Math.max(ca,Number(F.cardFrame??1.3))),he=Math.min(.9,.18+fe*.32),ge=Math.min(.95,.36+fe*.32),T=Math.max(1,Math.round(me)),_e=Math.round(fe*20),et=Math.min(.55,fe*.26),tt=Math.min(.2,fe*.08),nt=pe-1;document.documentElement.style.setProperty(`--card-border-px`,`${T}px`),document.documentElement.style.setProperty(`--card-border-alpha`,he.toFixed(2)),document.documentElement.style.setProperty(`--card-border-strong-alpha`,ge.toFixed(2)),document.documentElement.style.setProperty(`--card-glow-spread`,`${_e}px`),document.documentElement.style.setProperty(`--card-glow-alpha`,et.toFixed(2)),document.documentElement.style.setProperty(`--card-inset-alpha`,tt.toFixed(2)),document.documentElement.style.setProperty(`--card-light-rgb`,nt>=0?`255, 255, 255`:`0, 0, 0`),document.documentElement.style.setProperty(`--card-light-alpha`,Math.min(.4,Math.abs(nt)*(nt>=0?.18:.34)).toFixed(3)),document.documentElement.style.setProperty(`--ticker-scale`,String(F.tickerScale??1)),document.documentElement.style.setProperty(`--ticker-bg-alpha`,F.tickerNoBlur?`0`:String(F.tickerAlpha??.76));let E=Math.min(ha,Math.max(ma,Number(F.dockScale??1))),rt=Math.min(_a,Math.max(ga,Number(F.dockFocusScale??1.08))),D=Math.min(to,Math.max(eo,Number(F.dockGlow??.45))),it=F.dockShape||`rounded`,at=Math.min(100,Math.max(0,Number(F.dockRoundness??25))),ot=D===0?.12:Math.min(.7,.1+D*.3),st=Math.round(D*8),ct=Math.min(.5,D*.26),O=Number((D*5).toFixed(1)),lt=Math.min(.24,D*.08),ut=Math.min(.8,.35+D*.45),dt=Math.min(.8,.2+D*.35),ft=Math.round(6+D*12),pt=Math.min(.6,.12+D*.28),mt=Number((D*8).toFixed(1)),ht=`calc(12px * ${E})`,gt=0;it===`sharp`?ht=`2px`:it===`rounded`?ht=`calc(12px * ${E})`:it===`pill`?ht=`999px`:it===`circle`?(ht=`50%`,gt=1):it===`custom`&&(at<=60?(ht=`${(2+at/60*40).toFixed(1)}px`,gt=0):(ht=at>=98?`50%`:`999px`,gt=Number(((at-60)/40).toFixed(3))));let _t=[`app`,`custom`].includes(F.dockGlowColorMode)?F.dockGlowColorMode:`adaptive`,en=Math.min(1,Math.max(0,Number(F.dockBgAlpha??0))),k=document.documentElement.style;if(k.setProperty(`--dock-scale`,String(E)),k.setProperty(`--dock-focus-scale`,String(rt)),k.setProperty(`--dock-glow`,String(D)),k.setProperty(`--dock-border-alpha`,ot.toFixed(2)),k.setProperty(`--dock-glow-px`,`${st}px`),k.setProperty(`--dock-glow-alpha`,ct.toFixed(2)),k.setProperty(`--dock-inset-px`,`${O}px`),k.setProperty(`--dock-inset-alpha`,lt.toFixed(2)),k.setProperty(`--dock-focus-border-alpha`,ut.toFixed(2)),k.setProperty(`--dock-focus-ring-alpha`,dt.toFixed(2)),k.setProperty(`--dock-focus-glow-px`,`${ft}px`),k.setProperty(`--dock-focus-glow-alpha`,pt.toFixed(2)),k.setProperty(`--dock-drop-px`,`${mt}px`),k.setProperty(`--dock-radius`,ht),k.setProperty(`--dock-circle-mix`,String(gt)),k.setProperty(`--dock-bg-alpha`,en.toFixed(2)),k.setProperty(`--dock-bg-blur`,en>.01?`16px`:`0px`),k.setProperty(`--dock-bg-border-alpha`,en>.01?Math.min(.24,en*.28).toFixed(2):`0`),_t===`custom`){let[e,t,n]=r(F.dockGlowColorHex||`#38bdf8`);k.setProperty(`--dock-glow-rgb`,`${e}, ${t}, ${n}`)}else k.removeProperty(`--dock-glow-rgb`);let tn=document.getElementById(`app-dock`);tn&&(tn.classList.toggle(`is-dynamic-app-glow`,_t===`app`),tn.classList.toggle(`is-bg-transparent`,en<=.01));let nn=document.getElementById(`modal-overlay`);nn&&nn.classList.toggle(`hide-modal-hints`,F.showNavHints===!1);let rn=oe.find(e=>e.id===(F.fontUi||`tajawal`))||oe[0],an=se.find(e=>e.id===(F.fontSacred||`amiri`))||se[0],on=ce.find(e=>e.id===(F.fontClock||`tajawal`))||ce[0],sn=Math.min(ro,Math.max(no,Number(F.fontScale??1))),cn=[400,500,700].includes(Number(F.fontWeightMode))?Number(F.fontWeightMode):400;k.setProperty(`--font-ui`,rn.css),k.setProperty(`--font-sacred`,an.css),k.setProperty(`--font-clock`,on.css),k.setProperty(`--font-scale`,sn.toFixed(2)),k.setProperty(`--font-weight-base`,String(cn)),dg()}function hu(e){let t=document.getElementById(e);t&&(t.classList.add(`is-section-highlighted`),window.setTimeout(()=>{t.classList.remove(`is-section-highlighted`)},2e3))}var K={cities:structuredClone(c),locationCache:{},hijriDate:``,markets:[...S],headlines:[...ne],newsCategories:structuredClone(l),sourceNews:{worldNews:[],localNews:[],techNews:[]},leagues:structuredClone(u),matches:[...d],sacredItems:structuredClone(_),sessionWallpapers:[],wallpaperLoading:!1,liveLocalRadiosByCountry:{},liveReciters:[],deviceApps:[],adhanPlaying:!1,adhanStatus:`جاهز`,adhanBannerVisible:!1,lastTriggeredAdhanKey:``,lastTriggeredReminderKey:``,activeAdhanTimerId:null,activeAdhanBannerTimerId:null,notifRuns:{},notifLastDailyKey:``};function q(){return F.location&&typeof F.location.lat==`number`?F.location:hc(F.cityId||`jericho`)}function gu(e){if(e===`fajr`){let e=fe.find(e=>e.id===F.selectedFajrAdhanId);if(e&&e.audioUrl)return e}return de.find(e=>e.id===F.selectedAdhanId)||de[0]}function _u(e){let t=window.AdhanTV;if(!t||typeof t.scheduleAdhan!=`function`||F.adhanEnabled===!1)return;let n=[`fajr`,`dhuhr`,`asr`,`maghrib`,`isha`],r=F.adhanPrayerModes&&typeof F.adhanPrayerModes==`object`?F.adhanPrayerModes:{},i=F.adhanPrayers&&typeof F.adhanPrayers==`object`?F.adhanPrayers:{},{nowMinutes:a}=td(F.location?.timeZone&&F.location.timeZone!==`auto`?F.location.timeZone:`Asia/Hebron`),o=Array.isArray(e)?e:[];for(let e of o){if(!e||!n.includes(e.id)||(r[e.id]||(i[e.id]===!1?`off`:`full`))===`off`)continue;let o=gu(e.id),s=String(o?.audioUrl||``).trim(),c=Number(e.minutes);if(!Number.isFinite(c))continue;let l=c-a;l<0&&(l+=1440);let u=Date.now()+l*6e4;try{t.scheduleAdhan(u,e.id,s)}catch{}}}function ed(e){return`${e.cityId||`custom`}:${Number(e.lat).toFixed(2)},${Number(e.lon).toFixed(2)}`}function td(e){let t=new Date,n=typeof Intl<`u`&&Intl.DateTimeFormat&&Intl.DateTimeFormat().resolvedOptions().timeZone||``,r=`${t.getFullYear()}-${String(t.getMonth()+1).padStart(2,`0`)}-${String(t.getDate()).padStart(2,`0`)}`;if(!e||e===`auto`||n&&e===n||[`Asia/Hebron`,`Asia/Jerusalem`,`Asia/Gaza`,`Asia/Tel_Aviv`].includes(e))return{hour24:t.getHours(),minute:t.getMinutes(),ymd:r,now:t};try{let n=new Intl.DateTimeFormat(`en-GB`,{timeZone:e,hour:`2-digit`,minute:`2-digit`,hour12:!1}).formatToParts(t),r=Number(n.find(e=>e.type===`hour`)?.value??t.getHours()),i=Number(n.find(e=>e.type===`minute`)?.value??t.getMinutes()),a=new Intl.DateTimeFormat(`en-CA`,{timeZone:e,year:`numeric`,month:`2-digit`,day:`2-digit`}).format(t);return{hour24:r===24?0:r,minute:i,ymd:a,now:t}}catch{return{hour24:t.getHours(),minute:t.getMinutes(),ymd:r,now:t}}}function nd(e){let{hour24:t,minute:n}=td(e),r=String(n).padStart(2,`0`);if(F.use24HourClock)return gd(`${String(t).padStart(2,`0`)}:${r}`);let i=t>=12?`م`:`ص`;return`${gd(`${t%12||12}:${r}`)} ${i}`}function rd(e,t=!0){let n=F.location?.countryCode||`PS`,r=D(e.countryCode||`PS`),i={countryCode:String(e.countryCode||r.code).toUpperCase(),countryName:String(e.countryName||r.name),cityId:String(e.cityId||e.id||`custom`),cityName:String(e.cityName||e.name||r.cities[0]?.name||`أريحا`),lat:Number(e.lat??31.8611),lon:Number(e.lon??35.4618),timeZone:e.timeZone&&String(e.timeZone)!==`auto`?String(e.timeZone):String(r.timeZone||`auto`),method:Number(e.method??r.method??3),gl:String(e.gl||r.gl||`PS`),ceid:String(e.ceid||r.ceid||`PS:ar`),source:e.source||`catalog`,accuracyMeters:typeof e.accuracyMeters==`number`?e.accuracyMeters:null};if(F.location=i,F.cityId=i.cityId,F.draftCountryCode=i.countryCode,K.sourceNews.localNews=[],K.hijriDate=``,n!==i.countryCode){F.draftForexQuote=r.currencyCode||`USD`;let e=Array.isArray(F.forexItems)?F.forexItems:[],t=e.filter(e=>!e.isAutoLocal);if(e.some(e=>e.isAutoLocal)){let e=x.find(e=>e.code===r.currencyCode)?.shortName||r.currencyName;F.forexItems=[...te(r.currencyCode||`USD`,e,r.currencySymbol,[`USD`,`JOD`,`EUR`,`SAR`,`EGP`,`AED`,`KWD`,`QAR`,`TRY`]),...t],K.markets=structuredClone(F.forexItems),l0()}}U(),sf(),J(),ip(),Y(F.activeTabIdx,!1),F.modalType&&Q(F.modalType),c0(i),op(i.countryCode,!1),t&&Z(`تم اعتماد الموقع: ${i.cityName} · ${i.countryName}`)}function id(e){let t=q(),n=Array.isArray(F.selectedNewsSources?.[e])?F.selectedNewsSources[e]:uo[e],r=(K.sourceNews[e]||[]).filter(e=>n.includes(e.sourceId));if(r.length>0)return r;let i=t.countryCode===`PS`;return(nt[e]||[]).filter(e=>n.includes(e.sourceId)).map(n=>e===`localNews`?n.sourceId===`city_local`?{...n,source:`أخبار ${t.cityName}`,headline:i?n.headline:`متابعة المستجدات الخدمية والبلدية اليوم في ${t.cityName} (${t.countryName})`,summary:i?n.summary:`ملخص الأخبار المحلية والفعاليات اليومية في ${t.cityName} — اضغط تحديث البيانات الآن لجلب أحدث العناوين المباشرة.`}:i?n:{...n,source:`أخبار ${t.countryName}`,headline:`أبرز العناوين والأخبار المحلية في ${t.countryName} ومدينة ${t.cityName}`,summary:`تغطية إخبارية مخصصة لـ ${t.countryName} تُحدّث مباشرة عبر خلاصات الأخبار المحلية.`}:n)}function ad(e){let t=(Math.round(e)%1440+1440)%1440,n=Math.floor(t/60),r=t%60,i=n>=12?`م`:`ص`;return`${n%12||12}:${String(r).padStart(2,`0`)} ${i}`}function od(e){if(!e||!Array.isArray(e.prayers))return e;let t=F.prayerOffsets&&typeof F.prayerOffsets==`object`?F.prayerOffsets:{};return e.prayers=e.prayers.map(e=>{let n=typeof e.baseMinutes==`number`?e.baseMinutes:Number(e.minutes||0),r=((n+Number(t[e.id]||0))%1440+1440)%1440,i=ad(r),a=e.iqamaDelay>0?ad(r+Number(e.iqamaDelay)):`—`;return{...e,baseMinutes:n,minutes:r,adhan:i,iqama:a}}),e}function sd(){let e=q(),t=ed(e);if(!K.locationCache[t]){let n=K.cities[e.cityId]||K.cities.jericho;K.locationCache[t]=structuredClone(n)}let n=K.locationCache[t];return n.id=e.cityId,n.name=e.cityName,od(n),n}function cd(){let e=q(),t=sd(),{hour24:n,minute:r}=td(e.timeZone),i=n*60+r;for(let e of t.prayers)if(e.minutes>=i){let t=e.minutes-i,n=t===0&&e.iqamaDelay>0,r=t>=60?`${Math.floor(t/60)} س ${t%60} د`:`${t} د`;return{prayer:e,nowMinutes:i,isIqamaPhase:n,remainingLabel:r,countdownSummary:n?`${e.name} ${e.adhan} · الإقامة بعد ${e.iqamaDelay} د`:`${e.name} ${e.adhan} · بعد ${r}`}}let a=t.prayers[0],o=1440-i+a.minutes,s=Math.floor(o/60),c=o%60;return{prayer:a,nowMinutes:i,isIqamaPhase:!1,remainingLabel:`${s} س ${c} د`,countdownSummary:`${a.name} ${a.adhan} · بعد ${s} س ${c} د`}}function ld(){let e=Array.isArray(F.customWallpapers)?F.customWallpapers:[],t=Array.isArray(K.sessionWallpapers)?K.sessionWallpapers:[];return[...s,...e,...t]}function ud(e){let t=e[0]??56,n=e[1]??189,r=e[2]??248,i=Math.min(255,Math.round(t+(255-t)*.48)),a=Math.min(255,Math.round(n+(255-n)*.48)),o=Math.min(255,Math.round(r+(255-r)*.48)),s=Math.max(8,Math.round(t*.56)),c=Math.max(12,Math.round(n*.56)),l=Math.max(24,Math.round(r*.56)),u=document.documentElement.style;u.setProperty(`--accent-light`,`rgb(${i}, ${a}, ${o})`),u.setProperty(`--accent-deep`,`rgb(${s}, ${c}, ${l})`)}function dd(){if(F.themeColorMode===`custom`){let e=r(F.customColorHex||`#38bdf8`),t=n(e);o(e,t,F.colorPullDegree),ud(t);try{window.AndroidHome&&window.AndroidHome.onAccentColor&&window.AndroidHome.onAccentColor(t.join(`,`))}catch{}F.tickerAdaptiveColor===!1&&document.documentElement.style.setProperty(`--ticker-glass-rgb`,`14, 18, 28`)}else{o(us.dominantRgb,us.accentRgb,F.colorPullDegree),ud(us.accentRgb);try{window.AndroidHome&&window.AndroidHome.onAccentColor&&window.AndroidHome.onAccentColor(us.accentRgb.join(`,`))}catch{}F.tickerAdaptiveColor===!1&&document.documentElement.style.setProperty(`--ticker-glass-rgb`,`14, 18, 28`)}}function fd(){ls!==null&&(window.clearInterval(ls),ls=null);let e=Number(F.wallpaperRotateMinutes??5);e<=0||(ls=window.setInterval(()=>{!F.modalType&&!F.screensaver&&md(F.wallpaperIdx+1)},e*60*1e3))}var pd=0;function md(e,t=!1){let r=ld();if(r.length===0)return;F.wallpaperIdx=(e%r.length+r.length)%r.length;let a=r[F.wallpaperIdx],o=a.fallbackAccent||[68,152,210],s=document.getElementById(`wallpaper-a`),c=document.getElementById(`wallpaper-b`),l=cs===`a`?c:s,u=cs===`a`?s:c,d=++pd,f=e=>{us=i(e,o),dd()},p=!1;l.referrerPolicy=`no-referrer`;let m=/\/local-wp\//i.test(a.url);/^https?:/i.test(a.url)&&!m?l.crossOrigin=`anonymous`:l.removeAttribute(`crossorigin`);for(let e of[s,c])e!==l&&e!==u&&(e.classList.contains(`is-active`)||e.classList.contains(`is-fading-in`))&&(e.classList.add(`is-loading`),e.classList.remove(`is-active`,`is-fading-in`),e.offsetWidth,e.classList.remove(`is-loading`));let h=()=>{if(d!==pd)return;if(requestAnimationFrame(()=>{d===pd&&f(l)}),cs=cs===`a`?`b`:`a`,t){l.classList.add(`is-loading`),u.classList.add(`is-loading`),l.classList.remove(`is-fading-in`),l.classList.add(`is-active`),u.classList.remove(`is-active`,`is-fading-in`),l.offsetWidth,l.classList.remove(`is-loading`),u.classList.remove(`is-loading`);return}l.classList.add(`is-loading`),l.classList.remove(`is-active`),l.classList.add(`is-fading-in`),l.offsetWidth,l.classList.remove(`is-loading`),l.classList.add(`is-active`);let e=!1,n=e=>{e.target===l&&e.propertyName===`opacity`&&r()},r=()=>{e||(e=!0,l.removeEventListener(`transitionend`,n),d===pd&&(u.classList.add(`is-loading`),u.classList.remove(`is-active`,`is-fading-in`),u.offsetWidth,u.classList.remove(`is-loading`),l.classList.remove(`is-fading-in`)))};l.addEventListener(`transitionend`,n),window.setTimeout(r,780)};l.onload=()=>{d===pd&&(/^https?:/i.test(a.url)&&!m&&l.naturalWidth>0&&(l.naturalWidth<1e3||l.naturalHeight<560)?(Array.isArray(F.customWallpapers)&&(F.customWallpapers=F.customWallpapers.filter(e=>e.url!==a.url),U()),window.setTimeout(()=>md(e+1,t),0)):typeof l.decode==`function`?l.decode().then(h).catch(h):h())},l.onerror=()=>{if(d===pd){if(!p&&/^https?:/i.test(a.url)&&!m)p=!0,l.removeAttribute(`crossorigin`),l.referrerPolicy=`no-referrer`,l.src=a.url;else{if(/^https?:/i.test(a.url)&&!m&&Array.isArray(F.customWallpapers)){let n=F.customWallpapers.length;if(F.customWallpapers=F.customWallpapers.filter(e=>e.url!==a.url),F.customWallpapers.length!==n){U(),window.setTimeout(()=>md(e,t),0);return}}us={dominantRgb:o,accentRgb:n(o)},dd()}}},l.src=a.url,U()}function hd(e){let t=[`٠`,`١`,`٢`,`٣`,`٤`,`٥`,`٦`,`٧`,`٨`,`٩`];return String(e).replace(/[0-9]/g,e=>t[Number(e)]||e)}function gd(e){return F.clockNumerals===`ar`?hd(e):e}function _d(e,t,i,a,o=1,s=0){let c=(e%12+t/60)*30,l=(t+i/60)*6,u=i*6,d=``;for(let e=0;e<12;e++){let t=e*30*Math.PI/180,n=Math.round(100+74*Math.sin(t)),r=Math.round(100-74*Math.cos(t)),i=Math.round(100+86*Math.sin(t)),a=Math.round(100-86*Math.cos(t));d+=`<line x1="${n}" y1="${r}" x2="${i}" y2="${a}" class="analog-tick-hour" />`}for(let e=0;e<60;e++){if(e%5==0)continue;let t=e*6*Math.PI/180,n=Math.round(100+80*Math.sin(t)),r=Math.round(100-80*Math.cos(t)),i=Math.round(100+86*Math.sin(t)),a=Math.round(100-86*Math.cos(t));d+=`<line x1="${n}" y1="${r}" x2="${i}" y2="${a}" class="analog-tick-min" />`}let f=``;if(a){let e=[`١٢`,`٣`,`٦`,`٩`],t=[{x:100,y:38},{x:166,y:105},{x:100,y:172},{x:34,y:105}];f=e.map((e,n)=>`<text x="${t[n].x}" y="${t[n].y}" font-family="var(--font-ui)" font-size="14" font-weight="700" fill="rgba(255,255,255,0.85)" text-anchor="middle" dominant-baseline="middle">${e}</text>`).join(``)}let p=F!==void 0&&F.themeColorMode===`custom`?n(r(F.customColorHex||`#38bdf8`)):us?.accentRgb||[56,189,248],m=p[0]??56,h=p[1]??189,g=p[2]??248,_=`rgb(${Math.min(255,Math.round(m+(255-m)*.48))},${Math.min(255,Math.round(h+(255-h)*.48))},${Math.min(255,Math.round(g+(255-g)*.48))})`,v=`rgb(${m},${h},${g})`;`${Math.max(8,Math.round(m*.56))}${Math.max(12,Math.round(h*.56))}${Math.max(24,Math.round(g*.56))}`;let y=F!==void 0&&F.screensaver?F.ssClockGradientDirection??F.screensaverClockGradientDirection??`to-bottom`:(F===void 0?null:F.clockGradientDirection)??`to-bottom`,b=y===`to-left`?`x1="100%" y1="0%" x2="0%" y2="0%"`:y===`to-right`?`x1="0%" y1="0%" x2="100%" y2="0%"`:y===`to-top`?`x1="0%" y1="100%" x2="0%" y2="0%"`:`x1="0%" y1="0%" x2="0%" y2="100%"`;return`
    <div class="analog-clock-container" style="transform:scale(${o}); opacity:${1-s};">
      <svg class="analog-clock-svg" width="160" height="160" viewBox="0 0 200 200" aria-label="ساعة عقارب">
        <defs>
          <linearGradient id="adaptiveClockGrad" ${b}>
            <stop offset="0%" stop-color="#ffffff" />
            <stop offset="30%" stop-color="#ffffff" />
            <stop offset="46%" stop-color="${_}" />
            <stop offset="72%" stop-color="${v}" />
            <stop offset="100%" stop-color="${v}" />
          </linearGradient>
        </defs>
        <circle cx="100" cy="100" r="92" class="analog-clock-dial" />
        ${d}
        ${f}
        <line x1="100" y1="100" x2="100" y2="48" class="analog-hand-hour" style="transform:rotate(${c}deg);" />
        <line x1="100" y1="100" x2="100" y2="30" class="analog-hand-min" style="transform:rotate(${l}deg);" />
        <line x1="100" y1="116" x2="100" y2="24" class="analog-hand-sec" style="transform:rotate(${u}deg);" />
        <circle cx="100" cy="100" r="4.5" class="analog-center-cap" />
      </svg>
    </div>
  `}function ef(e,t){e&&os.get(e)!==t&&(os.set(e,t),e.innerHTML=t)}function tf(e,t){e&&e.className!==t&&(e.className=t)}function nf(e,t){if(!e)return;let n=String(t);e.textContent!==n&&(e.textContent=n)}var rf=``,af=``;function J(){let e=F.modalType===`settings`,t=q(),n=t.timeZone&&t.timeZone!==`auto`?t.timeZone:void 0,{hour24:r,minute:i,now:a}=td(t.timeZone),o=String(i).padStart(2,`0`),s=F.use24HourClock?``:r>=12?`م`:`ص`,c=F.use24HourClock?String(r).padStart(2,`0`):String(r%12||12),l=gd(`${c}:${o}`),u=document.getElementById(`digital-clock`),d=F.clockAdaptiveColor?` is-clock-adaptive`:``,f=F.screensaver?F.screensaverClockStyle||`analog-simple`:F.clockStyle||`classic`,p=[`amiri-royal`,`kufi-arch`,`gradient`,`accent`].includes(f)?`classic`:f===`digital-gradient`?`digital-modern`:f,m=[`ruqaa`,`kufi`,`amiri`,`diwani`,`arabic-thin`,`digital-arabic`];if(p===`analog-simple`||p===`analog-classic`){if(u){let e=F.screensaver?Number(F.screensaverClockScale??1.1):1,t=F.screensaver?Number(F.screensaverClockAlpha??0):0;ef(u,_d(r,i,a.getSeconds?a.getSeconds():0,p===`analog-classic`,e,t)),tf(u,`digital-clock is-analog-mode${d}`)}}else if(u){let e=F.screensaver?Number(F.screensaverClockScale??1.1):1,t=F.screensaver?Number(F.screensaverClockAlpha??0):0,n=m.includes(p)?hd(`${c}:${o}`):l;ef(u,`<span class="clock-time" id="clock-time">${n}</span><span class="clock-period" id="clock-period" ${F.use24HourClock?`hidden`:``}>${s}</span>`);let r=e===1?``:`scale(${e})`;u.style.transform!==r&&(u.style.transform=r);let i=t>0?String(1-t):``;u.style.opacity!==i&&(u.style.opacity=i),tf(u,`digital-clock clock-style-${p||`classic`}${d}`),rf&&rf!==n&&u&&(u.classList.remove(`is-minute-pulse`),u.offsetWidth,u.classList.add(`is-minute-pulse`)),rf=n}let h=K.hijriDate;if(!h)try{h=new Intl.DateTimeFormat(`ar-SA-u-ca-islamic-umalqura`,{timeZone:n,weekday:`long`,day:`numeric`,month:`long`,year:`numeric`}).format(a)}catch{h=`الجمعة · جمادى الآخرة 1448 هـ`}let g=``;try{g=new Intl.DateTimeFormat(`ar-EG`,{timeZone:n,day:`numeric`,month:`long`,year:`numeric`}).format(a)}catch{g=`5 ديسمبر 2026`}let _=F.screensaver?F.screensaverDateFormat||`both`:F.dateFormat||`both`,v=document.getElementById(`date-hijri`),y=document.getElementById(`date-gregorian`),b=document.getElementById(`ss-date-hijri`),x=document.getElementById(`ss-date-greg`);v&&(v.hidden=_===`gregorian`,nf(v,h)),y&&(y.hidden=_===`hijri`,nf(y,g)),b&&(b.hidden=_===`gregorian`,nf(b,h)),x&&(x.hidden=_===`hijri`,nf(x,g));let ee=r>=15||r<4,te=document.getElementById(`adhkar-label`),S=document.getElementById(`adhkar-meta`),ne=Object.values(F.adhkarRemaining).reduce((e,t)=>e+Number(t),0);te&&(te.textContent=ee?`أذكار المساء`:`أذكار الصباح`),S&&(S.textContent=`${ne} ذكراً · اضغط موافق`),lp();let re=document.getElementById(`ss-prayer-line`);if(re){let e=F.screensaver&&F.screensaverShowPrayerLine!==!1;if(re.hidden=!e,e)try{let e=cd();re.textContent=`${e.prayer.name} ${e.prayer.adhan} · بعد ${e.remainingLabel}`}catch{}}try{let e=document.getElementById(`ticker-progress-fill`);if(e&&tickerAnimation&&tickerDurationMs>0){let t=Number(tickerAnimation.currentTime||0)%tickerDurationMs;e.style.transform=`scaleX(${Math.max(0,Math.min(1,t/tickerDurationMs))})`}}catch{}let C=`${r}:${i}`;C!==af&&(af=C,!e&&!F.screensaver&&W()[F.activeTabIdx]===`imsakiyyah`&&Y(F.activeTabIdx,!1)),e||(of(),ah())}function of(){let e=document.getElementById(`compact-info-bar`);if(!e)return;let t=q(),n=sd(),r=F.screensaver&&F.screensaverInfoSource===`custom`&&Array.isArray(F.screensaverSlots)&&F.screensaverSlots.length===3?F.screensaverSlots:Array.isArray(F.compactBarSlots)&&F.compactBarSlots.length===3?F.compactBarSlots:co,i=e=>{if(e===`prayer`){let e=cd();return{icon:`<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 2v2"/><path d="M12 14l4-4"/><circle cx="12" cy="14" r="8"/></svg>`,text:e.countdownSummary,label:`الصلاة القادمة`,value:`${e.prayer.name} ${e.prayer.adhan}`,sub:`بعد ${e.remainingLabel}`}}if(e===`islamicEvents`){let e=ut(t.timeZone)[0];return{icon:`<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>`,text:e?`${e.name} · ${e.countdownLabel}`:`المناسبات الدينية`,label:e?e.name:`المناسبات الدينية`,value:e?e.countdownLabel:`—`,sub:e?`يبدأ ${e.gregDateLabel}`:`أضف المناسبات من الإعدادات`}}if(e===`match`){let e=K.matches[0];return{icon:`<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="10"/><polygon points="12 7 16 10 14.5 15 9.5 15 8 10"/></svg>`,text:e?`${e.home} × ${e.away} · ${e.scoreOrTime}`:`لا توجد مباريات حالياً`,label:`المباريات`,value:e?`${e.home} × ${e.away}`:`لا توجد مباريات`,sub:e?e.scoreOrTime:`سيظهر الجدول عند توفره`}}if(e===`notes`){let e=(Array.isArray(F.notesTasks)?F.notesTasks:[]).filter(e=>!e.done);return{icon:`<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 6h11"/><path d="M9 12h11"/><path d="M9 18h11"/><path d="M5 6h.01"/><path d="M5 12h.01"/><path d="M5 18h.01"/></svg>`,text:e.length>0?`المهام (${e.length}): ${e[0].text}`:`المذكرة: لا توجد مهام معلقة`,label:`المهام`,value:e.length>0?`${e.length} مهمة`:`لا مهام`,sub:e.length>0?e[0].text:`المذكرة فارغة`}}if(e===`birthdays`){let e=pt(F.birthdays||[],t.timeZone)[0];return{icon:`<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="8" width="18" height="13" rx="2"/><path d="M12 8v13"/><path d="M3 12h18"/><path d="M7.5 8a2.5 2.5 0 0 1 0-5C9 3 12 8 12 8s3-5 4.5-5a2.5 2.5 0 0 1 0 5"/></svg>`,text:e?`عيد ميلاد ${e.name} · ${e.countdownLabel}`:`أعياد الميلاد: أضف مناسبة`,label:`أعياد الميلاد`,value:e?e.countdownLabel:`—`,sub:e?`${e.name} · ${e.dateLabel}`:`أضف مناسبة`}}if(e===`nationalEvents`){let e=ft(t.countryCode,t.countryName,t.timeZone)[0];return{icon:`<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z"/><line x1="4" y1="22" x2="4" y2="15"/></svg>`,text:e?`${e.name} · ${e.countdownLabel}`:`مناسبات ${t.countryName}`,label:e?e.name:`مناسبات ${t.countryName}`,value:e?e.countdownLabel:`—`,sub:e?e.gregDateLabel:``}}if(e===`globalEvents`){let e=dt(t.timeZone)[0];return{icon:`<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="10"/><line x1="2" y1="12" x2="22" y2="12"/><path d="M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z"/></svg>`,text:e?`${e.name} · ${e.countdownLabel}`:`المناسبات العالمية`,label:e?e.name:`المناسبات العالمية`,value:e?e.countdownLabel:`—`,sub:e?e.gregDateLabel:``}}return{icon:`<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/></svg>`,text:`${t.cityName}: ${n.weather.currentTemp}° · ${n.weather.condition}`,label:t.cityName,value:`${n.weather.currentTemp}° ${n.weather.condition}`,sub:`${n.weather.high}° / ${n.weather.low}°`}},a=r.filter(e=>e.visible!==!1),o=!!F.screensaver;ef(e,a.map(e=>{let t=i(e.type);return o?`<div class="compact-info-item ss-info-card">${t.icon}<div class="ss-info-text"><span class="ss-info-label">${P(t.label)}</span><span class="ss-info-value">${P(t.value)}</span><span class="ss-info-sub">${P(t.sub)}</span></div></div>`:`<div class="compact-info-item">${t.icon}<span>${P(t.text)}</span></div>`}).join(``))}function sf(){let e=q(),t=sd().weather,n=document.getElementById(`top-weather-temp`),r=document.getElementById(`top-weather-cond`),i=document.getElementById(`top-weather-sub`);n&&(n.textContent=`${t.currentTemp}°`),r&&(r.textContent=t.condition),i&&(i.textContent=`${e.cityName} · ${t.high}° / ${t.low}°`);let a=document.getElementById(`top-weather-icon`);a&&(a.innerHTML=mt(t.icon||`cloudy`,`weather-badge-icon`));let o=document.getElementById(`ss-weather-icon`);o&&(o.innerHTML=mt(t.icon||`cloudy`,`ss-weather-icon`));let s=document.getElementById(`ss-weather-temp`),c=document.getElementById(`ss-weather-cond`),l=document.getElementById(`ss-weather-sub`);s&&(s.textContent=`${t.currentTemp}°`),c&&(c.textContent=t.condition),l&&(l.textContent=`${e.cityName} · ${t.high}° / ${t.low}°`)}function cf(e){let t=q(),n=e||t.timeZone,r=Math.max(-3,Math.min(3,Number(F.hijriOffsetDays||0))),i=e=>{try{let t=new Intl.DateTimeFormat(`en-u-ca-islamic-umalqura`,{timeZone:n&&n!==`auto`?n:void 0,day:`numeric`,month:`numeric`,year:`numeric`}).formatToParts(e);return{day:Number(t.find(e=>e.type===`day`)?.value||0),month:Number(t.find(e=>e.type===`month`)?.value||0),year:Number(t.find(e=>e.type===`year`)?.value||0)}}catch{return{day:0,month:0,year:0}}},a=Date.now(),o=i(new Date(a+r*864e5)),s=o.month===9,c=null;if(!s)for(let e=1;e<=420;e+=1){let t=i(new Date(a+(e+r)*864e5));if(t.month===9&&t.day===1){c=e;break}}return{day:o.day,month:o.month,year:o.year,inRamadan:s,daysToRamadan:c}}function lf(e){let t=Math.max(0,Math.round(e)),n=Math.floor(t/60),r=t%60;return n<=0?`${r} د`:`${n} س ${r} د`}function uf(e){let t=(Math.round(e)%1440+1440)%1440,n=Math.floor(t/60),r=t%60;if(F.use24HourClock)return gd(`${String(n).padStart(2,`0`)}:${String(r).padStart(2,`0`)}`);let i=n>=12?`م`:`ص`;return`${gd(`${n%12||12}:${String(r).padStart(2,`0`)}`)} ${i}`}function df(e){let t=sd(),n=cd();if(e===`prayer`){let e=t.prayers.map(e=>`
          <div class="card-row ${e.id===n.prayer.id?`is-accented`:``}">
            <span class="card-row-label">${e.name}</span>
            <span class="card-row-value">${e.adhan}</span>
          </div>
        `).join(``);return{title:ui.prayer,subtitle:`${t.name} · ${n.prayer.name} القادمة`,html:`<div class="card-rows">${e}</div>`}}if(e===`imsakiyyah`){let e=q().timeZone,n=cf(e),r=t.prayers.find(e=>e.id===`fajr`),i=t.prayers.find(e=>e.id===`maghrib`),a=Number(r?.minutes??300),o=Math.max(5,Math.min(30,Number(F.imsakOffsetMinutes??10))),s=((a-o)%1440+1440)%1440,c=Number(i?.minutes??1080),l=td(e),u=l.hour24*60+l.minute,d=`العد التنازلي لرمضان`,f=`قريباً`;if(n.inRamadan){if(u<s)d=`العد التنازلي للإمساك`,f=lf(s-u);else if(u<c)d=`العد التنازلي للإفطار`,f=lf(c-u);else{let e=((Number(t.prayerDays?.[1]?.prayers?.find(e=>e.id===`fajr`)?.minutes??a)-o)%1440+1440)%1440;d=`العد التنازلي لإمساك الغد`,f=lf(1440-u+e)}}else n.daysToRamadan!==null&&(f=n.daysToRamadan===0?`اليوم`:`${n.daysToRamadan} يوم`);let p=`
      <div class="card-row is-accented">
        <span class="card-row-label">اليوم الرمضاني</span>
        <span class="card-row-value">${P(n.inRamadan?`رمضان ${n.day}`:n.daysToRamadan===null?`—`:n.daysToRamadan===0?`رمضان كريم`:`بعد ${n.daysToRamadan} يوم`)}</span>
      </div>
      <div class="card-row">
        <span class="card-row-label">وقت الإمساك</span>
        <span class="card-row-value">${P(uf(s))}</span>
      </div>
      <div class="card-row">
        <span class="card-row-label">وقت الفجر</span>
        <span class="card-row-value">${P(r?.adhan||uf(a))}</span>
      </div>
      <div class="card-row">
        <span class="card-row-label">وقت الإفطار (المغرب)</span>
        <span class="card-row-value">${P(i?.adhan||uf(c))}</span>
      </div>
      <div class="card-row is-accented">
        <span class="card-row-label">${P(d)}</span>
        <span class="card-row-value">${P(f)}</span>
      </div>
    `;return{title:ui.imsakiyyah,subtitle:n.inRamadan?`رمضان ${n.day} · اضغط OK لجدول 30 يوماً`:`اضغط OK لجدول 30 يوماً كاملاً`,html:`<div class="card-rows">${p}</div>`}}if(e===`weather`){let e=t.weather.fiveDay.map(e=>`
        <div class="card-row">
          <span class="card-row-label">
            ${mt(e.icon,`row-icon`)}
            <span>${e.day}</span>
            <span class="row-muted-note">${e.condition}</span>
          </span>
          <span class="card-row-value">${e.high}° / ${e.low}°</span>
        </div>
      `).join(``);return{title:ui.weather,subtitle:`طقس ${t.name} · 5 أيام`,html:`<div class="card-rows">${e}</div>`}}if(e===`news`){let e=K.newsCategories[F.newsCategoryIdx]||K.newsCategories[0],t=e.items.slice(0,3).map(e=>`
        <div class="news-row">
          <div class="news-headline">${e.headline}</div>
          <div class="news-meta">${e.source} · ${e.time}</div>
        </div>
      `).join(``);return{title:e.label,subtitle:`اضغط OK لقراءة التفاصيل`,html:`<div class="card-rows">${t}</div>`}}if(e===`standings`){let e=K.leagues[F.leagueId]||K.leagues.laliga,t=e.standings.slice(0,5).map(e=>`
          <div class="card-row ${e.team===F.favoriteTeam?`is-accented`:``}">
            <span class="card-row-label">
              <span class="row-rank">${e.rank}.</span>
              <span>${e.team}</span>
              <span class="row-muted-note">${e.played} مباراة</span>
            </span>
            <span class="card-row-value">${e.points} نقطة</span>
          </div>
        `).join(``);return{title:e.name,subtitle:`الفريق المفضل: ${F.favoriteTeam}`,html:`<div class="card-rows">${t}</div>`}}if(e===`matches`){let e=K.matches.slice(0,4).map(e=>`
        <div class="card-row">
          <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
            <span class="match-row-title">${e.home} × ${e.away}</span>
            <span class="match-row-sub">${e.channel} · ${e.commentator}</span>
          </div>
          <span class="card-row-value ${e.status===`مباشر`?`match-live-tag`:``}">${e.scoreOrTime}</span>
        </div>
      `).join(``);return{title:ui.matches,subtitle:`بث مباشر وجدول اليوم`,html:`<div class="card-rows">${e}</div>`}}if(e===`notes`){let e=Array.isArray(F.notesTasks)?F.notesTasks:[],t=[...e].sort((e,t)=>Number(!!e.done)-Number(!!t.done)),n=e.filter(e=>!e.done).length,r=t.length===0?`<div class="card-row"><span class="card-row-label" style="color:var(--text-muted);">لا توجد مذكرات أو مهام مضافة بعد</span><span class="card-row-value">اضغط OK للإضافة</span></div>`:t.slice(0,5).map((e,t)=>`
              <div class="card-row ${!e.done&&t===0?`is-accented`:``}">
                <span class="card-row-label ${e.done?`note-done-text`:``}">
                  <span class="row-muted-note" style="margin-inline-start:0;">${P(e.kind||`مهمة`)} ·</span>
                  <span>${P(e.text)}</span>
                </span>
                <span class="card-row-value">${e.done?`تم ✓`:`قيد الانتظار`}</span>
              </div>
            `).join(``);return{title:ui.notes,subtitle:`${n} قيد الانتظار · اضغط OK للإضافة والإدارة`,html:`<div class="card-rows">${r}</div>`}}if(e===`birthdays`){let e=q(),t=pt(F.birthdays||[],e.timeZone),n=t.length===0?`<div class="card-row"><span class="card-row-label" style="color:var(--text-muted);">لا توجد أعياد ميلاد مسجّلة</span><span class="card-row-value">اضغط OK للإضافة</span></div>`:t.slice(0,5).map((e,t)=>`
              <div class="card-row ${t===0?`is-accented`:``}">
                <span class="card-row-label">
                  <span>${P(e.name)}</span>
                  <span class="row-muted-note">${e.dateLabel}</span>
                </span>
                <span class="card-row-value">${e.countdownLabel}</span>
              </div>
            `).join(``);return{title:ui.birthdays,subtitle:t[0]?`الأقرب: ${t[0].name} (${t[0].countdownLabel})`:`اضغط OK لإضافة عيد ميلاد`,html:`<div class="card-rows">${n}</div>`}}if(e===`islamicEvents`){let e=ut(q().timeZone).slice(0,5).map((e,t)=>`
        <div class="card-row ${t===0?`is-accented`:``}">
          <span class="card-row-label">
            <span>${e.name}</span>
            <span class="row-muted-note">${e.hijriDateLabel}</span>
          </span>
          <span class="card-row-value">${e.countdownLabel}</span>
        </div>
      `).join(``);return{title:ui.islamicEvents,subtitle:`مربوط بالتقويم الهجري · اضغط OK للجدول الكامل`,html:`<div class="card-rows">${e}</div>`}}if(e===`nationalEvents`){let e=q(),t=ft(e.countryCode,e.countryName,e.timeZone).slice(0,5).map((e,t)=>`
        <div class="card-row ${t===0?`is-accented`:``}">
          <span class="card-row-label">
            <span>${P(e.name)}</span>
            <span class="row-muted-note">${P(e.gregDateLabel)}</span>
          </span>
          <span class="card-row-value">${P(e.countdownLabel)}</span>
        </div>
      `).join(``);return{title:`${ui.nationalEvents} · ${e.countryName}`,subtitle:`مرتبطة بالبلد المختار · اضغط OK للجدول الكامل`,html:`<div class="card-rows">${t}</div>`}}if(e===`globalEvents`){let e=dt(q().timeZone).slice(0,5).map((e,t)=>`
        <div class="card-row ${t===0?`is-accented`:``}">
          <span class="card-row-label">
            <span>${e.name}</span>
            <span class="row-muted-note">${e.gregDateLabel}</span>
          </span>
          <span class="card-row-value">${e.countdownLabel}</span>
        </div>
      `).join(``);return{title:ui.globalEvents,subtitle:`مربوط بالتقويم الميلادي · اضغط OK للجدول الكامل`,html:`<div class="card-rows">${e}</div>`}}if(e===`worldNews`||e===`localNews`||e===`techNews`){let t=q(),n=id(e),r=F.selectedNewsSources?.[e]||[],i=e===`localNews`?`${t.cityName} · ${t.countryName} (${r.length} مصادر)`:`${r.length} مصادر مختارة · اضغط OK للتفاصيل`,a=n.length===0?`<div class="news-row"><div class="news-headline">اختر مصدراً واحداً على الأقل من الإعدادات</div></div>`:n.slice(0,3).map(e=>`
              <div class="news-row">
                <div class="news-headline">${P(e.headline)}</div>
                <div class="news-meta">${P(e.source)} · ${P(e.time)}</div>
              </div>
            `).join(``);return{title:ui[e],subtitle:i,html:`<div class="card-rows">${a}</div>`}}let r=K.sacredItems[F.sacredIdx%K.sacredItems.length];return{title:ui.sacred,subtitle:`اضغط OK للتفسير والشرح`,html:`
      <div class="verse-hadith-wrap">
        <div class="sacred-block">
          <div class="quran-text">${function(e){return P(e).replace(/[﴿﴾]/g,e=>`<span class="quran-bracket">${e}</span>`)}(r.verse)}</div>
          <div class="sacred-ref">${P(r.surah)}</div>
        </div>
        <div class="sacred-block">
          <div class="hadith-text">${P(r.hadith)}</div>
          <div class="sacred-ref">${P(r.hadithSource)}</div>
        </div>
      </div>
    `}}function Y(e,t=!0){dg();let n=W(),r=(e+n.length)%n.length;r===n.indexOf(`news`)&&r!==F.activeTabIdx&&(F.newsCategoryIdx=(F.newsCategoryIdx+1)%K.newsCategories.length),F.activeTabIdx=r;let i=document.getElementById(`card-body-viewport`),a=document.getElementById(`card-body-content`),o=document.getElementById(`card-tab-title`),s=document.getElementById(`card-tab-subtitle`);if(!i||!a||!o||!s)return;let c=i.getBoundingClientRect().height,{title:l,subtitle:u,html:d}=df(n[F.activeTabIdx]);o.textContent=l,s.textContent=u,i.style.height=c?`${c}px`:`auto`,a.classList.remove(`is-sliding-in`),a.innerHTML=d,i.scrollTop=0,a.offsetWidth;let f=a.scrollHeight,p=i.parentElement,m=p?p.querySelector(`.card-header`):null,h=p?p.querySelector(`.card-footer`):null,g=(m?m.offsetHeight:0)+(h?h.offsetHeight:0)+24,_=p?Math.max(80,p.clientHeight-g):f,v=Math.min(f,_);i.style.height=`${v}px`,a.classList.add(`is-sliding-in`),window.setTimeout(()=>{i&&(i.style.height=`auto`)},330),function(){let e=document.getElementById(`card-dots`);e&&(e.innerHTML=W().map((e,t)=>`
      <button
        type="button"
        class="card-dot ${t===F.activeTabIdx?`is-active`:``}"
        aria-label="${ui[e]}"
        aria-selected="${t===F.activeTabIdx?`true`:`false`}"
        data-tab-idx="${t}"
      ></button>
    `).join(``))}(),t&&d1()}var ff=``;function X(){let e=document.getElementById(`app-dock`);if(!e)return;let t=JSON.stringify([sl(),F.experimentalMode===!0,Array.isArray(F.expAppHidden)?F.expAppHidden:[],F.dockShape,Number(F.dockRoundness??25),F.dockGlowColorMode,Number(F.dockBgAlpha??0),F.dockSortByUsage!==!1,F.appLaunchCounts||{}]);if(t===ff)return;ff=t;let n=nl(),r=new Map(n.map(e=>[e.id,e])),i=sl().map(e=>r.get(e)).filter(Boolean),a=F.dockShape||`rounded`,o=Number(F.dockRoundness??25),s=a===`circle`||a===`custom`&&o>=82,c=a===`leaf`||a===`chamfer`||a===`hexagon`?`shape-${a}`:``;e.classList.toggle(`is-dynamic-app-glow`,F.dockGlowColorMode===`app`),e.classList.toggle(`is-bg-transparent`,Number(F.dockBgAlpha??0)<=.01);let l=F.experimentalMode===!0,u=new Set(Array.isArray(F.expAppHidden)?F.expAppHidden:[]);e.innerHTML=(l?i.filter(e=>!u.has(e.id)&&!(e.packageName&&u.has(`device:`+e.packageName))):i).map(e=>{let t=e.banner||``,n=e.iconUrl||e.icon||``,r=!t&&!!e.packageName,i=e.dominantColor||e.glowRgb||`96, 178, 224`,a=String(i).includes(`,`)?i:fo(i),o=F.expGlowColorMode===`unified`?`56, 189, 248`:a,u=!l||F.expShowAppNames!==!1;if(!l){let t=e.banner||``,n=t?`background-image:url('${P(t)}');background-size:cover;background-repeat:no-repeat;background-position:center;background-color:#0f172a;`:`background:${P(e.bg)};`;return`
      <button
        type="button"
        class="app-card focusable ${c} ${s?`is-compact-shape`:``}"
        data-zone="dock"
        data-action="launch-app"
        data-app-id="${P(e.id)}"
        data-app-name="${P(e.name)}"
        style="${n}color:${P(e.color)};--card-glow-rgb:${P(e.glowRgb||`96, 178, 224`)};"
        role="listitem"
      >
        ${t?``:e.iconUrl?`<img class="app-card-icon${e.packageName?` app-card-icon--fill`:``}" src="${P(e.iconUrl)}" alt="" loading="lazy" decoding="async" />`:ht(e.iconType)}
        ${t?``:`<span class="app-card-label">${P(e.badgeText)}</span>`}
      </button>
    `}let d=t?`background-image:url('${P(t)}');background-size:cover;background-position:center;`:r?`background:linear-gradient(135deg, ${P(i)}, rgba(0,0,0,0.6));`:`background:${P(e.bg)};`;return`
      <button
        type="button"
        class="app-card focusable app-card--exp ${c} ${s?`is-compact-shape`:``} ${r?`is-phone-app`:``}"
        data-zone="dock"
        data-action="launch-app"
        data-app-id="${P(e.id)}"
        data-app-name="${P(e.name)}"
        style="${d} color:${P(e.color)}; --card-glow-rgb:${P(o)}; --exp-dominant:${P(i)};"
        role="listitem"
      >
        <div class="app-card-media">
          ${t?``:r?n?`<img class="app-card-icon app-card-icon--center" src="${P(n)}" alt="" loading="lazy" decoding="async" />`:ht(e.iconType):e.iconUrl?`<img class="app-card-icon" src="${P(e.iconUrl)}" alt="" loading="lazy" decoding="async" />`:ht(e.iconType)}
        </div>
        ${u&&!t?`<span class="app-card-label app-card-label--external">${P(e.badgeText||e.name)}</span>`:``}
      </button>
    `}).join(``),dg(),pu()}var pf=``,mf=``,hf=0,gf=null;function _f(e,t){let n=Math.max(8,t/1e3);hf>0&&Math.abs(n-hf)<=Math.max(.4,hf*.04)||(hf=n,e.style.setProperty(`--ticker-duration`,`${n.toFixed(2)}s`))}function ep(e){gf||typeof ResizeObserver!=`function`||(gf=new ResizeObserver(()=>{let t=e.querySelector(`.ticker-group`);if(!t)return;let n=t.getBoundingClientRect().width;if(n<40)return;let r=Math.max(10,Number(ul())),i=F.tvSmoothMode===!1?1:2;_f(e,n/r*1e3*i)})).observe(e)}function tp(e){let t=document.createElement(`span`);if(t.className=`ticker-item`,t.dataset.kind=e,e===`market`){let e=document.createElement(`span`),n=document.createElement(`span`);n.className=`ticker-val`;let r=document.createElement(`span`);r.className=`ticker-delta`,r.hidden=!0,t.appendChild(e),t.appendChild(n),t.appendChild(r)}else if(e===`news`){let e=document.createElement(`span`);e.className=`ticker-badge`;let n=document.createElement(`span`);t.appendChild(e),t.appendChild(n)}else t.appendChild(document.createElement(`span`));return t}function np(e,t){let n=e.children;if(t.kind===`market`){nf(n[0],t.label||``),nf(n[1],t.value||`مباشر`);let e=n[2],r=t.delta?`${t.trend===`down`?`▼`:`▲`} ${t.delta}`:``;nf(e,r),e.hidden=!r;let i=`ticker-delta ${t.trend===`down`?`is-down`:`is-up`}`;e.className!==i&&(e.className=i)}else t.kind===`news`?(nf(n[0],`[${t.badge||``}]`),nf(n[1],t.text||``)):nf(n[0],t.text||``)}function rp(e,t){let n=t.map(e=>e.kind).join(`|`);if(e.dataset.tickerSignature!==n){e.dataset.tickerSignature=n,e.innerHTML=``;for(let n of t){e.appendChild(tp(n.kind));let t=document.createElement(`span`);t.className=`ticker-dot`,t.setAttribute(`aria-hidden`,`true`),e.appendChild(t)}}let r=e.querySelectorAll(`.ticker-item`);for(let e=0;e<t.length;e+=1)np(r[e],t[e])}function ip(){let e=document.getElementById(`ticker-track`);if(!e)return;e.style.animation===`none`&&(e.style.animation=``);let t=F.tickerSections||lo,n=[];if(t.markets){let e=Array.isArray(K.markets)&&K.markets.length>0?K.markets:Array.isArray(F.forexItems)?F.forexItems:[];for(let t of e)n.push({kind:`market`,label:t.label,value:t.value,delta:t.delta,trend:t.trend})}let r=(e,t)=>{for(let r of t.filter(Boolean).slice(0,5))n.push({kind:`news`,badge:e,text:r})};if(t.localNews&&r(`محلي`,id(`localNews`).map(e=>e.headline)),t.worldNews&&r(`عالمي`,id(`worldNews`).map(e=>e.headline)),t.techNews&&r(`تقنية`,id(`techNews`).map(e=>e.headline)),t.sportsNews){let e=(K.newsCategories.find(e=>e.id===`sports`)?.items||[]).map(e=>e.headline);e.length>0&&r(`رياضة`,e)}if(n.length===0&&n.push({kind:`text`,text:`اختر قسم محتوى من إعدادات الشريط المتحرك لعرض الأخبار والأسعار المباشرة`}),e.querySelectorAll(`.ticker-group`).length!==2){e.innerHTML=``;for(let t=0;t<2;t+=1){let n=document.createElement(`div`);n.className=`ticker-group`,t===1&&n.setAttribute(`aria-hidden`,`true`),e.appendChild(n)}ep(e)}e.querySelectorAll(`.ticker-group`).forEach(e=>{rp(e,n)});let i=Math.max(10,Number(ul()));requestAnimationFrame(()=>{let t=e.querySelector(`.ticker-group`);if(!t)return;let n=t.getBoundingClientRect().width;if(n<40)return;let r=F.tvSmoothMode===!1?1:2,a=Math.max(8e3,n/i*1e3*r);_f(e,a)})}function Z(e){let t=document.getElementById(`launch-toast`);t&&(t.textContent=e,t.hidden=!1,mc&&window.clearTimeout(mc),mc=window.setTimeout(()=>{t.hidden=!0},2600))}function ap(){let e=q(),t=String(e.countryCode||`PS`).toUpperCase(),n=ue[t]||[],r=K.liveLocalRadiosByCountry[t]||[],i=Array.isArray(K.liveReciters)?K.liveReciters:[],a=Array.isArray(F.customRadioStations)?F.customRadioStations:[],o=[...w,...n,...r,...le,...i,...a],s=new Set,c=new Set,l=[];for(let e of o)e&&e.id&&e.streamUrl&&(s.has(e.id)||c.has(e.streamUrl)||(s.add(e.id),c.add(e.streamUrl),l.push(e)));return l}async function op(e,t=!1){let n=String(e||`PS`).trim().toUpperCase();try{let e=await hr(n);Array.isArray(e)&&e.length>0?(K.liveLocalRadiosByCountry[n]=e,t&&(F.radioCatalogTab=`local`,F.radioSearchQuery=``,Z(`تم جلب ${e.length} إذاعة محلية مباشرة لـ ${q().countryName}`)),F.modalType===`settings`&&Q(`settings`)):t&&Z(`الإذاعات المحلية الأساسية جاهزة في القائمة`)}catch{t&&Z(`تعذّر جلب محطات إضافية حالياً`)}}async function sp(){Z(`جاري تحميل قائمة قراء القرآن الكريم المشهورين...`);try{let e=await gr();Array.isArray(e)&&e.length>0?(K.liveReciters=e,F.radioCatalogTab=`reciters`,F.radioSearchQuery=``,Z(`تمت إضافة ${e.length} قارئ قرآن مباشر`),F.modalType===`settings`&&Q(`settings`)):Z(`تعذّر توسيع القائمة الآن — المحطات المختارة متوفرة`)}catch{Z(`تعذّر الاتصال بخدمة القراء حالياً`)}}function cp(){let e=F.timeZone||Intl.DateTimeFormat().resolvedOptions().timeZone,t=new Date;for(let n=0;n<420;n+=1){let r=new Date(t.getTime()+n*864e5),i=new Intl.DateTimeFormat(`en-US`,{calendar:`islamic-umalqura`,timeZone:e,month:`numeric`,day:`numeric`}).formatToParts(r),a=Number(i.find(e=>e.type===`month`)?.value||0),o=Number(i.find(e=>e.type===`day`)?.value||0);if(a===9&&o===1)return n}return null}function lp(){let e=document.getElementById(`screensaver-worship-status`);if(!e)return;let t=cp();t===null?e.hidden=!0:(e.innerHTML=`<span class="ramadan-countdown">${P(t===0?`رمضان كريم`:`العد التنازلي لرمضان: ${t} يوم`)}</span>`,e.hidden=!1)}var up=`data:audio/wav;base64,UklGRigAAABXQVZFZm10IBIAAAABAAEARKwAAIhYAQACABAAAABkYXRhAgAAAAEA`;function dp(){let e=window.AudioContext||window.webkitAudioContext;return e?tc||=new e:null}var fp=0,pp=null;function mp(){let e=22050,t=1212,n=new Uint8Array(2468),r=new DataView(n.buffer),i=(e,t)=>{for(let r=0;r<t.length;r+=1)n[e+r]=t.charCodeAt(r)};i(0,`RIFF`),r.setUint32(4,2460,!0),i(8,`WAVE`),i(12,`fmt `),r.setUint32(16,16,!0),r.setUint16(20,1,!0),r.setUint16(22,1,!0),r.setUint32(24,e,!0),r.setUint32(28,e*2,!0),r.setUint16(32,2,!0),r.setUint16(34,16,!0),i(36,`data`),r.setUint32(40,t*2,!0);for(let n=0;n<t;n+=1){let t=n/e,i=Math.min(1,t/.003)*Math.exp(-48*t),a=Math.sin(2*Math.PI*1320*t)*.5+Math.sin(2*Math.PI*880*t)*.22+Math.sin(2*Math.PI*440*t)*.08,o=Math.max(-1,Math.min(1,a*i));r.setInt16(44+n*2,Math.round(o*32767),!0)}return`data:audio/wav;base64,${btoa(String.fromCharCode(...n))}`}function hp(e){try{if(window.AndroidTV||window.AndroidHome&&!ho||F.uiSoundsEnabled===!1||e===`menu`&&F.uiSoundsMenu===!1||e===`topbar`&&F.uiSoundsTopbar===!1||e===`apps`&&F.uiSoundsApps===!1)return;let t=Date.now();if(t-fp<70)return;fp=t,pp||(pp=new Audio(mp()),pp.preload=`auto`),pp.volume=.55,pp.currentTime=0;let n=pp.play();n&&typeof n.catch==`function`&&n.catch(()=>{})}catch{}}function gp(){try{let e=dp();e&&e.state===`suspended`&&e.resume().catch(()=>{})}catch{}if(ec){if(ic){let e=ic;ic=null,_m(e.prayerObj,e.opts||{})}return}let e=dm(),t=um(),n=()=>{if(!ec){if(ec=!0,ic){let e=ic;ic=null,_m(e.prayerObj,e.opts||{})}else F.modalType===`settings`&&F.settingsSection===`worship`&&Q(`settings`)}};try{if(!e.src&&!K.adhanPlaying){e.muted=!0,e.src=up;let t=e.play();t&&typeof t.then==`function`&&t.then(()=>{e.pause(),e.currentTime=0,e.muted=!1,n()}).catch(()=>{e.muted=!1})}if(!t.src){t.muted=!0,t.src=up;let e=t.play();e&&typeof e.then==`function`&&e.then(()=>{t.pause(),t.currentTime=0,t.muted=!1,n()}).catch(()=>{t.muted=!1})}}catch{e.muted=!1,t.muted=!1}}var _p=null,em=``;function tm(){if(em)return em;let e=22050,t=26460,n=new Uint8Array(52964),r=new DataView(n.buffer),i=(e,t)=>{for(let r=0;r<t.length;r+=1)n[e+r]=t.charCodeAt(r)};i(0,`RIFF`),r.setUint32(4,52956,!0),i(8,`WAVE`),i(12,`fmt `),r.setUint32(16,16,!0),r.setUint16(20,1,!0),r.setUint16(22,1,!0),r.setUint32(24,e,!0),r.setUint32(28,e*2,!0),r.setUint16(32,2,!0),r.setUint16(34,16,!0),i(36,`data`),r.setUint32(40,t*2,!0);for(let n=0;n<t;n+=1){let t=n/e,i=Math.sin(2*Math.PI*1318.5*t)*Math.exp(-6*t),a=Math.max(0,t-.28),o=t<.28?0:Math.sin(2*Math.PI*1760*a)*Math.exp(-6*a),s=Math.max(-1,Math.min(1,(i+o)*.42));r.setInt16(44+n*2,Math.round(s*32767),!0)}return em=`data:audio/wav;base64,${btoa(String.fromCharCode(...n))}`}function nm(){try{_p||(_p=new Audio(tm()),_p.preload=`auto`),_p.volume=.65,_p.currentTime=0;let e=_p.play();e&&typeof e.catch==`function`&&e.catch(()=>rm());return}catch{}rm()}function rm(){try{let e=dp();if(!e)return;e.state===`suspended`&&e.resume().catch(()=>{});let t=e.currentTime;[523.25,659.25,783.99].forEach((n,r)=>{let i=e.createOscillator(),a=e.createGain();i.type=`sine`,i.frequency.setValueAtTime(n,t+r*.16),a.gain.setValueAtTime(.001,t+r*.16),a.gain.exponentialRampToValueAtTime(.14,t+r*.16+.04),a.gain.exponentialRampToValueAtTime(1e-4,t+r*.16+.55),i.connect(a),a.connect(e.destination),i.start(t+r*.16),i.stop(t+r*.16+.6)})}catch{}}function im(e){let t=nd(q().timeZone),n=Array.isArray(F.adhanHistoryLog)?F.adhanHistoryLog:[];F.adhanHistoryLog=[{timeLabel:t,prayerName:e.prayerName,scheduledTime:e.scheduledTime,cityName:e.cityName,modeLabel:e.modeLabel,voiceName:e.voiceName,statusText:e.statusText},...n].slice(0,10),U()}function am(){if(_s)return;_s=!0;let e=Math.max(0,Math.min(.5,Number(F.adhanDuckLevel??.1)));R&&!R.paused?(hs=R.volume,e===0?(ps=!0,R.pause()):(ps=!1,R.volume=Math.min(hs,e))):ps=!1,H&&!H.paused?(gs=H.volume,e===0?(ms=!0,H.pause()):(ms=!1,H.volume=Math.min(gs,e))):ms=!1}function om(){_s&&(_s=!1,R&&(R.volume=hs||Number(F.radioVolume??.8),ps&&(ps=!1,sh(F.radioStationId))),H&&(H.volume=gs||.85,ms&&(ms=!1,H.play().catch(()=>{}))))}function sm(){K.adhanBannerVisible=!1,K.activeAdhanBannerTimerId!==null&&(window.clearTimeout(K.activeAdhanBannerTimerId),K.activeAdhanBannerTimerId=null);let e=document.getElementById(`adhan-banner`);e&&(e.hidden=!0,e.innerHTML=``)}function cm({title:e,sub:t,autoHideMs:n=15e3}){let r=document.getElementById(`adhan-banner`);r&&(K.activeAdhanBannerTimerId!==null&&(window.clearTimeout(K.activeAdhanBannerTimerId),K.activeAdhanBannerTimerId=null),K.adhanBannerVisible=!0,r.innerHTML=`
    <div class="adhan-banner-body">
      <div class="adhan-banner-title">${P(e)}</div>
      <div class="adhan-banner-sub">${P(t)}</div>
    </div>
  `,r.hidden=!1,n>0&&(K.activeAdhanBannerTimerId=window.setTimeout(()=>{sm()},n)))}function lm(){if(!F.adhanDuaEnabled){fm(!1);return}let e=um();e.volume=Math.max(.1,Math.min(1,Number(F.adhanVolume??.8))),e.src!==`https://archive.org/download/adhan.notifications/Dua_after_Adhan.mp3`&&(e.src=pe),e.currentTime=0,K.adhanPlaying=!0,K.adhanStatus=`دعاء بعد الأذان`,cm({title:`دعاء بعد الأذان`,sub:me,showStopButton:!0,autoHideMs:45e3}),F.modalType===`settings`&&Q(`settings`),e.play().catch(()=>{fm(!1)})}function um(){return B||(B=new Audio,B.preload=`none`,B.addEventListener(`ended`,()=>{fm(!0)}),B.addEventListener(`error`,()=>{fm(!1)}),B)}function dm(){return z||(z=new Audio,z.preload=`auto`,z.addEventListener(`playing`,()=>{ec=!0,K.adhanPlaying=!0,K.adhanStatus=rc?`يُرفع الأذان (المصدر البديل)`:`يُرفع الأذان الآن`,V&&!V.loggedSuccess&&(V.loggedSuccess=!0,im({prayerName:V.prayerName,scheduledTime:V.scheduledTime,cityName:V.cityName,modeLabel:V.modeLabel,voiceName:V.voiceName,statusText:rc?`تم التشغيل (مصدر بديل)`:`تم التشغيل بنجاح`})),F.modalType===`settings`&&Q(`settings`)}),z.addEventListener(`ended`,()=>{K.adhanPlaying&&lm()}),z.addEventListener(`error`,()=>{z&&z.muted||(nc&&!rc&&z?(rc=!0,z.src=nc,z.currentTime=0,z.play().catch(()=>{V&&im({prayerName:V.prayerName,scheduledTime:V.scheduledTime,cityName:V.cityName,modeLabel:V.modeLabel,voiceName:V.voiceName,statusText:`تعذّر تحميل الصوت`}),fm(!1)})):(K.adhanPlaying=!1,K.adhanStatus=`تعذّر التشغيل`,K.activeAdhanTimerId!==null&&(window.clearTimeout(K.activeAdhanTimerId),K.activeAdhanTimerId=null),om(),V&&!V.loggedError&&(V.loggedError=!0,im({prayerName:V.prayerName,scheduledTime:V.scheduledTime,cityName:V.cityName,modeLabel:V.modeLabel,voiceName:V.voiceName,statusText:`فشل تحميل الصوت`})),Z(`تعذّر تحميل ملف الأذان — جرّب صوت مؤذن آخر`),F.modalType===`settings`&&Q(`settings`)))}),z)}function fm(e=!0){K.adhanBannerVisible=!1,K.activeAdhanTimerId!==null&&(window.clearTimeout(K.activeAdhanTimerId),K.activeAdhanTimerId=null),z&&!z.paused&&(z.pause(),z.currentTime=0),B&&!B.paused&&(B.pause(),B.currentTime=0),V=ic=null,K.adhanPlaying=!1,K.adhanStatus=`جاهز`,e&&sm(),om(),F.modalType===`settings`&&Q(`settings`)}function pm(e,t){let n=String(e.audioUrl||``).trim(),r=String(e.fallbackAudioUrl||`https://archive.org/download/Islamic_Tape-34_uP_bY_mUSLEm/136_uP_bY_mUSLEm.Ettounssi.mp3`).trim();return/\.(ogg|oga)(\?|$)/i.test(n)&&t.canPlayType(`audio/ogg; codecs="vorbis"`)===``&&r?{primaryUrl:r,fallbackUrl:de[2]?.audioUrl||r}:{primaryUrl:n,fallbackUrl:r}}function mm(e){if(!e||K.adhanPlaying)return;let t=`${e.id}:${e.adhan||``}`;if(oc===t)return;let n=de.find(e=>e.id===F.selectedAdhanId)||de[0];if(e.id===`fajr`){let e=fe.find(e=>e.id===F.selectedFajrAdhanId);e&&e.audioUrl&&(n=e)}let r=dm(),{primaryUrl:i}=pm(n,r);if(i){oc=t;try{r.src!==i&&(r.preload=`auto`,r.src=i,r.load())}catch{}}}function hm(e,t={}){let n=window.AdhanTV;if(!n)return!1;let r=e?.name||e?.id||``,i=e?.adhan||``,a=q().cityName||``;try{if(typeof n.startAthanOverlayInfo==`function`)return!!n.startAthanOverlayInfo(r,i,a,!!t.shortMode,!!t.testMode);if(typeof n.startAthanOverlay==`function`)return!!n.startAthanOverlay(r,!!t.shortMode)}catch{}return!1}function gm(){let e=window.AdhanTV;if(!e||typeof e.requestOverlayPermission!=`function`)Z(`هذه الميزة تحتاج نسخة APK الجديدة.`);else try{Z(e.requestOverlayPermission()?`افتح «العرض فوق التطبيقات» وامنحه ثم عُد. إن ظهرت معلومات التطبيق فابحث عن الإذن هناك.`:`لم تتوفر صفحة الإذن على هذا الجهاز. افتح معلومات التطبيق وامنح الإذن.`)}catch{Z(`تعذّر فتح صفحة الإذن.`)}}function _m(e,t={}){let n=!!t.isTest,r=q(),i=de.find(e=>e.id===F.selectedAdhanId)||de[0];if(t.forceFajrVoice||e.id===`fajr`){let e=fe.find(e=>e.id===F.selectedFajrAdhanId);e&&e.audioUrl&&(i=e)}let a=t.modeOverride||!n&&F.adhanPrayerModes?.[e.id]||(F.adhanPlayMode===`snippet`?`snippet`:`full`),o=a===`snippet`||a!==`full`&&F.adhanPlayMode===`snippet`,s=Number(F.adhanSnippetSeconds??25),c=a===`silent`?`تنبيه صامت`:o?`مقطع (${s} ث)`:`الأذان كاملاً`;if(a===`silent`&&!n){cm({title:`حان الآن موعد صلاة ${e.name} · ${r.cityName}`,sub:`تنبيه صامت · ${e.adhan}`,showStopButton:!1,autoHideMs:3e4}),im({prayerName:e.name,scheduledTime:e.adhan,cityName:r.cityName,modeLabel:`تنبيه صامت`,voiceName:i.name,statusText:`تنبيه صامت`});return}K.activeAdhanTimerId!==null&&(window.clearTimeout(K.activeAdhanTimerId),K.activeAdhanTimerId=null),am();let l=dm();B&&!B.paused&&(B.pause(),B.currentTime=0);let{primaryUrl:u,fallbackUrl:d}=pm(i,l);nc=d,rc=!1,V={prayerName:n?`تجربة · ${e.name}`:e.name,scheduledTime:e.adhan,cityName:r.cityName,modeLabel:c,voiceName:i.name,loggedSuccess:!1,loggedError:!1},l.muted=!1,l.src!==u&&(l.src=u),l.currentTime=0,l.volume=Math.max(.1,Math.min(1,Number(F.adhanVolume??.8))),n||hm(e),K.adhanPlaying=!0,K.adhanStatus=o?`مقطع (${s} ث)`:`أذان كامل`,ic=null,cm({title:`${n?`تجربة الأذان`:`حان الآن موعد أذان ${e.name}`} · ${r.cityName}`,sub:`${i.name} (${i.muezzin}) · ${c}`,showStopButton:!0,autoHideMs:o?(s+6)*1e3:24e4}),o&&(K.activeAdhanTimerId=window.setTimeout(()=>{F.adhanDuaEnabled?(z&&!z.paused&&(z.pause(),z.currentTime=0),lm()):fm(!0)},s*1e3)),l.play().catch(()=>{K.activeAdhanTimerId!==null&&(window.clearTimeout(K.activeAdhanTimerId),K.activeAdhanTimerId=null),K.adhanPlaying=!1,K.adhanStatus=`بانتظار التفاعل`,ic={prayerObj:e,opts:t},nm(),im({prayerName:V.prayerName,scheduledTime:e.adhan,cityName:r.cityName,modeLabel:c,voiceName:i.name,statusText:`حُظر التشغيل التلقائي — اضغط لتشغيله`}),cm({title:`حان الآن موعد أذان ${e.name} · ${r.cityName}`,sub:`اضغط «تشغيل الأذان الآن» للسماع (${i.name})`,showStopButton:!1,showRetryPlayButton:!0,autoHideMs:18e4}),F.modalType===`settings`&&Q(`settings`)}),F.modalType===`settings`&&Q(`settings`)}var eh=9;function th(e){if(!F.notifQuietEnabled)return!1;let t=Number(F.notifQuietStart??23),n=Number(F.notifQuietEnd??7);return t===n?!1:t<n?e>=t&&e<n:e>=t||e<n}function nh(){let e=q(),t=e.timeZone,n=[];return F.notifBirthdays!==!1&&pt(F.birthdays||[],t).forEach(e=>{n.push({key:`bd:${e.id}`,label:`عيد ميلاد ${e.name}`,dateLabel:e.dateLabel,daysLeft:e.daysLeft})}),F.notifNational!==!1&&ft(e.countryCode,e.countryName,t).forEach(e=>{n.push({key:`national:${e.id}`,label:e.name,dateLabel:e.gregDateLabel,daysLeft:e.daysLeft})}),F.notifGlobal!==!1&&dt(t).forEach(e=>{n.push({key:`global:${e.id}`,label:e.name,dateLabel:e.gregDateLabel,daysLeft:e.daysLeft})}),F.notifIslamic!==!1&&ut(t).forEach(e=>{n.push({key:`islamic:${e.id}`,label:e.name,dateLabel:e.gregDateLabel,daysLeft:e.daysLeft})}),n}function rh(){if(F.notificationsEnabled===!1)return;let{hour24:e,minute:t,ymd:n}=td(q().timeZone);if(th(e))return;if(F.notifTasks!==!1){let t=`${n}:tasks`;if(e===Number(F.notifTasksReminderHour??20)&&K.notifLastDailyKey!==t){let e=(Array.isArray(F.notesTasks)?F.notesTasks:[]).filter(e=>e&&e.done!==!0);if(e.length>0){K.notifLastDailyKey=t;let n=e.slice(0,2).map(e=>String(e.text||``).trim()).filter(Boolean).join(` · `);cm({title:`تذكير المهام والملاحظات · ${e.length} عنصر معلّق`,sub:e.length>2?`${n} …`:n,showStopButton:!1,autoHideMs:16e3}),F.notifSound&&nm()}}}let r=Number(F.notifLeadDays??1)*24+Number(F.notifLeadHours??0),i=Math.max(1,Number(F.notifRepeatCount??2)),a=Math.max(1,Number(F.notifRepeatEveryMinutes??30))*6e4,o=Date.now(),s=e+t/60,c=nh().map(e=>({...e,hoursUntil:e.daysLeft*24+eh-s})).filter(e=>e.hoursUntil>=0&&e.hoursUntil<=r).sort((e,t)=>e.hoursUntil-t.hoursUntil);for(let e of c){let t=K.notifRuns[e.key];if(t&&(t.count>=i||o-t.lastAt<a))continue;K.notifRuns[e.key]={count:(t?t.count:0)+1,lastAt:o};let n=e.hoursUntil>=24?`${Math.max(1,Math.round(e.hoursUntil/24))} يوم`:e.hoursUntil>=1?`${Math.round(e.hoursUntil)} ساعة`:`${Math.max(1,Math.round(e.hoursUntil*60))} دقيقة`;cm({title:`تذكير: ${e.label}`,sub:`${e.dateLabel} · الموعد بعد ${n}`,showStopButton:!1,autoHideMs:18e3}),F.notifSound&&nm();break}}function ih(){cm({title:`تجربة إشعار · تذكير قادم`,sub:`سيظهر قبل الحدث بـ ${Number(F.notifLeadDays??1)} يوم و ${Number(F.notifLeadHours??0)} ساعة · يُكرَّر ${Math.max(1,Number(F.notifRepeatCount??2))} مرة كل ${Number(F.notifRepeatEveryMinutes??30)} دقيقة`,showStopButton:!1,autoHideMs:16e3}),F.notifSound&&nm()}function ah(){let e=q(),t=typeof D==`function`?D(e.countryCode||`PS`):null,n=e.timeZone&&String(e.timeZone)!==`auto`?String(e.timeZone):String(t?.timeZone||`Asia/Hebron`),r=sd(),{hour24:i,minute:a,ymd:o}=td(n),s=i*60+a;cc&&o!==cc&&(cc=o,c0(e));let c=ed(e),l=sc[c],u=l&&l.ymd===o?l.minute:s>0?s-1:0;sc[c]={ymd:o,minute:s};let d=F.adhanEnabled===!1?`off`:F.adhanScope||`both`;if(d===`off`)return;let f=[`fajr`,`dhuhr`,`asr`,`maghrib`,`isha`],p=F.adhanPrayers&&typeof F.adhanPrayers==`object`?F.adhanPrayers:{},m=F.adhanPrayerModes&&typeof F.adhanPrayerModes==`object`?F.adhanPrayerModes:{},h=Array.isArray(r?.prayers)?r.prayers:[];for(let t of h){if(!f.includes(t.id))continue;let n=m[t.id]||(p[t.id]===!1?`off`:`full`);if(n!==`off`){if(s<t.minutes&&t.minutes-s<=6&&mm(t),F.adhanReminderEnabled){let n=Number(F.adhanReminderMinutes??10),r=t.minutes-n;if(s===r||u<r&&s>=r&&s<t.minutes){let r=`${o}:${c}:${t.id}:rem:${n}`;if(K.lastTriggeredReminderKey!==r){K.lastTriggeredReminderKey=r,F.adhanReminderSound&&nm();let n=Math.max(1,t.minutes-s);cm({title:`تذكير قبل الأذان · اقتربت صلاة ${t.name}`,sub:`المتبقي ${n} دقيقة (${t.adhan}) حسب توقيت ${e.cityName} · ${e.countryName}`,showStopButton:!1,autoHideMs:14e3})}}}if(s===t.minutes||u<t.minutes&&s>=t.minutes&&s<=t.minutes+2){let r=d===`both`||d===`screensaver`&&!!F.screensaver||d===`main`&&!F.screensaver,i=`${o}:${c}:${t.id}`;if(K.lastTriggeredAdhanKey!==i){if(K.lastTriggeredAdhanKey=i,!r){im({prayerName:t.name,scheduledTime:t.adhan,cityName:e.cityName,modeLabel:d===`screensaver`?`شاشة التوقف فقط`:`الرئيسية فقط`,voiceName:`—`,statusText:`متخطى (خارج النطاق المختار)`});continue}_m(t,{isTest:!1,modeOverride:n})}}}}}function oh(){return R||(R=new Audio,R.preload=`none`,R.volume=F.radioVolume??.8,R.addEventListener(`playing`,()=>{F.radioPlaying=!0,ds=`يبث الآن`,hh(!1),lp(),(F.modalType===`radio`||F.modalType===`settings`)&&Q(F.modalType)}),R.addEventListener(`waiting`,()=>{ds=`جاري التحميل...`,(F.modalType===`radio`||F.modalType===`settings`)&&Q(F.modalType)}),R.addEventListener(`pause`,()=>{F.radioPlaying=!1,ds=`متوقف`,hh(!1),lp(),(F.modalType===`radio`||F.modalType===`settings`)&&Q(F.modalType)}),R.addEventListener(`error`,()=>{F.radioPlaying=!1,ds=`تعذّر الاتصال بالبث`,hh(!1),lp(),Z(`تعذّر تشغيل البث المباشر حالياً — جرّب محطة أخرى`),(F.modalType===`radio`||F.modalType===`settings`)&&Q(F.modalType)}),R)}function sh(e){let t=ap().find(t=>t.id===e)||w[0];if(F.radioStationId=t.id,U(),window.AndroidTV&&typeof window.AndroidTV.startRadio==`function`)try{window.AndroidTV.startRadio(t.id,t.streamUrl||``),ds=`جاري الاتصال...`,F.radioPlaying=!0,hh(!1),lp();return}catch{}let n=oh();n.src!==t.streamUrl&&(n.src=t.streamUrl),n.volume=F.radioVolume??.8,ds=`جاري الاتصال...`,F.radioPlaying=!0,hh(!1),lp(),n.play().catch(()=>{F.radioPlaying=!1,ds=`اضغط تشغيل لبدء البث`,hh(!1),lp()})}function ch(){if(window.AndroidTV&&typeof window.AndroidTV.startRadio==`function`&&typeof window.AndroidTV.stopRadio==`function`){if(F.radioPlaying){try{window.AndroidTV.stopRadio()}catch{}F.radioPlaying=!1,ds=`متوقف`,hh(!1),lp(),Z(`تم إيقاف الإذاعة`)}else{F.radioPlaybackScope===`off`&&(F.radioPlaybackScope=`both`,U());let e=ap().find(e=>e.id===F.radioStationId)||w[0];sh(e.id),Z(`جاري تشغيل: ${e.name}`)}return}let e=oh();if(F.radioPlaying&&!e.paused)fs=!1,e.pause(),Z(`تم إيقاف الإذاعة`);else{F.radioPlaybackScope===`off`&&(F.radioPlaybackScope=`both`,U());let e=ap().find(e=>e.id===F.radioStationId)||w[0];sh(e.id),Z(`جاري تشغيل: ${e.name}`)}}function lh(e){let t=Math.max(0,Math.floor(Number(e)||0)),n=Math.floor(t/3600),r=Math.floor(t%3600/60),i=t%60;return n>0?`${n}:${String(r).padStart(2,`0`)}:${String(i).padStart(2,`0`)}`:`${String(r).padStart(2,`0`)}:${String(i).padStart(2,`0`)}`}function uh(){let e=document.getElementById(`mushaf-progress-range`),t=document.getElementById(`mushaf-time-label`);e&&(dc>0?(e.disabled=!1,e.max=String(Math.ceil(dc)),e.value=String(Math.min(Math.ceil(dc),Math.floor(uc)))):(e.disabled=!0,e.value=`0`)),t&&(t.textContent=`${lh(uc)} / ${dc>0?lh(dc):`--:--`}`)}function dh(){return H||(H=new Audio,H.preload=`metadata`,H.addEventListener(`loadedmetadata`,()=>{dc=Number.isFinite(H?.duration)?Number(H?.duration):0,uh()}),H.addEventListener(`timeupdate`,()=>{uc=Number(H?.currentTime||0),dc=Number.isFinite(H?.duration)?Number(H?.duration):dc,uh()}),H.addEventListener(`playing`,()=>{lc=!0,fc=`يتلو الآن`,F.modalType===`mushaf`&&Q(`mushaf`)}),H.addEventListener(`waiting`,()=>{fc=`جاري التحميل...`}),H.addEventListener(`pause`,()=>{lc=!1,fc===`يتلو الآن`&&(fc=`متوقف مؤقتاً`),F.modalType===`mushaf`&&Q(`mushaf`)}),H.addEventListener(`ended`,()=>{lc=!1,uc=0;let e=Number(F.activeSurahNum||1);F.mushafAutoNext!==!1&&e<114?ph(e+1,!0):(fc=`اكتملت السورة`,F.modalType===`mushaf`&&Q(`mushaf`))}),H.addEventListener(`error`,()=>{lc=!1,fc=`تعذّر التحميل`,Z(`تعذّر تشغيل تلاوة السورة بهذا القارئ — جرّب قارئاً آخر`),F.modalType===`mushaf`&&Q(`mushaf`)}),H)}function fh(e,t){let n=C.find(e=>e.id===(t||F.mushafReciterId))||C[0];F.mushafReciterId=n.id,R&&F.radioPlaying&&!R.paused&&R.pause(),K.adhanPlaying&&fm(!0);let r=String(Math.max(1,Math.min(114,Number(e)||1))).padStart(3,`0`),i=`${n.baseUrl}/${r}.mp3`,a=dh();a.src!==i&&(dc=uc=0,a.src=i),a.volume=Math.max(.25,Math.min(1,Number(F.radioVolume??.85))),fc=`جاري الاتصال...`,lc=!0,U(),a.play().catch(()=>{lc=!1,fc=`اضغط تشغيل`,F.modalType===`mushaf`&&Q(`mushaf`)})}async function ph(e,t=!1){let n=Math.max(1,Math.min(114,Number(e)||1)),r=t||lc;if(F.activeSurahNum=n,F.mushafBookmarkSurah=n,F.mushafBookmarkAyah=1,F.mushafSelectedAyah=null,dc=uc=0,U(),F.modalType===`mushaf`&&Q(`mushaf`),r&&fh(n,F.mushafReciterId),!pc[n])try{pc[n]=await fn(n),F.modalType===`mushaf`&&Number(F.activeSurahNum)===n&&Q(`mushaf`)}catch{try{pc[n]=await pn(n),F.modalType===`mushaf`&&Number(F.activeSurahNum)===n&&Q(`mushaf`)}catch{}}}function mh(){return[...K.sacredItems.filter(e=>e.hadith).map((e,t)=>({id:`live-h-${t}`,topic:`الحديث اليومي`,sourceGroup:`الموسوعة`,title:`حديث نبوي مختار`,hadith:e.hadith,source:e.hadithSource||`الموسوعة الحديثية`,narrator:``,sharh:e.hadithSharh||``,benefits:[]})),...ae]}function hh(e=!0){let t=document.getElementById(`tools-inline-bar`),n=document.getElementById(`btn-tools`),r=document.getElementById(`tool-btn-radio`);if(!t||!n)return;let i=!!(F.toolsOpen||F.toolsPinnedOpen),a=Array.from(t.querySelectorAll(`.tools-inline-pill`)).filter(e=>!e.hidden);if(n.setAttribute(`aria-expanded`,i?`true`:`false`),n.classList.toggle(`is-tools-active`,i),r){r.classList.toggle(`is-playing`,!!F.radioPlaying);let e=r.querySelector(`.pill-label`);e&&(e.textContent=F.radioPlaying?`إيقاف الإذاعة`:`إذاعة`),r.setAttribute(`aria-pressed`,F.radioPlaying?`true`:`false`)}if(!i||a.length===0)t.hidden=!0;else if(t.hidden=!1,e){let e=a[0]||null;e&&requestAnimationFrame(()=>$(e))}}var gh=null,_h=``,eg=0;function tg(){return[Array.isArray(K.deviceApps)?K.deviceApps.length:0,nl().length,(Array.isArray(F.enabledAppIds)?F.enabledAppIds:[]).join(`,`),F.experimentalMode===!0?`exp`:`std`,F.expShowAppNames===!1?`nonames`:`names`,(Array.isArray(F.expAppHidden)?F.expAppHidden:[]).join(`,`),F.showNavHints===!1?`nohints`:`hints`].join(`|`)}function Q(e){dg();let t=F.modalType;t!==e&&(ts=0);let n=document.getElementById(`modal-overlay`),r=document.getElementById(`modal-container`);if(!n||!r)return;typeof p1==`function`&&p1(),e===`settings`&&F.perfLabMode===!0&&(ou.settingsRebuilds+=1),delete r._settingsNavItems,delete r._settingsDetailItems;let i=t===e&&I&&I.dataset?.modalAction||``,a=``;if(t===e&&I&&r.contains(I)){let e=I.dataset.modalAction;e&&(a=`[data-modal-action="${e}"]${[[`data-idx`,I.dataset.idx],[`data-city`,I.dataset.city],[`data-tab-key`,I.dataset.tabKey],[`data-app-id`,I.dataset.appId],[`data-item`,I.dataset.item],[`data-mode`,I.dataset.mode],[`data-speed`,I.dataset.speed],[`data-sec`,I.dataset.sec],[`data-veil`,I.dataset.veil],[`data-dim`,I.dataset.dim],[`data-alpha`,I.dataset.alpha],[`data-group`,I.dataset.group],[`data-btn-id`,I.dataset.btnId],[`data-dir`,I.dataset.dir],[`data-source-id`,I.dataset.sourceId],[`data-note-id`,I.dataset.noteId],[`data-bd-id`,I.dataset.bdId],[`data-team`,I.dataset.team],[`data-league`,I.dataset.league],[`data-surah-num`,I.dataset.surahNum],[`data-ayah-num`,I.dataset.ayahNum],[`data-hadith-id`,I.dataset.hadithId],[`data-station-id`,I.dataset.stationId],[`data-dhikr-id`,I.dataset.dhikrId],[`data-min`,I.dataset.min],[`data-style`,I.dataset.style],[`data-numerals`,I.dataset.numerals],[`data-color-hex`,I.dataset.colorHex],[`data-modal-id`,I.dataset.modalId],[`data-slot-idx`,I.dataset.slotIdx],[`data-section`,I.dataset.section],[`data-item-id`,I.dataset.itemId],[`data-shape`,I.dataset.shape],[`data-glow`,I.dataset.glow],[`data-font-id`,I.dataset.fontId],[`data-weight`,I.dataset.weight],[`data-scope`,I.dataset.scope],[`data-tab`,I.dataset.tab],[`data-prayer-id`,I.dataset.prayerId],[`data-adhan-id`,I.dataset.adhanId],[`data-subpanel`,I.dataset.subpanel],[`data-method-id`,I.dataset.methodId],[`data-delta`,I.dataset.delta],[`data-pct`,I.dataset.pct],[`data-flag`,I.dataset.flag],[`data-key`,I.dataset.key],[`data-value`,I.dataset.value]].filter(([,e])=>e!==void 0).map(([e,t])=>`[${e}="${t}"]`).join(``)}`)}if(F.toolsPinnedOpen||(F.toolsOpen=!1,hh(!1)),og(!1),F.modalType=e,document.documentElement.classList.toggle(`is-settings-open`,e===`settings`),r.classList.toggle(`is-mushaf-fullscreen`,e===`mushaf`&&!!F.mushafFullscreen),r.classList.toggle(`is-compact-menu`,e===`app-options`),n.classList.toggle(`is-settings-overlay`,e===`settings`),r.classList.toggle(`is-settings-modal`,e===`settings`),r.classList.toggle(`is-settings-detail`,e===`settings`&&F.settingsView===`detail`),e===`settings`&&(r.style.scrollBehavior=`auto`),e===`apps`){let e=rl();e.length>0&&(K.deviceApps=e),_c()&&e.length>0&&il(e)}let o=q(),s=t===e,c=s?r.scrollTop:0,l=!!(t&&t!==e),u=e===`apps`&&!!gh&&_h===tg();l&&r.classList.add(`is-fading`),u&&gh?(r.replaceChildren(gh),gh=null,r.scrollTop=eg):(e===`apps`&&(gh=null),r.innerHTML=oi({modalType:e,state:F,cityData:sd(),nextPrayerInfo:cd(),tabOrder:W(),newsCategories:K.newsCategories,sourceNewsMap:{worldNews:id(`worldNews`),localNews:id(`localNews`),techNews:id(`techNews`)},leagues:K.leagues,matches:K.matches,sacredItems:K.sacredItems,hadithList:mh(),tvApps:nl(),deviceApps:K.deviceApps,surahCache:pc,mushafAudioPlaying:lc,mushafCurrentTime:uc,mushafDuration:dc,mushafAudioStatus:fc,radioStatus:ds,allStations:ap(),adhanPlaying:K.adhanPlaying,adhanStatus:K.adhanStatus,audioAutoplayUnlocked:ec,wallpapers:ld(),wallpaperLoading:K.wallpaperLoading,activeLocation:o,localTimeLabel:nd(o.timeZone),markets:K.markets})),n.hidden=!1,s&&!u&&(r.scrollTop=c),l&&requestAnimationFrame(()=>requestAnimationFrame(()=>r.classList.remove(`is-fading`))),n.classList.toggle(`is-app-context-menu`,e===`app-options`),n.classList.toggle(`is-apps-grid`,e===`apps`),r.classList.toggle(`is-apps-modal`,e===`apps`),e===`app-options`?f_(r):(r.style.position=``,r.style.left=``,r.style.top=``,r.style.margin=``);let d=a?r.querySelector(a):null;!d&&i&&(d=r.querySelector(`[data-modal-action="${i}"]`));let f=e===`settings`?r.querySelector(`.settings-nav-item.is-active`)||r.querySelector(`.settings-nav-item`)||r.querySelector(`.settings-group-list .focusable.is-last`)||ng(r,`.settings-group-list .focusable`)||ng(r,`.settings-inline-body .focusable`)||ng(r,`.settings-detail-view .focusable`):e===`apps`?r.querySelector(`.apps-drawer-item`):null,p=d||f||r.querySelector(`.focusable.is-active, .focusable.is-selected, .focusable`);if(p&&$(p),e===`apps`){let e=r.querySelector(`[data-modal-action="apps-grid-load-more"]`);if(e&&typeof IntersectionObserver==`function`){let t=new IntersectionObserver(n=>{for(let r of n)if(r.isIntersecting){try{e.click()}catch{}t.disconnect()}});t.observe(e)}}}function ng(e,t){return Array.from(e.querySelectorAll(t)).find(e=>!e.disabled&&e.getClientRects().length>0)||null}function rg(){if(F.showMainCard!==!1){let e=document.getElementById(`main-info-card`);if(e)return e}return document.getElementById(`btn-adhkar`)||document.getElementById(`btn-settings`)}function ig(){if(ho&&window.AndroidTV&&typeof window.AndroidTV.closeModal==`function`){try{U()}catch{}try{window.AndroidTV.closeModal()}catch{}return}dg(),H&&!H.paused&&H.pause(),ts=0;let e=document.getElementById(`modal-container`);if(F.modalType===`apps`&&e&&e.querySelector(`.apps-drawer-grid, .apps-empty-state`)){eg=e.scrollTop,_h=tg();let t=document.createDocumentFragment();for(;e.firstChild;)t.appendChild(e.firstChild);gh=t}F.modalType=null,typeof p1==`function`&&p1(),e&&(e.classList.remove(`is-mushaf-fullscreen`,`is-apps-modal`,`is-settings-modal`,`is-settings-detail`),e.style.position=``,e.style.left=``,e.style.top=``,e.style.margin=``);let t=document.getElementById(`modal-overlay`);if(document.documentElement.classList.remove(`is-settings-open`),t&&(t.hidden=!0,t.classList.remove(`is-app-context-menu`,`is-apps-grid`,`is-settings-overlay`)),J(),l_=null,(!window.AndroidHome||ho)&&!F.screensaver){let e=rg();e&&$(e)}}function ag(e){F.screensaver=e;let t=F.radioPlaybackScope||`both`;if(e){F.toolsOpen=!1,hh(!1),ig();try{document.activeElement instanceof HTMLElement&&document.activeElement.blur()}catch{}t===`screensaver`&&!F.radioPlaying?sh(F.radioStationId):t===`main`&&F.radioPlaying&&R&&!R.paused?(fs=!0,R.pause()):t===`off`&&F.radioPlaying&&R&&!R.paused&&R.pause()}else t===`screensaver`&&F.radioPlaying&&R&&!R.paused?R.pause():t===`main`&&fs&&(fs=!1,sh(F.radioStationId));lp(),G();let n=document.getElementById(`screensaver-overlay`),r=document.getElementById(`screensaver-bottom-ambient`),i=document.getElementById(`app`);n&&(n.hidden=!0),r&&(r.hidden=!0),i&&i.setAttribute(`data-screensaver`,e?`true`:`false`),_l(),J(),of(),e?d0&&=(clearTimeout(d0),null):f0()}function og(e){let t=document.getElementById(`main-info-card`);_o=!!e&&!!t,t&&t.classList.toggle(`is-tabs-active`,_o),typeof p1==`function`&&p1()}function $(e){if(!e)return;if(e.id!==`main-info-card`&&og(!1),I&&I.classList.remove(`is-focused`),I=e,e.classList.add(`is-focused`),(!window.AndroidHome||ho||F.modalType)&&typeof e.focus==`function`&&e.focus({preventScroll:!0}),e.dataset.zone===`dock`||e.dataset.zone===`topBar`){let t=e.parentElement;if(t){let n=e.getBoundingClientRect(),r=t.getBoundingClientRect();n.left<r.left+6?t.scrollLeft-=r.left+6-n.left:n.right>r.right-6&&(t.scrollLeft+=n.right-(r.right-6))}return}let t=lg.get(e);if(!t){t=[];let n=e.parentElement;for(;n&&n!==document.body;){let e=getComputedStyle(n);/(auto|scroll|overlay)/.test(e.overflowY)&&t.push(n),n=n.parentElement}lg.set(e,t)}if(t.length)for(let n of t){if(n.scrollHeight<=n.clientHeight+1)continue;let t=e.getBoundingClientRect(),r=n.getBoundingClientRect();t.top<r.top+10?n.scrollTop-=r.top+10-t.top:t.bottom>r.bottom-10&&(n.scrollTop+=t.bottom-(r.bottom-10))}}var sg=new Map,cg=new WeakMap,lg=new WeakMap;function ug(){cg=new WeakMap,lg=new WeakMap}function dg(){sg.clear(),ug()}function fg(e){let t=e.parentElement;for(;t&&t!==document.body;){let e=getComputedStyle(t);if(/(auto|scroll|overlay)/.test(`${e.overflowY} ${e.overflowX}`))return t;t=t.parentElement}return null}function pg(e){let t=cg.get(e);if(t&&(!t.cont||t.cont.isConnected))return t;let n=fg(e),r=e.getBoundingClientRect(),i=r.left,a=r.top;if(n){let e=n.getBoundingClientRect();i=r.left-e.left+n.scrollLeft,a=r.top-e.top+n.scrollTop}let o={cont:n,x:i,y:a,w:r.width,h:r.height};return cg.set(e,o),o}function mg(e){if(!iu()&&F.experimentalMode!==!0&&e!==`topBar`)return Array.from(document.querySelectorAll(`.focusable[data-zone="${e}"]`)).filter(e=>!e.closest(`[hidden]`));let t=sg.get(e);return t||(t=Array.from(document.querySelectorAll(`.focusable[data-zone="${e}"]`)),sg.set(e,t)),t.filter(e=>e.isConnected&&!e.closest(`[hidden]`))}function hg(e,t,n){let r=new Map,i=e=>{let t=pg(e),n=t.x,i=t.y;if(t.cont){let e=r.get(t.cont);if(!e){let n=t.cont.getBoundingClientRect();e={left:n.left-t.cont.scrollLeft,top:n.top-t.cont.scrollTop},r.set(t.cont,e)}n+=e.left,i+=e.top}return{left:n,top:i,width:t.w,height:t.h}},a=i(t),o=a.left+a.width/2,s=a.top+a.height/2,c=null,l=1/0;for(let r of e){if(r===t)continue;let e=i(r);if(e.width===0||e.height===0)continue;let a=e.left+e.width/2,u=e.top+e.height/2,d=a-o,f=u-s;if(n===`ArrowLeft`&&d>=-6||n===`ArrowRight`&&d<=6||n===`ArrowUp`&&f>=-6||n===`ArrowDown`&&f<=6)continue;let p=Math.abs(n===`ArrowLeft`||n===`ArrowRight`?d:f)+Math.abs(n===`ArrowLeft`||n===`ArrowRight`?f:d)*4;p<l&&(l=p,c=r)}return c}function gg(e){if(!e)return;let t=e.dataset.action;if(t===`expand-active-tab`){let e=W()[F.activeTabIdx]||`prayer`;if((Array.isArray(F.hiddenModalIds)?F.hiddenModalIds:[]).includes(e)){Z(`تم إخفاء نافذة التوسعة لهذا القسم من الإعدادات`);return}Q(e);return}if(t===`open-settings`){F.settingsView=`list`,F.settingsGroupIdx=null,F.settingsGroupSec=null,Q(`settings`);return}if(t===`open-search`){h0();return}if(t===`open-apps`){Q(`apps`);return}if(t===`open-tools`){if(F.toolsPinnedOpen){let e=Array.from(document.querySelectorAll(`#tools-inline-bar .tools-inline-pill`)).find(e=>!e.hidden)||null;e&&$(e);return}if(F.toolsOpen=!F.toolsOpen,hh(!0),!F.toolsOpen){let e=document.getElementById(`btn-tools`);e&&$(e)}return}if(t===`open-weather-modal`){Q(`weather`);return}if(t===`open-adhkar`){Q(`adhkar`);return}if(t===`launch-app`){ol(e.dataset.appId||``),Z(`جاري تشغيل تطبيق ${e.dataset.appName||``}...`);return}let n=e.dataset.toolAction;if(n===`open-mushaf`){Q(`mushaf`),ph(F.activeSurahNum||1);return}if(n===`open-hadith`){Q(`hadith`);return}if(n===`open-radio`){ch();return}if(n===`open-device-settings`){Q(`device-settings`);return}let r=e.dataset.modalAction;if(r){if(r===`close`)ig();else if(r===`set-city`&&e.dataset.city)rd(hc(e.dataset.city));else if(r===`set-catalog-city`&&e.dataset.country&&e.dataset.cityId){let t=D(e.dataset.country),n=t.cities.find(t=>t.id===e.dataset.cityId)||t.cities[0];n&&rd({countryCode:t.code,countryName:t.name,cityId:n.id,cityName:n.name,lat:n.lat,lon:n.lon,timeZone:n.timeZone||t.timeZone,method:t.method,gl:t.gl,ceid:t.ceid,source:`catalog`})}else if(r===`open-location-settings`)F.draftCountryCode=q().countryCode,r0(`location`);else if(r===`detect-device-location`)o0();else if(r===`search-location`){let e=document.getElementById(`location-search-input`),t=(e?e.value:F.locationSearchQuery||``).trim();if(F.locationSearchQuery=t,!t){Z(`يرجى كتابة اسم المدينة أو المنطقة للبحث`),e?.focus();return}g1(t)}else if(r===`select-searched-location`&&e.dataset.resultIdx!==void 0){let t=Number(e.dataset.resultIdx),n=Array.isArray(F.locationSearchResults)?F.locationSearchResults[t]:null;n&&(F.locationStatusText=`تم تحديد الموقع بالبحث اليدوي: ${n.cityName} · ${n.countryName}`,rd({...n,cityId:n.id,source:`search`}))}else if(r===`set-news-cat`)F.newsCategoryIdx=Number(e.dataset.idx||0),F.newsArticleIdx=0,Q(`news`);else if(r===`select-article`)F.newsArticleIdx=Number(e.dataset.idx||0),Q(F.modalType||`news`);else if(r===`open-card-settings`)r0(`card`);else if(r===`set-league`&&e.dataset.league)F.leagueId=e.dataset.league,Q(`standings`);else if(r===`prev-sacred`)F.sacredIdx=(F.sacredIdx-1+K.sacredItems.length)%K.sacredItems.length,Y(W().indexOf(`sacred`),!1),Q(`sacred`);else if(r===`next-sacred`)F.sacredIdx=(F.sacredIdx+1)%K.sacredItems.length,Y(W().indexOf(`sacred`),!1),Q(`sacred`);else if(r===`select-surah`)ph(Number(e.dataset.surahNum||1));else if(r===`mushaf-toggle-tafsir`){F.mushafSidebarMode=F.mushafSidebarMode===`tafsir`?`surahs`:`tafsir`,Q(`mushaf`);let e=Number(F.activeSurahNum||1);F.mushafSidebarMode===`tafsir`&&!pc[e]&&ph(e)}else if(r===`mushaf-toggle-fullscreen`)F.mushafFullscreen=!F.mushafFullscreen,Q(`mushaf`);else if(r===`mushaf-toggle-search`)F.mushafSearchOpen=!F.mushafSearchOpen,F.mushafSearchOpen||(F.mushafSearchQuery=``),Q(`mushaf`),F.mushafSearchOpen&&requestAnimationFrame(()=>{let e=document.getElementById(`mushaf-search-input`);e&&$(e)});else if(r===`mushaf-select-ayah`&&e.dataset.ayahNum)F.mushafBookmarkSurah=Number(F.activeSurahNum||1),F.mushafBookmarkAyah=Number(e.dataset.ayahNum||1),F.mushafSelectedAyah=Number(e.dataset.ayahNum||1),U(),Q(`mushaf`);else if(r===`mushaf-focus-verse`&&e.dataset.ayahNum)F.mushafSelectedAyah=Number(e.dataset.ayahNum||1),U(),Q(`mushaf`);else if(r===`mushaf-clear-single-tafsir`)F.mushafSelectedAyah=null,U(),Q(`mushaf`);else if(r===`mushaf-prev-ayah`&&e.dataset.ayahNum)F.mushafSelectedAyah=Number(e.dataset.ayahNum||1),U(),Q(`mushaf`);else if(r===`mushaf-next-ayah`&&e.dataset.ayahNum)F.mushafSelectedAyah=Number(e.dataset.ayahNum||1),U(),Q(`mushaf`);else if(r===`mushaf-resume-bookmark`){let e=Number(F.mushafBookmarkSurah||F.activeSurahNum||1),t=Number(F.mushafBookmarkAyah||1);ph(e).then(()=>{F.mushafBookmarkAyah=t,U(),F.modalType===`mushaf`&&Q(`mushaf`)})}else if(r===`mushaf-toggle-play`){let e=dh();lc&&!e.paused?e.pause():fh(Number(F.activeSurahNum||1),F.mushafReciterId)}else if(r===`mushaf-prev-surah`){let e=Number(F.activeSurahNum||1);e>1&&ph(e-1,lc)}else if(r===`mushaf-next-surah`){let e=Number(F.activeSurahNum||1);e<114&&ph(e+1,lc)}else if(r===`mushaf-toggle-autonext`)F.mushafAutoNext=F.mushafAutoNext===!1,U(),Q(`mushaf`);else if(r===`hadith-select`&&e.dataset.hadithId)F.selectedHadithId=e.dataset.hadithId,Q(`hadith`);else if(r===`hadith-cycle-topic`){let e=[`الكل`,...new Set(mh().map(e=>e.topic).filter(Boolean))];F.hadithTopicFilter=e[(e.indexOf(F.hadithTopicFilter||`الكل`)+1)%e.length],Q(`hadith`)}else if(r===`hadith-cycle-source`){let e=[`الكل`,`متفق عليه`,`البخاري`,`مسلم`,`السنن`,`الموسوعة`];F.hadithSourceFilter=e[(e.indexOf(F.hadithSourceFilter||`الكل`)+1)%e.length],Q(`hadith`)}else if(r===`hadith-toggle-favorites-only`)F.hadithFavoritesOnly=!F.hadithFavoritesOnly,Q(`hadith`);else if(r===`hadith-toggle-favorite`&&e.dataset.hadithId){let t=e.dataset.hadithId,n=Array.isArray(F.favoriteHadithIds)?[...F.favoriteHadithIds]:[];F.favoriteHadithIds=n.includes(t)?n.filter(e=>e!==t):[...n,t],U(),Q(`hadith`)}else if(r===`hadith-toggle-search`)F.hadithSearchOpen=!F.hadithSearchOpen,F.hadithSearchOpen||(F.hadithSearchQuery=``),Q(`hadith`),F.hadithSearchOpen&&requestAnimationFrame(()=>{let e=document.getElementById(`hadith-search-input`);e&&$(e)});else if(r===`prev-hadith`)F.hadithModalIdx=(F.hadithModalIdx||0)-1,Q(`hadith`);else if(r===`next-hadith`)F.hadithModalIdx=(F.hadithModalIdx||0)+1,Q(`hadith`);else if(r===`open-radio-worship-settings`)r0(`radioWorship`);else if(r===`select-radio-station`&&e.dataset.stationId)F.radioPlaybackScope===`off`&&(F.radioPlaybackScope=`both`),sh(e.dataset.stationId),Q(F.modalType||`settings`);else if(r===`toggle-radio`)ch(),Q(F.modalType||`settings`);else if(r===`radio-vol-down`)F.radioVolume=Math.max(0,Number(((F.radioVolume??.8)-.15).toFixed(2))),R&&(R.volume=F.radioVolume),U(),Q(F.modalType);else if(r===`radio-vol-up`)F.radioVolume=Math.min(1,Number(((F.radioVolume??.8)+.15).toFixed(2))),R&&(R.volume=F.radioVolume),U(),Q(F.modalType);else if(r===`set-screen-dim`)F.screenDim=Number(e.dataset.dim||0),G(),U(),Q(F.modalType);else if(r===`start-screensaver`||r===`start-screensaver-preview`){ig(),ag(!0);try{window.AndroidTV&&typeof window.AndroidTV.previewScreensaver==`function`&&window.AndroidTV.previewScreensaver()}catch{}}else if(r===`toggle-clock-format`)F.use24HourClock=!F.use24HourClock,U(),J(),Q(F.modalType);else if(r===`open-launcher-settings`)F.settingsView=`list`,F.settingsGroupIdx=null,F.settingsGroupSec=null,Q(`settings`);else if(r===`open-real-device-settings`||r===`open-display-settings`||r===`open-sound-settings`||r===`open-network-settings`||r===`open-location-source-settings`||r===`open-app-info-settings`)t0({"open-real-device-settings":`device`,"open-display-settings":`display`,"open-sound-settings":`sound`,"open-network-settings":`network`,"open-location-source-settings":`location`,"open-app-info-settings":`appInfo`}[r]||`device`);else if(r===`set-default-launcher`)t0(`home`);else if(r===`set-default-screensaver`)t0(`dream`);else if(r===`grant-overlay-permission`){let e=window.AdhanTV,t=`failed`;if(e&&typeof e.requestOverlayPermission==`function`)try{t=e.requestOverlayPermission()?`ok`:`failed`}catch{t=`failed`}t===`ok`?Z(`تم فتح صفحة منح الإذن — فعّل "العرض فوق التطبيقات" ثم عُد.`):function(){let e=window.AndroidTV,t=e&&typeof e.getDeviceIp==`function`&&e.getDeviceIp()||`IP التلفاز`;Z(`تعذّر فتح صفحة الإذن مباشرة.

عنوان IP للتلفاز: ${t}

أوامر ADB جاهزة (Saudi TV):
adb connect ${t}:5555
adb shell appops set com.wael.tvlauncher SYSTEM_ALERT_WINDOW allow

أو افتح: إعدادات → التطبيقات → مِحور TV → الأذونات → العرض فوق التطبيقات.`)}()}else if(r===`run-full-setup`){let e=window.AndroidTV;if(e&&typeof e.runFullSetup==`function`)try{e.runFullSetup(),Z(`جاري الإعداد الكامل...`)}catch{Z(`تعذّر بدء الإعداد الكامل.`)}else Z(`الإعداد الكامل غير متوفر في هذا الغلاف.`)}else if(r===`undo-full-setup`){let e=window.AndroidTV;if(e&&typeof e.undoFullSetup==`function`)try{e.undoFullSetup(),Z(`جاري التراجع...`)}catch{Z(`تعذّر التراجع.`)}else Z(`التراجع غير متوفر.`)}else if(r===`apps-grid-load-more`)F.appsGridVisible=Number(F.appsGridVisible||8)+8,Q(`apps`);else if(r===`refresh-live-data`)A.clear(),c0(q()),u0(!0),Z(`جاري تحديث الطقس والمواقيت وأحدث الأخبار الآن...`);else if(r===`select-settings-section`)F.settingsSectionIdx=Number(e.dataset.idx||0),F.settingsView=`detail`,F.settingsGroupIdx=null,F.settingsGroupSec=null,Q(`settings`);else if(r===`select-settings-group`)F.settingsGroupIdx=Number(e.dataset.group||0),F.settingsGroupSec=e.dataset.sectionId||null,F.settingsLastGroup=F.settingsGroupIdx,Q(`settings`);else if(r===`settings-back`){if(F.settingsView===`detail`&&Number.isInteger(F.settingsGroupIdx)?F.settingsGroupIdx=null:(F.settingsView=`list`,F.settingsGroupIdx=null,F.settingsGroupSec=null),Q(`settings`),!Number.isInteger(F.settingsGroupIdx)){let e=document.querySelector(`.settings-group-list .focusable.is-last`);e&&$(e)}}else if(r===`toggle-wallpaper-rotate`)F.wallpaperRotateMinutes=Number(F.wallpaperRotateMinutes??5)>0?0:5,F.autoRotateWallpapers=F.wallpaperRotateMinutes>0,fd(),U(),Q(`settings`);else if(r===`set-wallpaper-rotate-min`){let t=Number(e.dataset.min??5);F.wallpaperRotateMinutes=t,F.autoRotateWallpapers=t>0,fd(),U(),Q(`settings`)}else if(r===`pick-wallpaper-file`){let e=document.getElementById(`wallpaper-file-input`);e&&e.click()}else if(r===`pick-wallpaper-folder`){let e=document.getElementById(`wallpaper-folder-input`);e&&e.click()}else if(r===`fetch-wp-reddit`||r===`fetch-wp-bing`||r===`fetch-wp-wiki`||r===`fetch-wp-unsplash`||r===`fetch-wp-nasa`||r===`fetch-wp-all`)o1({"fetch-wp-reddit":`reddit`,"fetch-wp-bing":`bing`,"fetch-wp-wiki":`wikipedia`,"fetch-wp-unsplash":`unsplash`,"fetch-wp-nasa":`nasa`,"fetch-wp-all":`all`}[r]);else if(r===`fetch-card-reddit`||r===`fetch-card-bing`||r===`fetch-card-wiki`||r===`fetch-card-unsplash`||r===`fetch-card-nasa`||r===`fetch-card-all`)s1({"fetch-card-reddit":`reddit`,"fetch-card-bing":`bing`,"fetch-card-wiki":`wikipedia`,"fetch-card-unsplash":`unsplash`,"fetch-card-nasa":`nasa`,"fetch-card-all":`all`}[r]);else if(r===`reset-wallpapers`)F.customWallpapers=[],K.sessionWallpapers=[],md(0),Q(`settings`),Z(`تمت استعادة الخلفيات الافتراضية`);else if(r===`set-theme-color-mode`&&e.dataset.mode)F.themeColorMode=e.dataset.mode===`custom`?`custom`:`adaptive`,dd(),U(),Q(`settings`);else if(r===`toggle-ticker-adaptive-color`)F.tickerAdaptiveColor=F.tickerAdaptiveColor===!1,F.tickerAdaptiveColor?dd():document.documentElement.style.setProperty(`--ticker-glass-rgb`,`14, 18, 28`),U(),Q(`settings`);else if(r===`color-pull-up`)F.colorPullDegree=Math.min(2,Math.round(((F.colorPullDegree??1)+.1)*10)/10),dd(),U(),Q(`settings`);else if(r===`color-pull-down`)F.colorPullDegree=Math.max(0,Math.round(((F.colorPullDegree??1)-.1)*10)/10),dd(),U(),Q(`settings`);else if(r===`color-pull-reset`)F.colorPullDegree=1,dd(),U(),Q(`settings`);else if(r===`set-theme-color`&&e.dataset.colorHex)F.themeColorMode=`custom`,F.customColorHex=e.dataset.colorHex,dd(),U(),Q(`settings`);else if(r===`set-clock-numerals`&&e.dataset.numerals)F.clockNumerals=e.dataset.numerals===`ar`?`ar`:`en`,J(),U(),Q(`settings`);else if(r===`set-clock-style`&&e.dataset.style)F.clockStyle=e.dataset.style,J(),U(),Q(`settings`);else if(r===`toggle-clock-adaptive-color`)F.clockAdaptiveColor=!F.clockAdaptiveColor,J(),U(),Q(`settings`);else if(r===`set-clock-gradient-direction`&&e.dataset.dir)F.clockGradientDirection=e.dataset.dir,G(),J(),U(),Q(`settings`);else if(r===`toggle-main-card`)F.showMainCard=F.showMainCard===!1,G(),U(),Q(`settings`);else if(r===`set-screensaver-timeout`)F.screensaverTimeout=Number(e.dataset.val||0),U(),f0(),_l(),Q(`settings`);else if(r===`set-screensaver-sleep`)F.screensaverSleepTimeout=Number(e.dataset.val||0),U(),Q(`settings`);else if(r===`toggle-screensaver-oled`)F.screensaverOledProtection=!F.screensaverOledProtection,U(),Q(`settings`);else if(r===`set-screensaver-rotate-seconds`)F.screensaverRotateSeconds=Number(e.dataset.sec||10),U(),Q(`settings`);else if(r===`toggle-screensaver-tab`){Array.isArray(F.screensaverTabs)||(F.screensaverTabs=[...F.enabledTabs||[]]);let t=e.dataset.tabId;F.screensaverTabs=F.screensaverTabs.indexOf(t)>=0?F.screensaverTabs.filter(e=>e!==t):[...F.screensaverTabs,t],U(),dg(),Q(`settings`)}else if(r===`set-screensaver-font-scale`)F.screensaverFontSize=Number(e.dataset.scale||1),_l(),U(),Q(`settings`);else if(r===`set-screensaver-card-alpha`)F.screensaverCardAlpha=Number(e.dataset.alpha||0),_l(),U(),Q(`settings`);else if(r===`set-screensaver-clock-style`)F.screensaverClockStyle=e.dataset.style||F.screensaverClockStyle,J(),U(),Q(`settings`);else if(r===`set-screensaver-clock-scale`)F.screensaverClockScale=Number(e.dataset.scale||1.1),J(),U(),Q(`settings`);else if(r===`set-screensaver-clock-alpha`)F.screensaverClockAlpha=Number(e.dataset.alpha||0),J(),U(),Q(`settings`);else if(r===`set-screensaver-ticker-mode`)F.screensaverTickerMode=e.dataset.mode||F.screensaverTickerMode,_l(),U(),Q(`settings`);else if(r===`toggle-screensaver-infobar`)F.screensaverShowInfobar=F.screensaverShowInfobar===!1,_l(),U(),Q(`settings`);else if(r===`set-screensaver-info-source`)F.screensaverInfoSource=e.dataset.source===`custom`?`custom`:`main`,F.screensaverInfoSource!==`custom`||Array.isArray(F.screensaverSlots)&&F.screensaverSlots.length===3||(F.screensaverSlots=structuredClone(co)),_l(),of(),U(),Q(`settings`);else if(r===`set-screensaver-slot`){let t=Number(e.dataset.slotIdx),n=document.querySelector(`select[data-ss-slot-idx="${t}"]`);n&&(F.screensaverSlots[t].type=n.value),of(),U(),Q(`settings`)}else if(r===`toggle-screensaver-slot-vis`){let t=Number(e.dataset.slotIdx);F.screensaverSlots[t].visible=F.screensaverSlots[t].visible===!1,of(),U(),Q(`settings`)}else if(r===`set-weather-border-thickness`&&e.dataset.thickness!==void 0)F.weatherBorderThickness=Math.max(0,Math.min(3,Number(e.dataset.thickness??0))),G(),U(),Q(`settings`);else if(r===`set-weather-bg-alpha`&&e.dataset.alpha!==void 0)F.weatherBgAlpha=Math.max(0,Math.min(1,Number(e.dataset.alpha??0))),G(),U(),Q(`settings`);else if(r===`toggle-screensaver-prayer-line`)F.screensaverShowPrayerLine=F.screensaverShowPrayerLine===!1,J(),U(),Q(`settings`);else if(r===`toggle-light-mode`)F.safePackMode=F.safePackMode!==!0,F.safePackMode||(F.balancedPackMode=!1),G(),U(),Q(`settings`),Z(F.safePackMode?`الوضع الخفيف مُفعّل — أوقفه من هنا في أي وقت`:`الوضع الخفيف متوقف`);else if(r===`toggle-smart-favorites`)F.smartFavoritesEnabled=F.smartFavoritesEnabled===!1,av(),U(),Q(`settings`);else if(r===`toggle-dock-sort-by-usage`)F.dockSortByUsage=F.dockSortByUsage===!1,ff=``,X(),U(),Q(`settings`);else if(r===`set-photo-mode-home`){let t=e.dataset.mode;[`off`,`replace`].includes(t)&&(F.photoCardModeHome=t),G(),U(),Q(`settings`)}else if(r===`set-photo-mode-ss`){let t=e.dataset.mode;[`off`,`replace`].includes(t)&&(F.photoCardModeSs=t),G(),U(),Q(`settings`)}else if(r===`set-photo-interval`){let t=Number(e.dataset.sec);[2,3,5,8,10,15,30,60].includes(t)&&(F.photoCardIntervalSec=t),G(),(F.screensaver?F.photoCardModeSs||`off`:F.photoCardModeHome||`off`)!==`off`&&hl(),U(),Q(`settings`)}else if(r===`toggle-photo-dots`)F.photoCardShowDots=F.photoCardShowDots===!1,G(),U(),Q(`settings`);else if(r===`toggle-photo-progress`)F.photoCardShowProgress=F.photoCardShowProgress===!1,G(),U(),Q(`settings`);else if(r===`set-photo-transition`){let t=e.dataset.transition;[`fade`,`slide`,`zoom`,`none`].includes(t)&&(F.photoCardTransition=t),G(),U(),Q(`settings`)}else if(r===`set-photo-fit`){let t=e.dataset.fit;[`cover`,`contain`].includes(t)&&(F.photoCardFit=t),fl(),G(),U(),Q(`settings`)}else if(r===`toggle-ui-sounds`)F.uiSoundsEnabled=F.uiSoundsEnabled===!1,U(),Q(`settings`);else if(r===`toggle-ui-sounds-menu`)F.uiSoundsMenu=F.uiSoundsMenu===!1,U(),Q(`settings`);else if(r===`toggle-ui-sounds-topbar`)F.uiSoundsTopbar=F.uiSoundsTopbar===!1,U(),Q(`settings`);else if(r===`toggle-ui-sounds-apps`)F.uiSoundsApps=F.uiSoundsApps===!1,U(),Q(`settings`);else if(r===`add-photo-url`){let e=document.getElementById(`photo-card-url-input`),t=String(e&&e.value?e.value:``).trim();t&&(Array.isArray(F.photoCardImages)||(F.photoCardImages=[]),F.photoCardImages.push(t),fl(),G(),U()),Q(`settings`)}else if(r===`add-photo-urls-bulk`){let e=(window.prompt(`أدخل روابط الصور، كل رابط في سطر`)||``).split(/\n+/).map(e=>e.trim()).filter(Boolean);e.length&&(Array.isArray(F.photoCardImages)||(F.photoCardImages=[]),F.photoCardImages.push(...e),fl(),G(),U()),Q(`settings`)}else if(r===`add-photo-files`){let e=document.createElement(`input`);e.type=`file`,e.accept=`image/*`,e.multiple=!0,e.onchange=()=>{let t=Array.from(e.files||[]);if(!t.length){Q(`settings`);return}Array.isArray(F.photoCardImages)||(F.photoCardImages=[]);let n=t.length;t.forEach(e=>{let t=new FileReader;t.onload=()=>{typeof t.result==`string`&&F.photoCardImages.push(t.result),--n===0&&(fl(),G(),U(),Q(`settings`))},t.readAsDataURL(e)})},e.click()}else if(r===`reset-photo-images`)F.photoCardImages=[`https://picsum.photos/seed/wael1/900/600`,`https://picsum.photos/seed/wael2/900/600`,`https://picsum.photos/seed/wael3/900/600`,`https://picsum.photos/seed/wael4/900/600`],F.photoCardIndex=0,fl(),G(),U(),Q(`settings`);else if(r===`remove-photo-image`){let t=Number(e.dataset.index);Array.isArray(F.photoCardImages)&&t>=0&&t<F.photoCardImages.length&&(F.photoCardImages.splice(t,1),F.photoCardImages.length===0&&(F.photoCardImages=[`https://picsum.photos/seed/wael1/900/600`]),F.photoCardIndex=0,fl(),G(),U()),Q(`settings`)}else if(r===`toggle-icon-motion-home`)F.iconMotionHome=F.iconMotionHome===!1,G(),U(),Q(`settings`);else if(r===`toggle-icon-motion-card`)F.iconMotionCard=F.iconMotionCard===!1,G(),U(),Q(`settings`);else if(r===`toggle-icon-motion-ss`)F.iconMotionSs=F.iconMotionSs===!1,G(),U(),Q(`settings`);else if(r===`clear-smart-favorites`)F.appLaunchCounts={},av(),U(),Z(`تم مسح المفضلة الذكية`),Q(`settings`);else if(r===`download-settings-backup`)ov();else if(r===`restore-settings-backup`)document.getElementById(`restore-prefs-input`)?.click();else if(r===`reset-all-settings`){if(F.resetArmed!==!0)F.resetArmed=!0,Z(`اضغط مرة أخرى خلال 5 ثوانٍ لتأكيد إعادة الضبط`),setTimeout(()=>{F.resetArmed=!1},5e3),Q(`settings`);else{F.resetArmed=!1;try{localStorage.removeItem(di)}catch{}location.reload()}}else if(r===`run-self-check`)cv(),F.settingsView=`detail`,F.settingsGroupIdx=2,F.settingsGroupSec=`backup`,Q(`settings`);else if(r===`toggle-screensaver-layout`)F.screensaverSwapLayout=!F.screensaverSwapLayout,_l(),U(),Q(`settings`);else if(r===`toggle-center-swap`)F.swapCenterStage=!F.swapCenterStage,G(),U(),Q(`settings`);else if(r===`toggle-exp-show-names`)F.expShowAppNames=F.expShowAppNames===!1,X(),U(),mu();else if(r===`cycle-exp-focus-effect`){let e=[`none`,`shadow`,`glow`];F.expFocusEffect=e[(e.indexOf(F.expFocusEffect||`glow`)+1)%e.length],pu(),U(),mu()}else if(r===`cycle-exp-glow-shape`){let e=[`static`,`pulse-fast`,`breathe`,`border`];F.expGlowShape=e[(e.indexOf(F.expGlowShape||`breathe`)+1)%e.length],pu(),U(),mu()}else if(r===`cycle-exp-glow-color`)F.expGlowColorMode=F.expGlowColorMode===`unified`?`dynamic`:`unified`,X(),U(),mu();else if(r===`exp-card-scale-up`)F.expCardScale=Math.min(1.6,Math.round(((F.expCardScale||1.08)+.04)*100)/100),pu(),U(),mu();else if(r===`exp-card-scale-down`)F.expCardScale=Math.max(.6,Math.round(((F.expCardScale||1.08)-.04)*100)/100),pu(),U(),mu();else if(r===`exp-card-gap-up`)F.expCardGap=Math.min(40,(F.expCardGap??12)+2),pu(),U(),mu();else if(r===`exp-card-gap-down`)F.expCardGap=Math.max(4,(F.expCardGap??12)-2),pu(),U(),mu();else if(r===`exp-card-radius-up`)F.expCardRadius=Math.min(40,(F.expCardRadius??16)+2),pu(),U(),mu();else if(r===`exp-card-radius-down`)F.expCardRadius=Math.max(4,(F.expCardRadius??16)-2),pu(),U(),mu();else if(r===`exp-glow-spread-up`)F.expGlowSpread=Math.min(60,(F.expGlowSpread??18)+2),pu(),U(),mu();else if(r===`exp-glow-spread-down`)F.expGlowSpread=Math.max(0,(F.expGlowSpread??18)-2),pu(),U(),mu();else if(r===`exp-glow-opacity-up`)F.expGlowOpacity=Math.min(1,Math.round(((F.expGlowOpacity??.85)+.05)*100)/100),pu(),U(),mu();else if(r===`exp-glow-opacity-down`)F.expGlowOpacity=Math.max(.1,Math.round(((F.expGlowOpacity??.85)-.05)*100)/100),pu(),U(),mu();else if(r===`toggle-tv-smooth`)F.tvSmoothMode=F.tvSmoothMode===!1,G(),U(),ip(),Q(`settings`),Z(F.tvSmoothMode?`وضع سلاسة TV مُفعّل: بلا ضبابية ولا ظلال ثقيلة مع الحفاظ على الألوان`:`وضع سلاسة TV متوقف: رجعت الضبابية والظلال الزجاجية الكاملة`);else if(r===`toggle-ultra-smooth`)F.ultraSmoothMode=F.ultraSmoothMode===!1,F.ultraSmoothMode!==!1&&(F.balancedSmoothMode=!1,F.proMode=!1,F.customMode=!1,F.tvSmoothMode=!0),G(),U(),Q(`settings`),Z(F.ultraSmoothMode?`وضع السلاسة الفائقة مُفعّل: أقصى سرعة استجابة (بدون ظلال/تمويه/توهج/حركات طويلة)`:`وضع السلاسة الفائقة متوقف`);else if(r===`toggle-experimental-mode`)F.experimentalMode=!F.experimentalMode,document.documentElement.classList.toggle(`is-experimental`,F.experimentalMode),G(),X(),U(),Q(`settings`),Z(F.experimentalMode?`الوضع التجريبي مُفعّل: التصميم الجديد (بانرات، أسماء خارجية، وهج متعدد)`:`الوضع التجريبي متوقف: رجوع للنظام الأساسي`);else if(r===`toggle-safe-pack`)F.safePackMode=F.safePackMode!==!0,F.safePackMode||(F.balancedPackMode=!1),G(),U(),Q(`settings`),Z(F.safePackMode?`الحزمة الآمنة مُفعّلة: عمل أقل في الخلفية بلا أي تغيير في الشكل`:`الحزمة الآمنة متوقفة`);else if(r===`toggle-balanced-pack`)F.balancedPackMode=F.balancedPackMode!==!0,F.balancedPackMode&&(F.safePackMode=!0),G(),U(),Q(`settings`),Z(F.balancedPackMode?`الحزمة المتوازنة مُفعّلة: أسرع أكثر مع بقاء حيوية الحركة وتبديل المحتوى`:`الحزمة المتوازنة متوقفة`);else if(r===`toggle-perf-pack`)F.perfPackMode=F.perfPackMode!==!0,G(),U(),Q(`settings`),Z(F.perfPackMode?`حزمة الأداء مُفعّلة: تقليل العمل في الخلفية (rAF/تمويه/ظلال) — يعمل مع السلاسة الفائقة`:`حزمة الأداء متوقفة`);else if(r===`toggle-balanced-smooth`)F.balancedSmoothMode=F.balancedSmoothMode!==!0,F.balancedSmoothMode===!0&&(F.ultraSmoothMode=!1,F.proMode=!1,F.customMode=!1,F.tvSmoothMode=!0),G(),U(),Q(`settings`),Z(F.balancedSmoothMode?`وضع متوسط السلاسة مُفعّل: توازن بين الجمال والسرعة`:`وضع متوسط السلاسة متوقف`);else if(r===`toggle-pro-mode`)F.proMode=F.proMode!==!0,F.proMode===!0&&(F.ultraSmoothMode=!1,F.balancedSmoothMode=!1,F.customMode=!1,F.tvSmoothMode=!1),G(),U(),Q(`settings`),Z(F.proMode?`وضع برو مُفعّل: أعلى جودة (ظلال/توهج/شفافية/حركات كاملة)`:`وضع برو متوقف`);else if(r===`toggle-custom-mode`)F.customMode=F.customMode!==!0,F.customMode===!0&&(F.ultraSmoothMode=!1,F.balancedSmoothMode=!1,F.proMode=!1,F.tvSmoothMode=!1),G(),U(),Q(`settings`),Z(F.customMode?`الوضع المخصص مُفعّل`:`الوضع المخصص متوقف`);else if(r===`toggle-grid-list`)F.gridListMode=!0,F.simpleListMode=!1,F.proListMode=!1,F.settingsView=`list`,F.settingsGroupIdx=null,F.settingsGroupSec=null,U(),Q(`settings`),Z(`قائمة شبكة مُفعّلة`);else if(r===`toggle-simple-list`)F.gridListMode=!1,F.simpleListMode=!0,F.proListMode=!1,F.settingsView=`list`,F.settingsGroupIdx=null,F.settingsGroupSec=null,U(),Q(`settings`),Z(`قائمة بسيطه مُفعّلة`);else if(r===`toggle-pro-list`)F.proListMode=!0,F.simpleListMode=!1,F.gridListMode=!1,F.settingsView=`list`,F.settingsGroupIdx=null,F.settingsGroupSec=null,U(),Q(`settings`),Z(`قائمة برو مُفعّلة`);else if(r===`toggle-custom-shadows`)F.customShadows=F.customShadows!==!0,G(),U(),Q(`settings`);else if(r===`toggle-custom-glow`)F.customGlow=F.customGlow!==!0,G(),U(),Q(`settings`);else if(r===`toggle-custom-blur`)F.customBlur=F.customBlur!==!0,G(),U(),Q(`settings`);else if(r===`toggle-custom-motion`)F.customMotion=F.customMotion!==!0,G(),U(),Q(`settings`);else if(r===`toggle-custom-ticker-fast`)F.customTickerFast=F.customTickerFast!==!0,G(),U(),Q(`settings`);else if(r===`toggle-custom-perf`)F.customPerf=F.customPerf!==!0,G(),U(),Q(`settings`);else if(r===`toggle-perf-lab`){if(F.perfLabMode=F.perfLabMode!==!0,F.perfLabMode)F.perfLabPrevModes={ultra:F.ultraSmoothMode!==!1,balanced:F.balancedSmoothMode===!0,pro:F.proMode===!0,custom:F.customMode===!0,tv:F.tvSmoothMode!==!1},F.perfLabHud=!0,ou.settingsRebuilds=0;else{let e=F.perfLabPrevModes;F.ultraSmoothMode=!e||e.ultra===!0,F.balancedSmoothMode=e?e.balanced===!0:!1,F.proMode=e?e.pro===!0:!1,F.customMode=e?e.custom===!0:!1,F.tvSmoothMode=!e||e.tv===!0,F.perfLabPrevModes=null}G(),U(),Q(`settings`),Z(F.perfLabMode?`معمل الأداء مُفعّل: كل التأثيرات تعمل الآن. أطفئ واحداً في كل مرة.`:`معمل الأداء متوقف: رجع الوضع السابق`)}else if(r===`toggle-perf-lab-hud`)F.perfLabHud=F.perfLabHud===!1,G(),U(),Q(`settings`);else if(r===`reset-perf-lab`)F.labNoBlur=!1,F.labNoShadow=!1,F.labNoFocusShadowAnim=!1,F.labNoFilter=!1,F.labNoMotion=!1,F.labNoAnim=!1,F.perfLabHud=!0,G(),U(),Q(`settings`),Z(`أُعيدت كل مفاتيح المعمل`);else if(r&&au[r]){let e=au[r];F[e]=F[e]!==!0,G(),U(),Q(`settings`)}else if(r===`set-accessibility-launcher`)t0(`accessibility`);else if(r===`toggle-card-noblur`)F.cardNoBlur=!F.cardNoBlur,G(),U(),Q(`settings`);else if(r===`topbar-alpha-down`)F.topbarAlpha=Math.max(mi,Number(((F.topbarAlpha??.62)-.1).toFixed(2))),G(),U(),Q(`settings`);else if(r===`topbar-alpha-up`)F.topbarAlpha=Math.min(hi,Number(((F.topbarAlpha??.62)+.1).toFixed(2))),G(),U(),Q(`settings`);else if(r===`topbar-alpha-set`&&e.dataset.alpha)F.topbarAlpha=Math.min(hi,Math.max(mi,Number(e.dataset.alpha||.62))),G(),U(),Q(`settings`);else if(r===`topbar-scale-down`)F.topbarScale=Math.max(gi,Number(((F.topbarScale??1)-.05).toFixed(2))),G(),U(),Q(`settings`);else if(r===`topbar-scale-up`){let e=Number(((F.topbarScale??1)+.05).toFixed(2));if(e>_i){Z(`تم الوصول للحد الأقصى الآمن للحجم (115%) لمنع التداخل`);return}F.topbarScale=e,G(),U(),Q(`settings`)}else if(r===`topbar-scale-reset`)F.topbarScale=1,G(),U(),Q(`settings`);else if(r===`toggle-topbar-circular`)F.topbarCircularMode=!F.topbarCircularMode,G(),U(),Q(`settings`);else if(r===`toggle-tools-pinned`)F.toolsPinnedOpen=!F.toolsPinnedOpen,F.toolsOpen=F.toolsPinnedOpen,G(),U(),Q(`settings`);else if(r===`toggle-topbar-swap-sides`)F.topbarSwappedSides=!F.topbarSwappedSides,G(),U(),Q(`settings`);else if(r===`move-top-item`&&e.dataset.btnId&&e.dataset.dir){let t=e.dataset.group===`tool`,n=t?[...po(F.toolsOrder,pi)]:[...po(F.topBarOrder,fi)],r=n.indexOf(e.dataset.btnId),i=r+(e.dataset.dir===`prev`?-1:1);r>=0&&i>=0&&i<n.length&&([n[r],n[i]]=[n[i],n[r]],t?F.toolsOrder=n:F.topBarOrder=n,G(),U(),Q(`settings`))}else if(r===`toggle-top-visibility`&&e.dataset.btnId){let t=e.dataset.btnId;if(t===`settings`)return;let n=Array.isArray(F.hiddenTopIds)?[...F.hiddenTopIds]:[];F.hiddenTopIds=n.includes(t)?n.filter(e=>e!==t):[...n,t],G(),U(),Q(`settings`)}else if(r===`card-scale-down`)F.cardScale=Math.max(ea,Number(((F.cardScale??1)-.04).toFixed(2))),G(),U(),Q(`settings`);else if(r===`card-scale-up`){let e=Number(((F.cardScale??1)+.04).toFixed(2));if(e>ta){Z(`تم الوصول للحد الأقصى الآمن لحجم البطاقة (112%)`);return}F.cardScale=e,G(),U(),Q(`settings`)}else if(r===`card-scale-reset`)F.cardScale=1,G(),U(),Q(`settings`);else if(r===`card-alpha-down`)F.cardNoBlur=!1,F.cardAlpha=Math.max(na,Number(((F.cardAlpha??.78)-.1).toFixed(2))),G(),U(),Q(`settings`);else if(r===`card-alpha-up`)F.cardNoBlur=!1,F.cardAlpha=Math.min(ra,Number(((F.cardAlpha??.78)+.1).toFixed(2))),G(),U(),Q(`settings`);else if(r===`card-alpha-set`&&e.dataset.alpha)F.cardNoBlur=!1,F.cardAlpha=Math.min(ra,Math.max(na,Number(e.dataset.alpha||.78))),G(),U(),Q(`settings`);else if(r===`card-glow-down`)F.cardGlow=Math.max(ia,Number(((F.cardGlow??.6)-.15).toFixed(2))),G(),U(),Q(`settings`);else if(r===`card-glow-up`){let e=Number(((F.cardGlow??.6)+.15).toFixed(2));if(e>aa){Z(`تم الوصول للحد الأقصى لوهج البطاقة (200%)`);return}F.cardGlow=e,G(),U(),Q(`settings`)}else if(r===`card-glow-reset`)F.cardGlow=.6,G(),U(),Q(`settings`);else if(r===`card-frame-down`)F.cardFrame=Math.max(ca,Number(((F.cardFrame??1.3)-.3).toFixed(1))),G(),U(),Q(`settings`);else if(r===`card-frame-up`){let e=Number(((F.cardFrame??1.3)+.3).toFixed(1));if(e>la){Z(`تم الوصول للحد الأقصى لسمك الإطار (4px)`);return}F.cardFrame=e,G(),U(),Q(`settings`)}else if(r===`card-frame-reset`)F.cardFrame=1.3,G(),U(),Q(`settings`);else if(r===`card-light-down`)F.cardLight=Math.max(oa,Number(((F.cardLight??1)-.1).toFixed(2))),G(),U(),Q(`settings`);else if(r===`card-light-up`){let e=Number(((F.cardLight??1)+.1).toFixed(2));if(e>sa){Z(`تم الوصول للحد الأقصى لإضاءة البطاقة (160%)`);return}F.cardLight=e,G(),U(),Q(`settings`)}else if(r===`card-light-reset`)F.cardLight=1,G(),U(),Q(`settings`);else if(r===`set-card-duration`)F.cardRotateSeconds=Number(e.dataset.sec||10),d1(),U(),Q(`settings`);else if(r===`move-card-tab`&&e.dataset.tabKey&&e.dataset.dir){let t=[...po(F.tabOrder,li)],n=t.indexOf(e.dataset.tabKey),r=n+(e.dataset.dir===`prev`?-1:1);n>=0&&r>=0&&r<t.length&&([t[n],t[r]]=[t[r],t[n]],F.tabOrder=t,U(),Y(F.activeTabIdx,!1),Q(`settings`))}else if(r===`toggle-card-tab`&&e.dataset.tabKey){let t=e.dataset.tabKey,n=F.enabledTabs.includes(t);if(n&&F.enabledTabs.length<=1){Z(`يجب إبقاء تبويب واحد على الأقل مفعّلاً`);return}F.enabledTabs=n?F.enabledTabs.filter(e=>e!==t):[...F.enabledTabs,t],U(),Y(0,!0),Q(`settings`)}else if(r===`toggle-add-note-form`)F.showAddNoteForm=!F.showAddNoteForm,Q(`settings`),F.showAddNoteForm&&requestAnimationFrame(()=>document.getElementById(`settings-note-input`)?.focus());else if(r===`save-new-note`){let t=e.dataset.formPrefix===`modal`?`modal`:`settings`,n=document.getElementById(`${t}-note-input`),r=document.getElementById(`${t}-note-kind`),i=(n?n.value:F.draftNoteText||``).trim(),a=r?r.value:F.draftNoteKind||`مهمة`;if(!i){Z(`يرجى كتابة نص المذكرة أو المهمة أولاً`),n?.focus();return}let o=Array.isArray(F.notesTasks)?F.notesTasks:[];F.notesTasks=[{id:`note-${Date.now()}`,text:i,kind:a,done:!1},...o],F.draftNoteText=``,F.showAddNoteForm=!1,U(),W()[F.activeTabIdx]===`notes`&&Y(F.activeTabIdx,!1),Z(`تمت إضافة المذكرة بنجاح`),Q(F.modalType||`notes`)}else if(r===`toggle-note-done`&&e.dataset.noteId){let t=e.dataset.noteId;F.notesTasks=(F.notesTasks||[]).map(e=>e.id===t?{...e,done:!e.done}:e),U(),W()[F.activeTabIdx]===`notes`&&Y(F.activeTabIdx,!1),Q(F.modalType||`notes`)}else if(r===`delete-note`&&e.dataset.noteId){let t=e.dataset.noteId;F.notesTasks=(F.notesTasks||[]).filter(e=>e.id!==t),U(),W()[F.activeTabIdx]===`notes`&&Y(F.activeTabIdx,!1),Q(F.modalType||`notes`)}else if(r===`toggle-add-birthday-form`)F.showAddBirthdayForm=!F.showAddBirthdayForm,Q(`settings`),F.showAddBirthdayForm&&requestAnimationFrame(()=>document.getElementById(`settings-bd-name`)?.focus());else if(r===`save-new-birthday`){let t=e.dataset.formPrefix===`modal`?`modal`:`settings`,n=document.getElementById(`${t}-bd-name`),r=document.getElementById(`${t}-bd-day`),i=document.getElementById(`${t}-bd-month`),a=(n?n.value:F.draftBdName||``).trim(),o=Number(r?r.value:F.draftBdDay||1),s=Number(i?i.value:F.draftBdMonth||1);if(!a){Z(`يرجى إدخال الاسم أو المناسبة`),n?.focus();return}F.birthdays=[...Array.isArray(F.birthdays)?F.birthdays:[],{id:`bd-${Date.now()}`,name:a,day:o,month:s}],F.draftBdName=``,F.showAddBirthdayForm=!1,U(),W()[F.activeTabIdx]===`birthdays`&&Y(F.activeTabIdx,!1),Z(`تمت إضافة عيد الميلاد وحساب العد التنازلي`),Q(F.modalType||`birthdays`)}else if(r===`delete-birthday`&&e.dataset.bdId){let t=e.dataset.bdId;F.birthdays=(F.birthdays||[]).filter(e=>e.id!==t),U(),W()[F.activeTabIdx]===`birthdays`&&Y(F.activeTabIdx,!1),Q(F.modalType||`birthdays`)}else if(r===`toggle-news-source`&&e.dataset.group&&e.dataset.sourceId){let t=e.dataset.group,n=e.dataset.sourceId,r=Array.isArray(F.selectedNewsSources?.[t])?F.selectedNewsSources[t]:uo[t],i=r.includes(n);if(i&&r.length<=1){Z(`يجب إبقاء مصدر واحد على الأقل مفعّلاً لهذا التبويب`);return}F.selectedNewsSources[t]=i?r.filter(e=>e!==n):[...r,n],U(),s0(t),W()[F.activeTabIdx]===t&&Y(F.activeTabIdx,!1),Q(`settings`)}else if(r===`onboarding-open-wizard`)F.onboardingStep=0,Q(`onboarding`);else if(r===`onboarding-next`||r===`onboarding-skip`)F.onboardingStep=Math.min(5,Number(F.onboardingStep||0)+1),Q(`onboarding`);else if(r===`onboarding-back`)F.onboardingStep=Math.max(0,Number(F.onboardingStep||0)-1),Q(`onboarding`);else if(r===`onboarding-finish`||r===`onboarding-defaults`)F.onboardingDone=!0,F.onboardingStep=0,U(),ig(),Z(r===`onboarding-defaults`?`تم البدء بالإعدادات الافتراضية — يمكنك تخصيص كل شيء من الإعدادات`:`تم حفظ إعدادات الترحيب بنجاح`);else if(r===`onboarding-later`)F.onboardingStep=0,U(),ig(),Z(`يمكنك إكمال معالج الترحيب لاحقاً من قائمة الإعدادات`);else if(r===`onboarding-team`&&e.dataset.team)F.favoriteTeam=e.dataset.team,U(),Y(F.activeTabIdx,!1),Q(`onboarding`);else if(r===`onboarding-toggle-tab`&&e.dataset.tabKey){let t=e.dataset.tabKey,n=F.enabledTabs.includes(t);if(n&&F.enabledTabs.length<=1){Z(`يجب إبقاء تبويب واحد على الأقل مفعّلاً`);return}F.enabledTabs=n?F.enabledTabs.filter(e=>e!==t):[...F.enabledTabs,t],U(),Y(0,!0),Q(`onboarding`)}else if(r===`onboarding-toggle-source`&&e.dataset.group&&e.dataset.sourceId){let t=e.dataset.group,n=e.dataset.sourceId,r=Array.isArray(F.selectedNewsSources?.[t])?F.selectedNewsSources[t]:uo[t],i=r.includes(n);if(i&&r.length<=1){Z(`يجب إبقاء مصدر واحد على الأقل مفعّلاً لهذا التبويب`);return}F.selectedNewsSources[t]=i?r.filter(e=>e!==n):[...r,n],U(),s0(t),Q(`onboarding`)}else if(r===`toggle-notif-flag`&&e.dataset.flag){let t=e.dataset.flag;if(t===`notificationsEnabled`)F.notificationsEnabled=F.notificationsEnabled===!1;else if(t===`notifTasks`)F.notifTasks=F.notifTasks===!1;else if(t===`notifBirthdays`)F.notifBirthdays=F.notifBirthdays===!1;else if(t===`notifNational`)F.notifNational=F.notifNational===!1;else if(t===`notifGlobal`)F.notifGlobal=F.notifGlobal===!1;else if(t===`notifIslamic`)F.notifIslamic=F.notifIslamic===!1;else if(t===`notifQuietEnabled`)F.notifQuietEnabled=!F.notifQuietEnabled;else if(t===`notifSound`)F.notifSound=F.notifSound===!1;else return;U(),Q(`settings`)}else if(r===`set-notif-option`&&e.dataset.key){let t=e.dataset.key,n=Number(e.dataset.value||0);if(t===`notifLeadDays`)F.notifLeadDays=Math.min(30,Math.max(0,n));else if(t===`notifLeadHours`)F.notifLeadHours=Math.min(23,Math.max(0,n));else if(t===`notifRepeatCount`)F.notifRepeatCount=Math.min(10,Math.max(1,n));else if(t===`notifRepeatEveryMinutes`)F.notifRepeatEveryMinutes=Math.min(240,Math.max(5,n));else if(t===`notifQuietStart`)F.notifQuietStart=Math.min(23,Math.max(0,n));else if(t===`notifQuietEnd`)F.notifQuietEnd=Math.min(23,Math.max(0,n));else if(t===`notifTasksReminderHour`)F.notifTasksReminderHour=Math.min(23,Math.max(0,n));else return;U(),Q(`settings`)}else if(r===`test-notification`)ih();else if(r===`set-league-pref`&&e.dataset.league)F.leagueId=e.dataset.league,U(),Y(F.activeTabIdx,!1),Q(`settings`);else if(r===`toggle-modal-autorotate`)F.modalAutoRotate=F.modalAutoRotate===!1,ts=0,U(),Q(`settings`);else if(r===`set-modal-rotate-sec`&&e.dataset.sec)F.modalAutoRotate=!0,F.modalRotateSeconds=Number(e.dataset.sec||12),ts=0,U(),Q(`settings`);else if(r===`set-modal-veil`&&e.dataset.veil)F.modalVeilMode=e.dataset.veil,G(),U(),Q(`settings`);else if(r===`toggle-nav-hints`)F.showNavHints=F.showNavHints===!1,G(),U(),Q(`settings`);else if(r===`move-modal-window`&&e.dataset.modalId&&e.dataset.dir){let t=[...po(F.modalOrder,oo)],n=t.indexOf(e.dataset.modalId),r=n+(e.dataset.dir===`prev`?-1:1);n>=0&&r>=0&&r<t.length&&([t[n],t[r]]=[t[r],t[n]],F.modalOrder=t,U(),Q(`settings`))}else if(r===`toggle-modal-visibility`&&e.dataset.modalId){let t=e.dataset.modalId,n=Array.isArray(F.hiddenModalIds)?[...F.hiddenModalIds]:[],r=n.includes(t);if(!r&&oo.length-n.length<=1){Z(`يجب إبقاء نافذة توسعة واحدة على الأقل ظاهرة`);return}F.hiddenModalIds=r?n.filter(e=>e!==t):[...n,t],U(),Q(`settings`)}else if(r===`open-target-modal`&&e.dataset.target)Q(e.dataset.target);else if(r===`toggle-app-dock`)F.showAppDock=F.showAppDock===!1,G(),U(),Q(`settings`);else if(r===`toggle-apps-grid-on-dock-down`)F.openAppsGridOnDockDown=F.openAppsGridOnDockDown===!1,U(),Q(`settings`);else if(r===`dock-scale-down`)F.dockScale=Math.max(ma,Number(((F.dockScale??1)-.05).toFixed(2))),G(),U(),Q(`settings`);else if(r===`dock-scale-up`){let e=Number(((F.dockScale??1)+.05).toFixed(2));if(e>ha){Z(`تم الوصول للحد الأقصى لحجم التطبيقات (130%)`);return}F.dockScale=e,G(),U(),Q(`settings`)}else if(r===`dock-scale-reset`)F.dockScale=1,G(),U(),Q(`settings`);else if(r===`dock-focus-down`)F.dockFocusScale=Math.max(ga,Number(((F.dockFocusScale??1.08)-.02).toFixed(2))),G(),U(),Q(`settings`);else if(r===`dock-focus-up`){let e=Number(((F.dockFocusScale??1.08)+.02).toFixed(2));if(e>_a){Z(`تم الوصول للحد الأقصى لتكبير التركيز (124%)`);return}F.dockFocusScale=e,G(),U(),Q(`settings`)}else if(r===`dock-focus-reset`)F.dockFocusScale=1.08,G(),U(),Q(`settings`);else if(r===`dock-glow-down`)F.dockGlow=Math.max(eo,Number(((F.dockGlow??.45)-.2).toFixed(2))),G(),U(),Q(`settings`);else if(r===`dock-glow-up`){let e=Number(((F.dockGlow??.45)+.2).toFixed(2));F.dockGlow=e>to?to:e,G(),U(),Q(`settings`)}else if(r===`dock-glow-set`&&e.dataset.glow!==void 0)F.dockGlow=Math.min(to,Math.max(eo,Number(e.dataset.glow||0))),G(),U(),Q(`settings`);else if(r===`set-dock-glow-mode`&&e.dataset.mode)F.dockGlowColorMode=[`app`,`custom`].includes(e.dataset.mode)?e.dataset.mode:`adaptive`,Number(F.dockGlow??0)===0&&(F.dockGlow=.65),G(),U(),Q(`settings`);else if(r===`set-dock-glow-color`&&e.dataset.colorHex)F.dockGlowColorMode=`custom`,F.dockGlowColorHex=e.dataset.colorHex,G(),U(),Q(`settings`);else if(r===`dock-bg-alpha-down`)F.dockBgAlpha=Math.max(0,Number(((F.dockBgAlpha??0)-.1).toFixed(2))),G(),U(),Q(`settings`);else if(r===`dock-bg-alpha-up`)F.dockBgAlpha=Math.min(1,Number(((F.dockBgAlpha??0)+.1).toFixed(2))),G(),U(),Q(`settings`);else if(r===`dock-bg-alpha-set`&&e.dataset.alpha!==void 0)F.dockBgAlpha=Math.min(1,Math.max(0,Number(e.dataset.alpha||0))),G(),U(),Q(`settings`);else if(r===`dock-round-down`){let e=Number(F.dockRoundness??25);F.dockShape=`custom`,F.dockRoundness=Math.max(0,e-15),G(),X(),U(),Q(`settings`)}else if(r===`dock-round-up`){let e=Number(F.dockRoundness??25);F.dockShape=`custom`,F.dockRoundness=Math.min(100,e+15),G(),X(),U(),Q(`settings`)}else if(r===`set-dock-shape`&&e.dataset.shape){let t=e.dataset.shape;F.dockShape=t,t in io&&(F.dockRoundness=io[t]),G(),X(),U(),Q(`settings`)}else if(r===`toggle-favorite-app`&&e.dataset.appId){let t=e.dataset.appId,n=al(t);if(!n)return;let r=Array.isArray(F.enabledAppIds)&&F.enabledAppIds.includes(t);if(r){if(F.enabledAppIds.length<=1){Z(`يجب إبقاء تطبيق واحد على الأقل في شريط المفضلة`);return}F.enabledAppIds=F.enabledAppIds.filter(e=>e!==t)}else{if(n.packageName&&!nl().some(e=>e.id===t)){let e=String(n.name||``);F.customApps=[...Array.isArray(F.customApps)?F.customApps:[],{id:t,name:e,category:`تطبيق مثبّت`,bg:n.dominantColor?n.dominantColor:`#1e293b`,color:`#f8fafc`,glowRgb:`96, 178, 224`,badgeText:e.length>14?`${e.slice(0,14)}..`:e,iconType:`play`,iconUrl:n.iconUrl||``,packageName:n.packageName}]}Array.isArray(F.enabledAppIds)||(F.enabledAppIds=[]),F.enabledAppIds.includes(t)||(F.enabledAppIds=[...F.enabledAppIds,t]),Array.isArray(F.dockOrder)||(F.dockOrder=[]),F.dockOrder.includes(t)||(F.dockOrder=[...F.dockOrder,t])}X(),U(),F.appOptionsId=``,ig(),Z(r?`تمت إزالة التطبيق من المفضلة`:`تمت إضافة التطبيق إلى المفضلة`)}else if(r===`toggle-hide-app`&&e.dataset.appId){let t=e.dataset.appId;Array.isArray(F.expAppHidden)||(F.expAppHidden=[]),F.expAppHidden.indexOf(t)>=0?(F.expAppHidden=F.expAppHidden.filter(e=>e!==t),Z(`تم إظهار التطبيق`)):(F.expAppHidden=[...F.expAppHidden,t],Z(`تم إخفاء التطبيق`)),X(),U(),Q(`app-options`)}else if(r===`toggle-move-menu`)F.appOptionsMoveOpen=!F.appOptionsMoveOpen,Q(`app-options`);else if(r===`app-info`&&e.dataset.appId){let t=al(e.dataset.appId),n=window.AndroidTV,r=!1;if(t?.packageName&&n&&typeof n.openAppInfo==`function`)try{r=!!n.openAppInfo(t.packageName)}catch{r=!1}r?ig():Z(t?`${t.name} · ${t.packageName||t.category||`تطبيق`}`:`معلومات التطبيق غير متاحة`)}else if(r===`uninstall-app`&&e.dataset.appId){let t=e.dataset.appId,n=al(t);if(n?.packageName){let e=window.AndroidTV,r=!1;if(e&&typeof e.uninstallApp==`function`)try{r=!!e.uninstallApp(n.packageName)}catch{r=!1}r?(F.customApps=(Array.isArray(F.customApps)?F.customApps:[]).filter(e=>e.id!==t),F.enabledAppIds=(Array.isArray(F.enabledAppIds)?F.enabledAppIds:[]).filter(e=>e!==t),F.dockOrder=(Array.isArray(F.dockOrder)?F.dockOrder:[]).filter(e=>e!==t),X(),U(),ig(),Z(`تم فتح نافذة إلغاء التثبيت`)):Z(`تعذّر إلغاء التثبيت من هذا الجهاز`);return}F.customApps=(Array.isArray(F.customApps)?F.customApps:[]).filter(e=>e.id!==t),F.enabledAppIds=(Array.isArray(F.enabledAppIds)?F.enabledAppIds:[]).filter(e=>e!==t),F.dockOrder=(Array.isArray(F.dockOrder)?F.dockOrder:[]).filter(e=>e!==t),F.appOptionsId=``,X(),U(),ig(),Z(`تم حذف التطبيق من الشبكة`)}else if(r===`open-dock-order`)F.appOptionsMoveOpen=!1,r0(`dock`);else if(r===`reset-favorites`)F.enabledAppIds=[...b],F.dockOrder=[...y.map(e=>e.id),...Array.isArray(F.customApps)?F.customApps.map(e=>e.id):[]],X(),U(),Q(`app-options`),Z(`تمت إعادة المفضلة الافتراضية`);else if(r===`move-dock-app`&&e.dataset.appId&&e.dataset.dir){let t=sl(),n=t.indexOf(e.dataset.appId),r=n+(e.dataset.dir===`prev`?-1:1);if(n>=0&&r>=0&&r<t.length){[t[n],t[r]]=[t[r],t[n]];let e=nl().map(e=>e.id).filter(e=>!t.includes(e));F.dockOrder=[...t,...e],X(),U(),Q(F.modalType===`app-options`?`app-options`:`settings`)}}else if(r===`remove-dock-app`&&e.dataset.appId){let t=e.dataset.appId;if(F.enabledAppIds.length<=1){Z(`يجب إبقاء تطبيق واحد على الأقل في شريط المفضلة`);return}F.enabledAppIds=F.enabledAppIds.filter(e=>e!==t),X(),U(),F.modalType===`app-options`?(F.appOptionsId=``,ig(),Z(`تمت إزالة التطبيق من شريط المفضلة`)):Q(`settings`)}else if(r===`add-dock-app`){let e=document.getElementById(`add-dock-app-select`),t=e?e.value:``;if(!t){Z(`اختر تطبيقاً للإضافة`);return}Array.isArray(F.enabledAppIds)||(F.enabledAppIds=[]),F.enabledAppIds.includes(t)||F.enabledAppIds.push(t),Array.isArray(F.dockOrder)||(F.dockOrder=[]),F.dockOrder.includes(t)||F.dockOrder.push(t),X(),U(),F.modalType===`app-options`?Q(`app-options`):Q(F.modalType||`settings`),Z(`تمت إضافة التطبيق إلى شريط المفضلة`)}else if(r===`uninstall-custom-app`&&e.dataset.appId){let t=e.dataset.appId;F.customApps=(Array.isArray(F.customApps)?F.customApps:[]).filter(e=>e.id!==t),F.enabledAppIds=F.enabledAppIds.filter(e=>e!==t),F.dockOrder=(Array.isArray(F.dockOrder)?F.dockOrder:[]).filter(e=>e!==t),F.appOptionsId=``,X(),U(),ig(),Z(`تم إلغاء تثبيت التطبيق وحذفه من الشبكة`)}else if(r===`add-dock-app`&&e.dataset.appId){let t=e.dataset.appId;F.enabledAppIds.includes(t)||(F.enabledAppIds=[...F.enabledAppIds,t]),Array.isArray(F.dockOrder)&&F.dockOrder.includes(t)||(F.dockOrder=[...F.dockOrder||[],t]),X(),U(),Q(`settings`)}else if(r===`add-custom-dock-app`){let e=document.getElementById(`custom-app-name-input`),t=document.getElementById(`custom-app-icon-select`),n=document.getElementById(`custom-app-color-select`),r=(e?e.value:F.draftCustomAppName||``).trim();if(!r){Z(`يرجى إدخال اسم التطبيق المراد إضافته أولاً`),e?.focus();return}let i=t?t.value:F.draftCustomAppIcon||`play`,a=ao[n?n.value:F.draftCustomAppColor||`blue`]||ao.blue,o=`custom-${Date.now()}`,s={id:o,name:r,category:`مفضلة مخصصة`,bg:a.bg,color:a.color,glowRgb:a.glowRgb,badgeText:r.length>14?`${r.slice(0,14)}..`:r,iconType:i};F.customApps=[...Array.isArray(F.customApps)?F.customApps:[],s],F.enabledAppIds=[...F.enabledAppIds,o],F.dockOrder=[...Array.isArray(F.dockOrder)?F.dockOrder:[],o],F.draftCustomAppName=``,X(),U(),Z(`تمت إضافة "${r}" إلى شريط التطبيقات المفضلة`),Q(`settings`)}else if(r===`toggle-dock-app`&&e.dataset.appId){let t=e.dataset.appId,n=F.enabledAppIds.includes(t);if(n&&F.enabledAppIds.length<=1){Z(`يجب إبقاء تطبيق واحد على الأقل في الشريط`);return}F.enabledAppIds=n?F.enabledAppIds.filter(e=>e!==t):[...F.enabledAppIds,t],n||Array.isArray(F.dockOrder)&&F.dockOrder.includes(t)||(F.dockOrder=[...F.dockOrder||[],t]),X(),U(),Q(F.modalType||`settings`)}else if(r===`toggle-compact-bar`)F.showCompactBar=F.showCompactBar===!1,G(),U(),Q(`settings`);else if(r===`compact-bar-alpha-down`)F.compactBarNoBlur=!1,F.compactBarAlpha=Math.max(.1,Number(((F.compactBarAlpha??.78)-.1).toFixed(2))),G(),U(),Q(`settings`);else if(r===`compact-bar-alpha-up`)F.compactBarNoBlur=!1,F.compactBarAlpha=Math.min(1,Number(((F.compactBarAlpha??.78)+.1).toFixed(2))),G(),U(),Q(`settings`);else if(r===`compact-bar-alpha-set`&&e.dataset.alpha)F.compactBarNoBlur=!1,F.compactBarAlpha=Math.min(1,Math.max(.1,Number(e.dataset.alpha))),G(),U(),Q(`settings`);else if(r===`toggle-compact-bar-noblur`)F.compactBarNoBlur=!F.compactBarNoBlur,G(),U(),Q(`settings`);else if(r===`toggle-compact-bar-glass`)F.compactBarGlass=!F.compactBarGlass,G(),U(),Q(`settings`);else if(r===`move-info-slot`&&e.dataset.slotIdx!==void 0&&e.dataset.dir){let t=Array.isArray(F.compactBarSlots)?[...F.compactBarSlots]:structuredClone(co),n=Number(e.dataset.slotIdx),r=n+(e.dataset.dir===`prev`?-1:1);n>=0&&r>=0&&r<t.length&&([t[n],t[r]]=[t[r],t[n]],F.compactBarSlots=t,of(),U(),Q(`settings`))}else if(r===`toggle-info-slot-visibility`&&e.dataset.slotIdx!==void 0){let t=Array.isArray(F.compactBarSlots)?[...F.compactBarSlots]:structuredClone(co),n=Number(e.dataset.slotIdx);t[n]&&(t[n]={...t[n],visible:t[n].visible===!1},F.compactBarSlots=t,of(),U(),Q(`settings`))}else if(r===`toggle-ticker-bar`)F.showTickerBar=F.showTickerBar===!1,G(),U(),Q(`settings`);else if(r===`set-ticker-speed`)F.tickerSpeed=Number(e.dataset.speed||45),U(),ip(),Q(`settings`);else if(r===`ticker-scale-down`)F.tickerScale=Math.max(fa,Number(((F.tickerScale??1)-.05).toFixed(2))),G(),U(),Q(`settings`);else if(r===`ticker-scale-up`){let e=Number(((F.tickerScale??1)+.05).toFixed(2));if(e>pa){Z(`تم الوصول للحد الأقصى لحجم الشريط المتحرك (135%)`);return}F.tickerScale=e,G(),U(),Q(`settings`)}else if(r===`ticker-scale-reset`)F.tickerScale=1,G(),U(),Q(`settings`);else if(r===`ticker-alpha-down`)F.tickerNoBlur=!1,F.tickerAlpha=Math.max(ua,Number(((F.tickerAlpha??.76)-.1).toFixed(2))),G(),U(),Q(`settings`);else if(r===`ticker-alpha-up`)F.tickerNoBlur=!1,F.tickerAlpha=Math.min(da,Number(((F.tickerAlpha??.76)+.1).toFixed(2))),G(),U(),Q(`settings`);else if(r===`ticker-alpha-set`&&e.dataset.alpha)F.tickerNoBlur=!1,F.tickerAlpha=Math.min(da,Math.max(ua,Number(e.dataset.alpha||.76))),G(),U(),Q(`settings`);else if(r===`toggle-ticker-noblur`)F.tickerNoBlur=!F.tickerNoBlur,G(),U(),Q(`settings`);else if(r===`toggle-ticker-section`&&e.dataset.section){let t=e.dataset.section,n={...F.tickerSections||lo},r=Object.values(n).filter(Boolean).length;if(n[t]&&r<=1){Z(`يجب إبقاء قسم واحد على الأقل مفعّلاً في الشريط المتحرك`);return}n[t]=!n[t],F.tickerSections=n,U(),ip(),Q(`settings`)}else if(r===`add-local-forex-pairs`){let e=D(q().countryCode||`PS`),t=e.currencyCode||`ILS`,n=te(t,x.find(e=>e.code===t)?.shortName||e.currencyName,e.currencySymbol),r=Array.isArray(F.forexItems)?[...F.forexItems]:[],i=new Set(r.map(e=>e.id)),a=n.filter(e=>!i.has(e.id));if(a.length===0){Z(`جميع أزواج ${e.currencyName} المشهورة مضافة بالفعل`);return}F.forexItems=[...a,...r],K.markets=[...a,...K.markets||[]],U(),ip(),l0(),Z(`تمت إضافة ${a.length} أزواج لعملة ${e.currencyName} بالعربية`),Q(`settings`)}else if(r===`add-custom-forex-pair`){let e=document.getElementById(`forex-base-select`),t=document.getElementById(`forex-quote-select`),n=e?e.value:F.draftForexBase||`USD`,r=t?t.value:F.draftForexQuote||`ILS`;if(n===r){Z(`يرجى اختيار عملتين مختلفتين لتكوين الزوج`);return}let i=`fx-${n}-${r}`,a=Array.isArray(F.forexItems)?[...F.forexItems]:[];if(a.some(e=>e.id===i)){Z(`هذا الزوج مضاف بالفعل في القائمة`);return}let o=x.find(e=>e.code===n),s=x.find(e=>e.code===r),c={id:i,kind:`forex`,base:n,quote:r,label:`${o?.shortName||n} / ${s?.shortName||r}`,symbol:s?.symbol||r,value:`جاري الجلب...`,delta:`مباشر`,trend:`up`};F.forexItems=[c,...a],K.markets=[c,...K.markets||[]],U(),ip(),l0(),Z(`تمت إضافة زوج: ${c.label}`),Q(`settings`)}else if(r===`toggle-forex-commodity`&&e.dataset.itemId){let t=e.dataset.itemId,n=Array.isArray(F.forexItems)?[...F.forexItems]:[];if(n.some(e=>e.id===t)){if(n.length<=1){Z(`يجب إبقاء عنصر واحد على الأقل في قائمة الفوركس`);return}F.forexItems=n.filter(e=>e.id!==t),K.markets=(K.markets||[]).filter(e=>e.id!==t)}else{let e=ee.find(e=>e.id===t);e&&(F.forexItems=[...n,{...e}],K.markets=[...K.markets||[],{...e}])}U(),ip(),l0(),Q(`settings`)}else if(r===`remove-forex-item`&&e.dataset.itemId){let t=e.dataset.itemId,n=Array.isArray(F.forexItems)?[...F.forexItems]:[];if(n.length<=1){Z(`يجب إبقاء زوج أو عنصر واحد على الأقل`);return}F.forexItems=n.filter(e=>e.id!==t),K.markets=(K.markets||[]).filter(e=>e.id!==t),U(),ip(),Q(`settings`)}else if(r===`focus-linked-section`&&e.dataset.sectionId){let t=e.dataset.sectionId;if(t===`modals`){let e=cl(),t=W()[F.activeTabIdx];Q(e.includes(t)?t:e[0]||`prayer`);return}if(t===`device`){t0(`device`);return}if(ig(),t===`location`){let e=document.getElementById(`btn-weather`);e&&!e.hidden&&$(e),hu(`btn-weather`)}else if(t===`appearance`){let e=ld();Z(`الخلفية الحالية: ${(e[F.wallpaperIdx]||e[0])?.name||``}`)}else if(t===`topbar`){let e=document.getElementById(`btn-settings`);e&&$(e),hu(`top-bar`)}else if(t===`card`){if(F.showMainCard===!1){Z(`البطاقة الرئيسية مخفية حالياً`);return}let e=document.getElementById(`main-info-card`);e&&$(e),hu(`main-info-card`)}else if(t===`dock`){let e=document.querySelector(`#app-dock .app-card`);e&&$(e),hu(`dock-wrapper`)}else if(t===`infobar`)hu(`compact-info-bar`);else if(t===`ticker`)hu(`ticker-bar`);else if(t===`fonts`){Z(`تُطبق الخطوط المختارة على الساعة والبطاقة والنصوص مباشرة`),hu(`digital-clock`);let e=document.getElementById(`main-info-card`);e&&F.showMainCard!==!1&&($(e),hu(`main-info-card`))}else if(t===`radioWorship`){F.toolsPinnedOpen||(F.toolsOpen=!0,hh(!1));let e=document.getElementById(`tool-btn-radio`);e&&!e.hidden?($(e),hu(`tool-btn-radio`)):hu(`top-bar`)}else t===`notifications`&&(ih(),hu(`adhan-banner`))}else if(r===`set-font-ui`&&e.dataset.fontId)F.fontUi=e.dataset.fontId,G(),U(),Q(`settings`);else if(r===`set-font-sacred`&&e.dataset.fontId)F.fontSacred=e.dataset.fontId,G(),U(),Q(`settings`);else if(r===`set-font-clock`&&e.dataset.fontId)F.fontClock=e.dataset.fontId,G(),U(),Q(`settings`);else if(r===`font-scale-down`)F.fontScale=Math.max(no,Number(((F.fontScale??1)-.05).toFixed(2))),G(),U(),Q(`settings`);else if(r===`font-scale-up`){let e=Number(((F.fontScale??1)+.05).toFixed(2));if(e>ro){Z(`تم الوصول للحد الأقصى لحجم الخط (125%)`);return}F.fontScale=e,G(),U(),Q(`settings`)}else if(r===`font-scale-reset`)F.fontScale=1,G(),U(),Q(`settings`);else if(r===`set-font-weight`&&e.dataset.weight){let t=Number(e.dataset.weight||400);F.fontWeightMode=[400,500,700].includes(t)?t:400,G(),U(),Q(`settings`)}else if(r===`reset-fonts`)F.fontUi=`tajawal`,F.fontSacred=`amiri`,F.fontClock=`tajawal`,F.fontScale=1,F.fontWeightMode=400,G(),U(),Z(`تمت استعادة الخطوط الافتراضية`),Q(`settings`);else if(r===`set-radio-scope`&&e.dataset.scope){let t=e.dataset.scope;F.radioPlaybackScope=t,t===`off`&&F.radioPlaying&&R&&!R.paused?(fs=!1,R.pause()):(t===`main`&&F.screensaver&&F.radioPlaying&&R||t===`screensaver`&&!F.screensaver&&F.radioPlaying&&R)&&R.pause(),U(),Q(`settings`)}else if(r===`set-radio-catalog-tab`&&e.dataset.tab)F.radioCatalogTab=e.dataset.tab,F.radioSearchQuery=``,Q(`settings`);else if(r===`toggle-radio-favorite`&&e.dataset.stationId){let t=e.dataset.stationId,n=Array.isArray(F.favoriteRadioIds)?[...F.favoriteRadioIds]:[];F.favoriteRadioIds=n.includes(t)?n.filter(e=>e!==t):[...n,t],U(),Q(`settings`)}else if(r===`load-more-local-radios`)op(q().countryCode,!0);else if(r===`load-all-reciters`)sp();else if(r===`add-custom-radio`){let e=document.getElementById(`custom-radio-name-input`),t=document.getElementById(`custom-radio-url-input`),n=(e?e.value:F.draftCustomRadioName||``).trim(),r=(t?t.value:F.draftCustomRadioUrl||``).trim();if(!n||!/^https?:\/\//i.test(r)){Z(`يرجى إدخال اسم الإذاعة ورابط بث مباشر صحيح يبدأ بـ https://`),n?t?.focus():e?.focus();return}let i={id:`custom-rad-${Date.now()}`,name:n,city:`إذاعة مضافة يدوياً`,category:`بث مباشر مخصص`,group:`custom`,streamUrl:r};F.customRadioStations=[i,...Array.isArray(F.customRadioStations)?F.customRadioStations:[]],F.favoriteRadioIds=[...new Set([i.id,...F.favoriteRadioIds||[]])],F.draftCustomRadioName=``,F.draftCustomRadioUrl=``,F.radioCatalogTab=`favorites`,U(),sh(i.id),Z(`تمت إضافة "${n}" وتشغيلها`),Q(`settings`)}else if(r===`set-adhan-subpanel`&&e.dataset.subpanel)F.adhanSubPanel=e.dataset.subpanel,Q(`settings`);else if(r===`set-adhan-scope`&&e.dataset.scope){let t=e.dataset.scope;F.adhanScope=t,F.adhanEnabled=t!==`off`,t===`off`&&K.adhanPlaying&&fm(!0),U(),Q(`settings`)}else if(r===`set-adhan-autoplay`&&e.dataset.mode)F.adhanAutoPlay=e.dataset.mode===`notify`?`notify`:`auto`,U(),Q(`settings`);else if(r===`set-adhan-play-mode`&&e.dataset.mode)F.adhanPlayMode=e.dataset.mode===`snippet`?`snippet`:`full`,U(),Q(`settings`);else if(r===`set-adhan-snippet-sec`&&e.dataset.sec)F.adhanSnippetSeconds=Number(e.dataset.sec||25),U(),Q(`settings`);else if(r===`adhan-vol-down`||r===`adhan-vol-up`){let e=r===`adhan-vol-up`?.1:-.1,t=Math.max(.1,Math.min(1,Math.round((Number(F.adhanVolume??.8)+e)*10)/10));F.adhanVolume=t,z&&(z.volume=t),B&&(B.volume=t),U(),Q(`settings`)}else if(r===`set-adhan-duck`&&e.dataset.pct!==void 0)F.adhanDuckLevel=Math.max(0,Math.min(.5,Number(e.dataset.pct)/100)),U(),Q(`settings`);else if(r===`toggle-adhan-reminder`)F.adhanReminderEnabled=!F.adhanReminderEnabled,U(),Q(`settings`);else if(r===`set-adhan-reminder-min`&&e.dataset.min)F.adhanReminderMinutes=Number(e.dataset.min||10),U(),Q(`settings`);else if(r===`toggle-adhan-reminder-sound`)F.adhanReminderSound=!F.adhanReminderSound,U(),Q(`settings`);else if(r===`toggle-adhan-dua`)F.adhanDuaEnabled=!F.adhanDuaEnabled,U(),Q(`settings`);else if(r===`cycle-adhan-prayer-mode`&&e.dataset.prayerId){let t=e.dataset.prayerId,n=[`full`,`snippet`,`silent`,`off`],r={...F.adhanPrayerModes||{fajr:`full`,dhuhr:`full`,asr:`full`,maghrib:`full`,isha:`full`}},i=r[t]||`full`,a=n[(n.indexOf(i)+1)%n.length];r[t]=a,F.adhanPrayerModes=r,F.adhanPrayers={...F.adhanPrayers||{},[t]:a!==`off`},U(),Q(`settings`)}else if(r===`set-all-prayers-full`)F.adhanPrayerModes={fajr:`full`,dhuhr:`full`,asr:`full`,maghrib:`full`,isha:`full`},F.adhanPrayers={fajr:!0,dhuhr:!0,asr:!0,maghrib:!0,isha:!0},U(),Q(`settings`);else if(r===`select-adhan-voice`&&e.dataset.adhanId)F.selectedAdhanId=e.dataset.adhanId,U(),Q(`settings`);else if(r===`select-fajr-adhan-voice`&&e.dataset.adhanId)F.selectedFajrAdhanId=e.dataset.adhanId,U(),Q(`settings`);else if(r===`set-prayer-method`&&e.dataset.methodId)F.prayerMethod=e.dataset.methodId,U(),c0(q()),Q(`settings`);else if(r===`adjust-prayer-offset`&&e.dataset.prayerId){let t=e.dataset.prayerId,n=Number(e.dataset.delta||0),r={...F.prayerOffsets||{fajr:0,sunrise:0,dhuhr:0,asr:0,maghrib:0,isha:0}};r[t]=Math.max(-15,Math.min(15,Number(r[t]||0)+n)),F.prayerOffsets=r,U(),J(),Y(F.activeTabIdx,!1),Q(`settings`)}else if(r===`reset-prayer-offsets`)F.prayerOffsets={fajr:0,sunrise:0,dhuhr:0,asr:0,maghrib:0,isha:0},U(),J(),Y(F.activeTabIdx,!1),Q(`settings`);else if(r===`clear-adhan-log`)F.adhanHistoryLog=[],U(),Q(`settings`);else if(r===`test-adhan`){let e=cd().prayer,t=hm(e,{testMode:!0});_m(e,{isTest:!0}),Z(t?`بدأت تجربة الأذان: شريط على الشاشة + نافذة النظام + الصوت.`:`بدأت تجربة الأذان بالشريط والصوت. النافذة العائمة تحتاج إذن «العرض فوق التطبيقات».`)}else if(r===`test-fajr-adhan`){let e=(sd()?.prayers||[]).find(e=>e.id===`fajr`)||{id:`fajr`,name:`الفجر`,adhan:`5:04 ص`};hm(e,{testMode:!0}),_m(e,{isTest:!0,forceFajrVoice:!0})}else if(r===`play-pending-adhan`){let e=ac||ic;if(e){let t=e;ac=ic=null,_m(t.prayerObj,{...t.opts||{},forcePlay:!0})}else _m(cd().prayer,{isTest:!0})}else if(r===`stop-adhan`)fm(!0);else if(r===`test-adhan-reminder`){let e=q(),t=cd().prayer,n=Number(F.adhanReminderMinutes??10);nm(),hm(t,{shortMode:!0,testMode:!0}),cm({title:`تجربة تذكير قبل الأذان · ${t.name}`,sub:`سوف ينبّهك الجهاز قبل الأذان بـ ${n} دقائق حسب توقيت ${e.cityName} (${t.adhan})`,showStopButton:!1,autoHideMs:2e4}),Z(`هذا هو إشعار التذكير: شريط ذهبي أعلى الشاشة + نغمة تنبيه.`)}else if(r===`request-overlay-permission`)gm();else if(r===`check-overlay-permission`){let e=window.AdhanTV;if(!e||typeof e.canDrawOverlays!=`function`)Z(`الفحص يعمل داخل تطبيق التلفزيون فقط.`);else{let t=!1;try{t=!!e.canDrawOverlays()}catch{t=!1}Z(t?`النظام يقول: إذن الظهور فوق التطبيقات ممنوح.`:`النظام يقول: الإذن غير ممنوح. افتح صفحة الإذن وامنحه.`)}}else if(r===`dismiss-adhan-banner`)sm();else if(r===`tap-dhikr`&&e.dataset.dhikrId){let t=e.dataset.dhikrId;(F.adhkarRemaining[t]??0)>0&&(--F.adhkarRemaining[t],J(),Q(`adhkar`))}else if(r===`reset-adhkar`)F.adhkarRemaining=Object.fromEntries(v.map(e=>[e.id,e.count])),J(),Q(`adhkar`);else if(r===`set-wallpaper`)md(Number(e.dataset.idx||0)),Q(`settings`);else if(r===`set-fav-team`&&e.dataset.team)F.favoriteTeam=e.dataset.team,U(),Y(F.activeTabIdx,!1),Q(`settings`);else if(r===`toggle-autorotate`)F.autoRotate=!F.autoRotate,U(),Q(`settings`);else if(r===`cycle-ticker`){let e=[`all`,`markets`,`news`];F.tickerMode=e[(e.indexOf(F.tickerMode)+1)%e.length],U(),ip(),Q(`settings`)}else if(r===`launch-app`)ol(e.dataset.appId||``),ig(),Z(`جاري تشغيل تطبيق ${e.dataset.appName||``}...`);else if(r===`launch-device-app`&&e.dataset.devicePackage){let t=window.AndroidTV,n=e.dataset.devicePackage,r=!1;if(t&&typeof t.launchApp==`function`)try{r=!!t.launchApp(n)}catch{r=!1}ig(),Z(r?`جاري تشغيل ${e.dataset.appName||`التطبيق`}...`:`تعذّر تشغيل التطبيق على هذا الجهاز`)}}}function _g(e){let t=e.key;if(t===`Escape`||t===`Esc`||t===`Backspace`||t===`GoBack`||t===`BrowserBack`||t===`XF86Back`)return!0;let n=e.keyCode||e.which||0;return n===4||n===8||n===27||n===461||n===10009}function e_(){if(F.screensaver)return ag(!1),!0;if(_o)return og(!1),!0;if(F.modalType===`mushaf`&&F.mushafFullscreen)return F.mushafFullscreen=!1,Q(`mushaf`),!0;let e=document.getElementById(`adhan-banner`),t=!(!z||z.paused||z.ended)||!(!B||B.paused||B.ended);if(K.adhanBannerVisible||e&&!e.hidden||t)return fm(!0),F.modalType&&ig(),!0;if(F.modalType===`settings`&&F.settingsView===`detail`){let e=document.querySelector(`[data-modal-action="settings-back"]`);if(e)return e.click(),!0}if(F.modalType)return ig(),!0;if(F.toolsOpen&&!F.toolsPinnedOpen){F.toolsOpen=!1,hh(!1);let e=document.getElementById(`btn-tools`);return e&&$(e),!0}return!1}var t_=null,n_=null,r_=!1,i_=!1,a_=0,o_=!1,s_=350,c_=!1,l_=null,u_=!1;function d_(e){let t=e.dataset.appId||(e.dataset.devicePackage?`device:${e.dataset.devicePackage}`:``);al(t)&&(F.appOptionsId=t,F.appOptionsMoveOpen=!1,l_=e.getBoundingClientRect(),Q(`app-options`))}function f_(e){let t=window.innerWidth,n=window.innerHeight,r=e.offsetWidth||340,i=e.offsetHeight||420,a=t/2-r/2,o=n/2-i/2;l_&&(a=l_.left+l_.width/2-r/2,(o=l_.top-i-14)<18&&(o=l_.bottom+14)),a=Math.max(18,Math.min(t-r-18,a)),o=Math.max(18,Math.min(n-i-18,o)),e.style.position=`absolute`,e.style.left=`${Math.round(a)}px`,e.style.top=`${Math.round(o)}px`,e.style.margin=`0`}function p_(e,t=!1,n=500){t_&&window.clearTimeout(t_),n_=e,r_=!1,t_=window.setTimeout(()=>{t_=null,n_===e&&(t&&!o_?(n_=null,i_=!0,a_=performance.now(),gg(e)):(r_=!0,i_=t,a_=performance.now(),c_=!0,window.setTimeout(()=>{c_=!1},700),d_(e)))},n)}function m_(){let e=document.getElementById(`app`);if(!e)return;let t=document.getElementById(`modal-overlay`);t&&!u_&&(u_=!0,t.addEventListener(`click`,e=>{e.target===t&&ig()}));let n=e=>{let t=e.target instanceof Element?e.target:null;return t?t.closest(`.app-card, .apps-drawer-item[data-app-id]`):null};e.addEventListener(`pointerdown`,e=>{let t=n(e);t&&($(t),p_(t))});for(let t of[`pointerup`,`pointercancel`,`pointerleave`])e.addEventListener(t,e=>{n(e)&&(r_||t_&&(window.clearTimeout(t_),n_=t_=null))});e.addEventListener(`contextmenu`,e=>{let t=n(e);t&&(e.preventDefault(),r_?(r_=!1,n_=null):(t_&&window.clearTimeout(t_),n_=t_=null,r_=!1,c_=!0,window.setTimeout(()=>{c_=!1},700),d_(t)))})}function h_(e){return e.key===`Enter`||e.key===` `||e.key===`Select`||e.key===`Accept`||e.keyCode===13||e.keyCode===23||e.keyCode===66}function g_(e){if(!h_(e)||(o_=!0,i_=!1,!n_))return;let t=n_,n=r_;t_&&=(window.clearTimeout(t_),null),n_=null,r_=!1,n||gg(t)}var __=null,e1=0,t1=-1;function n1(e){if(F.screensaver){e.preventDefault(),ag(!1);return}if(F.searchOpen){nv(e);return}if(e.key===`/`&&!F.modalType){e.preventDefault(),h0();return}e.key&&e.key.startsWith(`Arrow`)&&(document.documentElement.classList.add(`is-rapid-nav`),__&&window.clearTimeout(__),__=window.setTimeout(()=>{document.documentElement.classList.remove(`is-rapid-nav`),__=null},320));let t=e.target,n=t?t.tagName:``,r=(n===`SELECT`||n===`INPUT`)&&(e.key===`ArrowUp`||e.key===`ArrowDown`);if(r&&t&&(t.blur(),I!==t&&$(t)),t&&!r&&(n===`INPUT`||n===`TEXTAREA`||n===`SELECT`)){if(_g(e)){e.preventDefault(),t.blur();return}if(e.key===`Enter`&&t.tagName===`INPUT`){if(e.preventDefault(),t.id===`settings-note-input`||t.id===`modal-note-input`){let e=t.id.startsWith(`modal-`)?`modal`:`settings`,n=document.querySelector(`[data-modal-action="save-new-note"][data-form-prefix="${e}"]`);n&&gg(n)}else if(t.id===`settings-bd-name`||t.id===`modal-bd-name`){let e=t.id.startsWith(`modal-`)?`modal`:`settings`,n=document.querySelector(`[data-modal-action="save-new-birthday"][data-form-prefix="${e}"]`);n&&gg(n)}else if(t.id===`location-search-input`){let e=document.querySelector(`[data-modal-action="search-location"]`);e&&gg(e)}else if(t.id===`custom-app-name-input`){let e=document.querySelector(`[data-modal-action="add-custom-dock-app"]`);e&&gg(e)}else if(t.id===`custom-radio-name-input`||t.id===`custom-radio-url-input`){let e=document.querySelector(`[data-modal-action="add-custom-radio"]`);e&&gg(e)}}return}let i=e.key;if(F.modalType&&(ts=0),_g(e)){e.preventDefault(),e_();return}if(h_(e)){let t=performance.now();if(i_){let n=!e.repeat&&t-a_>1200;if(a_=t,!n){e.preventDefault();return}i_=!1}if(a_=t,I){if(e.preventDefault(),I.id===`main-info-card`&&!_o){og(!0);try{u1(ll(),!1)}catch{}Z(`اختر التبويب بـ ◄ ► ثم اضغط OK لعرض التفاصيل`);return}let n=I.closest(`.app-card, .apps-drawer-item[data-app-id]`)||null;if(n){if(e.preventDefault(),e.repeat)return;p_(n,!0,s_);return}i_=!0,a_=t,gg(I)}return}if(![`ArrowLeft`,`ArrowRight`,`ArrowUp`,`ArrowDown`].includes(i))return;if(e.preventDefault(),F.modalType){let e=cl(),t=e.indexOf(F.modalType),n=document.getElementById(`modal-container`);if(!n)return;let r=Array.from(n.querySelectorAll(`.focusable`));if(F.modalType===`settings`){n.classList.add(`is-navigating`),requestAnimationFrame(()=>n.classList.remove(`is-navigating`));let e=n.querySelector(`.settings-nav-pane, .settings-accordion-list`),t=n.querySelector(`.settings-detail-pane, .settings-detail-view`);if(n._settingsNavItems=e?Array.from(e.querySelectorAll(`.focusable`)):[],n._settingsDetailItems=t?Array.from(t.querySelectorAll(`.focusable`)):[],e||t){let r=e=>e.getClientRects().length>0&&!e.disabled,a=(n._settingsNavItems||[]).filter(r),o=(n._settingsDetailItems||[]).filter(r),s=!!(I&&e&&e.contains(I)),c=!!(I&&t&&t.contains(I));if(s&&F.gridListMode===!0){let e=hg(a,I,i);e&&$(e);return}if(s){if(i===`ArrowUp`||i===`ArrowDown`){let e=a[a.indexOf(I)+(i===`ArrowDown`?1:-1)];e&&$(e);return}if(i===`ArrowLeft`){let e=I&&hg(o,I,`ArrowLeft`)||o[0];e&&$(e);return}if(i===`ArrowRight`)return}if(c&&I&&I.closest(`.settings-inline-body`)){let e=hg(o,I,i);if(!e){let t=o.indexOf(I);e=t>=0&&o[t+(i===`ArrowDown`||i===`ArrowRight`?1:-1)]||null}e&&$(e);return}if(c&&(F.simpleListMode===!0||F.gridListMode===!0)){if(I&&I.closest(`.settings-group-list.is-grid`)){let e=o.filter(e=>e.classList.contains(`settings-group-item`)),t=hg(e.length?e:o,I,i);t&&$(t);return}if(I&&I.closest(`.settings-reorder-list`)){let e=I.closest(`.settings-reorder-list`),t=null;if(e){let n=Array.from(e.querySelectorAll(`.settings-reorder-row`)).filter(e=>e.getClientRects().length>0),r=n.length>0?n:[I],a=e.closest(`.is-dense-grid`)?2:1,o=Math.ceil(r.length/a),s=I.closest(`.settings-reorder-row`)||I,c=r.indexOf(s);c<0&&(c=r.findIndex(e=>e.contains(I)));let l=Math.floor(c/a),u=c%a,d=e=>e.getClientRects().length>0&&!e.disabled,f=Array.from(s.querySelectorAll(`.focusable`)),p=f.indexOf(I);if(i===`ArrowDown`){let e=l+1;if(e<o){let n=e*a+u;if(n<r.length){let e=Array.from(r[n].querySelectorAll(`.focusable`)),i=p>=0?e[p]:null;i&&i.disabled&&(i=e.find(e=>!e.disabled)||null),i&&!i.disabled&&(t=i)}}}else if(i===`ArrowUp`){let e=l-1;if(e>=0){let n=e*a+u;if(n>=0&&n<r.length){let e=Array.from(r[n].querySelectorAll(`.focusable`)),i=p>=0?e[p]:null;i&&i.disabled&&(i=e.find(e=>!e.disabled)||null),i&&!i.disabled&&(t=i)}}}else if(i===`ArrowRight`){let e=f.filter(d),n=e.indexOf(I);if(n>=0&&n+1<e.length)t=e[n+1];else if(u+1<a){let e=l*a+(u+1);if(e<r.length){let n=Array.from(r[e].querySelectorAll(`.focusable`)).filter(d);n.length&&(t=n[0])}}else{let e=l+1;if(e<o){let n=e*a;if(n<r.length){let e=Array.from(r[n].querySelectorAll(`.focusable`)).filter(d);e.length&&(t=e[0])}}}}else if(i===`ArrowLeft`){let e=f.filter(d),n=e.indexOf(I);if(n>0)t=e[n-1];else if(u>0){let e=l*a+(u-1);if(e>=0&&e<r.length){let n=Array.from(r[e].querySelectorAll(`.focusable`)).filter(d);n.length&&(t=n[n.length-1])}}else{let e=l-1;if(e>=0){let n=Math.min(a,r.length-e*a)-1,i=e*a+n;if(i>=0&&i<r.length){let e=Array.from(r[i].querySelectorAll(`.focusable`)).filter(d);e.length&&(t=e[e.length-1])}}}}}t&&$(t);return}let e=o[o.indexOf(I)+(i===`ArrowDown`?1:i===`ArrowUp`?-1:0)];e&&$(e);return}if(c){let e=o.map(e=>e.getBoundingClientRect()),t=[];o.forEach((n,r)=>{let i=e[r],a=i.top+i.height/2,o=t.find(e=>Math.abs(e.centerY-a)<=Math.max(10,i.height*.5));o?o.items.push(n):t.push({centerY:a,items:[n]})}),t.sort((e,t)=>e.centerY-t.centerY);let n=I,r=n?t.find(e=>e.items.includes(n)):t[0];if(!r){o[0]&&$(o[0]);return}if(i===`ArrowLeft`||i===`ArrowRight`){let e=i===`ArrowRight`?-1:1,t=n?r.items.indexOf(n):0,a=r.items[t+e];a&&$(a);return}if(t.length<=1)return;let a=t[t.indexOf(r)+(i===`ArrowDown`?1:-1)];if(a){let e=n?n.getBoundingClientRect():{left:0,width:0},t=e.left+e.width/2,r=a.items[0],i=1/0;for(let e of a.items){let n=e.getBoundingClientRect(),a=Math.abs(n.left+n.width/2-t);a<i&&(i=a,r=e)}$(r)}else{let e=n?o.indexOf(n):-1,t=e>=0?o[e+(i===`ArrowDown`?1:-1)]:null;t&&$(t)}return}}}let a=I&&n.contains(I)?I:r[0],o=a?hg(r,a,i):null;if(o){$(o);return}if(i===`ArrowDown`||i===`ArrowUp`){let e=n,t=Math.max(120,Math.round(e.clientHeight*.6));e.scrollTop+=i===`ArrowDown`?t:-t;return}if(t!==-1&&e.length>1&&(i===`ArrowLeft`||i===`ArrowRight`)){if(Date.now()-ns<300)return;ns=Date.now(),Q(e[(t+(i===`ArrowLeft`?1:-1)+e.length)%e.length])}return}let a=I||rg();if(!a)return;if(a.id===`main-info-card`){if(_o&&(i===`ArrowLeft`||i===`ArrowRight`)){Y(F.activeTabIdx+(i===`ArrowLeft`?1:-1));return}if(!_o&&(i===`ArrowLeft`||i===`ArrowRight`)){let e=document.getElementById(`btn-adhkar`);if(i===(F.swapCenterStage?`ArrowRight`:`ArrowLeft`)&&e&&!e.hidden){$(e);return}let t=hg([...mg(`topBar`),...mg(`hero`)],a,i);t&&$(t);return}if(i===`ArrowUp`){og(!1);let e=mg(`topBar`)[0]||document.getElementById(`btn-settings`);e&&$(e);return}if(i===`ArrowDown`){og(!1);let e=mg(`favs`);if(e[0])$(e[0]);else{let e=mg(`dock`);e[0]&&$(e[0])}return}}if(a.id===`btn-adhkar`){if(i===(F.swapCenterStage?`ArrowLeft`:`ArrowRight`)&&F.showMainCard!==!1){let e=document.getElementById(`main-info-card`);e&&$(e);return}if(i===`ArrowUp`){let e=document.getElementById(`btn-weather`);if(e&&!e.hidden)$(e);else{let e=mg(`topBar`);e[0]&&$(e[0])}return}if(i===`ArrowDown`){let e=mg(`dock`);e[e.length-1]&&$(e[e.length-1]);return}}let o=a.dataset.zone;if(o===`topBar`){let t=mg(`topBar`);if(i===`ArrowLeft`||i===`ArrowRight`){let n=typeof performance<`u`?performance.now():Date.now();if(n-e1<55){e.preventDefault();return}e1=n;let r=t1;if((r<0||r>=t.length||t[r]!==a)&&(r=t.indexOf(a),t1=r),r>=0&&t.length>1){let e=i===`ArrowLeft`?Math.min(t.length-1,r+1):Math.max(0,r-1);e!==r&&t[e]&&(t1=e,$(t[e]))}return}if(i===`ArrowDown`){if(a.id===`btn-weather`||F.showMainCard===!1){let e=document.getElementById(`btn-adhkar`);e&&$(e)}else{let e=document.getElementById(`main-info-card`);e&&$(e)}return}}if(o===`favs`){let e=mg(`favs`);if(i===`ArrowLeft`||i===`ArrowRight`){let t=hg(e,a,i);t&&$(t);return}if(i===`ArrowUp`){let e=rg();e&&$(e);return}if(i===`ArrowDown`){let e=mg(`dock`);e[0]&&$(e[0]);return}}if(o===`dock`){let e=mg(`dock`);if(i===`ArrowLeft`||i===`ArrowRight`){let t=hg(e,a,i);t&&$(t);return}if(i===`ArrowUp`){let e=rg();e&&$(e)}if(i===`ArrowDown`){if(F.openAppsGridOnDockDown===!1)return;Q(`apps`);let e=document.querySelector(`#modal-container .apps-drawer-item`);e&&$(e)}}}function r1(e){return new Promise(t=>{let n=URL.createObjectURL(e),r=new Image;r.onload=()=>{try{let e=1600,i=r.naturalWidth>e?e/r.naturalWidth:1,a=Math.max(1,Math.round(r.naturalWidth*i)),o=Math.max(1,Math.round(r.naturalHeight*i)),s=document.createElement(`canvas`);s.width=a,s.height=o;let c=s.getContext(`2d`);if(!c){URL.revokeObjectURL(n),t(null);return}c.drawImage(r,0,0,a,o);let l=s.toDataURL(`image/jpeg`,.78);URL.revokeObjectURL(n),t(l.length<39e4?l:null)}catch{URL.revokeObjectURL(n),t(null)}},r.onerror=()=>{URL.revokeObjectURL(n),t(null)},r.src=n})}async function i1(e){if(!e||e.length===0)return;let t=Array.from(e).filter(e=>e.type.startsWith(`image/`)||/\.(jpe?g|png|webp|gif|avif|bmp)$/i.test(e.name));if(t.length===0){Z(`لم يتم العثور على صور صالحة في الاختيار`);return}let n=ld().length;if(t.length===1){let e=t[0],n=await r1(e),r=e.name.replace(/\.[^.]+$/,``),i={id:`local-${Date.now()}`,name:r.length>30?`${r.slice(0,30)}...`:r||`صورة من الجهاز`,location:`من الجهاز`,url:n||URL.createObjectURL(e),fallbackAccent:[96,178,224]};n?F.customWallpapers=[...F.customWallpapers||[],i].slice(-14):K.sessionWallpapers.push(i),md(ld().length-1)}else{for(let e of t.slice(0,30)){let t=e.name.replace(/\.[^.]+$/,``);K.sessionWallpapers.push({id:`folder-${Date.now()}-${Math.random().toString(36).slice(2,6)}`,name:t.length>30?`${t.slice(0,30)}...`:t||`صورة`,location:`مجلد الجهاز`,url:URL.createObjectURL(e),fallbackAccent:[96,178,224]})}md(n)}Z(`تمت إضافة ${Math.min(t.length,30)} صورة من الجهاز`),F.modalType===`settings`&&Q(`settings`)}function a1(e){return new Promise(t=>{if(!e||!e.url){t(null);return}let n=new Image;n.referrerPolicy=`no-referrer`;let r=!1,i=window.setTimeout(()=>{r||(r=!0,t(null))},6500);n.onload=()=>{if(r)return;r=!0,window.clearTimeout(i);let a=Number(n.naturalWidth||0),o=Number(n.naturalHeight||0);a>=1280&&o>=720&&a>=o*1.15?t(e):t(null)},n.onerror=()=>{r||(r=!0,window.clearTimeout(i),t(null))},n.src=e.url})}async function o1(e){if(!K.wallpaperLoading){K.wallpaperLoading=!0,F.modalType===`settings`&&Q(`settings`);try{let t=await fr(e);if(!t||t.length===0){Z(`تعذّر جلب صور جديدة من هذا المصدر حالياً`);return}let n=new Set(ld().map(e=>e.url)),r=t.filter(e=>e?.url&&!n.has(e.url)),i=(await Promise.allSettled(r.slice(0,32).map(e=>a1(e)))).filter(e=>e.status===`fulfilled`&&e.value).map(e=>e.value);if(i.length===0){Z(`لم تجتز الصور الجديدة فحص الدقة العالية (HD+) — جرّب مصدراً آخر`);return}F.customWallpapers=[...Array.isArray(F.customWallpapers)?[...F.customWallpapers]:[],...i].slice(-80);let a=ld().indexOf(i[0]);md(a>=0?a:ld().length-1),Z(`تم جلب وفحص ${i.length} خلفية عالية الدقة خالية من التلف والغباش`)}catch{Z(`حدث خطأ أثناء جلب الخلفيات من الإنترنت`)}finally{K.wallpaperLoading=!1,F.modalType===`settings`&&Q(`settings`)}}}async function s1(e){if(!K.wallpaperLoading){K.wallpaperLoading=!0,F.modalType===`settings`&&Q(`settings`);try{let t=await fr(e);if(!t||t.length===0){Z(`تعذّر جلب صور جديدة حالياً`);return}let n=new Set(Array.isArray(F.photoCardImages)?F.photoCardImages:[]),r=t.map(e=>e&&e.url).filter(e=>typeof e==`string`&&!n.has(e));if(!r.length){Z(`لا توجد صور جديدة`);return}Array.isArray(F.photoCardImages)||(F.photoCardImages=[]),F.photoCardImages.push(...r.slice(0,24)),F.photoCardIndex=0,fl(),G(),U(),Z(`تم جلب ${Math.min(r.length,24)} صورة للبطاقة`)}catch{Z(`حدث خطأ أثناء جلب الصور`)}finally{K.wallpaperLoading=!1,F.modalType===`settings`&&Q(`settings`)}}}function c1(){return as&&as.isConnected||(as=document.getElementById(`card-progress-fill`)),as}function l1(){if(F.screensaver)return!1;let e=document.activeElement;if(!e)return!1;let t=document.getElementById(`main-info-card`),n=document.getElementById(`photo-card`);return!!(t&&(t===e||t.contains(e))||n&&n.hidden===!1&&(n===e||n.contains(e)))}function u1(e,t){let n=c1();if(!n||typeof n.animate!=`function`)return null;if(L||((L=n.animate([{transform:`scaleX(0)`},{transform:`scaleX(1)`}],{duration:e,iterations:1,fill:`both`,easing:`linear`})).pause(),L.currentTime=0,is=e,L.onfinish=()=>{F.showMainCard===!1||!F.autoRotate||F.modalType||_o||l1()||F.toolsOpen&&!F.toolsPinnedOpen||Y(F.activeTabIdx+1,!0)}),is!==e){let t=L.effect,n=Number(L.currentTime)||0,r=is>0?Math.min(1,n/is):0;t&&typeof t.updateTiming==`function`&&t.updateTiming({duration:e}),L.currentTime=r*e,is=e}return t?(L.playState===`finished`||L.playState===`paused`)&&((Number(L.currentTime)||0)>=e-1&&(L.currentTime=0),L.play()):L.playState===`running`&&L.pause(),L}function d1(){es=0,L&&(L.currentTime=0,L.playState!==`running`&&L.play())}var f1=!1;function p1(){f1||document.hidden||(f1=!0,requestAnimationFrame(e=>{f1=!1,m1(e)}))}document.addEventListener(`visibilitychange`,()=>{document.hidden||p1()});function m1(e){let t=Math.min(100,Math.max(0,e-ss));ss=e;let n=ll(),r=!document.hidden&&F.showMainCard!==!1&&F.autoRotate&&!F.modalType&&!_o&&!l1()&&(!F.toolsOpen||F.toolsPinnedOpen);if(!u1(n,r)){let e=c1();if(r&&(es+=t)>=n&&Y(F.activeTabIdx+1,!0),e){let t=`scaleX(${Math.min(1,Math.max(0,es/n)).toFixed(4)})`;t!==pf&&(pf=t,e.style.transform=t)}}if(rs=!1,F.modalType&&!document.hidden){let e=document.getElementById(`modal-progress-track`),n=document.getElementById(`modal-progress-fill`),r=cl(),i=F.modalType?r.indexOf(F.modalType):-1,a=document.activeElement?.tagName||``,o=a===`INPUT`||a===`TEXTAREA`||a===`SELECT`,s=!!F.modalType&&F.modalAutoRotate!==!1&&!F.screensaver&&!o&&i!==-1&&r.length>1;if(rs=s,e&&(e.hidden=!s),s){let e=Number(F.modalRotateSeconds||12)*1e3;if((ts+=t)>=e)ts=0,Q(r[(i+1)%r.length]);else if(n){let t=`scaleX(${Math.min(1,Math.max(0,ts/e)).toFixed(4)})`;t!==mf&&(mf=t,n.style.transform=t)}}}document.hidden||!rs&&L||p1()}function h1(){window.addEventListener(`keydown`,n1,{capture:!0}),window.addEventListener(`keyup`,g_,{capture:!0}),window.__tvBack=e_,window.__tvLocationPermissionResult=i0;let e=document.getElementById(`wallpaper-file-input`);e&&e.addEventListener(`change`,()=>{i1(e.files),e.value=``});let t=document.getElementById(`wallpaper-folder-input`);t&&t.addEventListener(`change`,()=>{i1(t.files),t.value=``}),document.addEventListener(`input`,e=>{let t=e.target;if(t){if(t.id===`settings-note-input`||t.id===`modal-note-input`)F.draftNoteText=t.value;else if(t.id===`settings-note-kind`||t.id===`modal-note-kind`)F.draftNoteKind=t.value;else if(t.id===`settings-bd-name`||t.id===`modal-bd-name`)F.draftBdName=t.value;else if(t.id===`settings-bd-day`||t.id===`modal-bd-day`)F.draftBdDay=Number(t.value||1);else if(t.id===`settings-bd-month`||t.id===`modal-bd-month`)F.draftBdMonth=Number(t.value||1);else if(t.id===`location-search-input`)F.locationSearchQuery=t.value,F.locationSearchDone=!1;else if(t.id===`apps-search-input`){if(F.appsSearchQuery=t.value,F.modalType===`apps`){let e=t.selectionStart||t.value.length;Q(`apps`);let n=document.getElementById(`apps-search-input`);n&&($(n),n.setSelectionRange(e,e))}}else if(t.id===`custom-app-name-input`)F.draftCustomAppName=t.value;else if(t.id===`radio-search-input`){let e=t;if(F.radioSearchQuery=e.value,F.modalType===`settings`){let t=e.selectionStart||e.value.length;Q(`settings`);let n=document.getElementById(`radio-search-input`);n&&($(n),n.setSelectionRange(t,t))}}else if(t.id===`custom-radio-name-input`)F.draftCustomRadioName=t.value;else if(t.id===`custom-radio-url-input`)F.draftCustomRadioUrl=t.value;else if(t.id===`custom-theme-color-picker`)F.themeColorMode=`custom`,F.customColorHex=t.value,dd();else if(t.id===`dock-glow-color-picker`)F.dockGlowColorMode=`custom`,F.dockGlowColorHex=t.value,G();else if(t.id===`mushaf-search-input`){let e=t;if(F.mushafSearchQuery=e.value,F.modalType===`mushaf`){let t=e.selectionStart||e.value.length;Q(`mushaf`);let n=document.getElementById(`mushaf-search-input`);n&&($(n),n.setSelectionRange(t,t))}}else if(t.id===`hadith-search-input`){let e=t;if(F.hadithSearchQuery=e.value,F.modalType===`hadith`){let t=e.selectionStart||e.value.length;Q(`hadith`);let n=document.getElementById(`hadith-search-input`);n&&($(n),n.setSelectionRange(t,t))}}else t.id===`mushaf-progress-range`&&H&&dc>0&&(H.currentTime=Math.min(dc,Math.max(0,Number(t.value||0))))}}),document.addEventListener(`change`,e=>{let t=e.target;if(t){if(t.id===`settings-note-kind`||t.id===`modal-note-kind`)F.draftNoteKind=t.value;else if(t.id===`settings-bd-day`||t.id===`modal-bd-day`)F.draftBdDay=Number(t.value||1);else if(t.id===`settings-bd-month`||t.id===`modal-bd-month`)F.draftBdMonth=Number(t.value||1);else if(t.id===`location-country-select`){let e=D(t.value||`PS`),n=e.cities[0];F.draftCountryCode=e.code,n?(F.locationStatusText=`اختر مدينة من قائمة مدن ${e.name} الآن.`,rd({countryCode:e.code,countryName:e.name,cityId:n.id,cityName:n.name,lat:n.lat,lon:n.lon,timeZone:n.timeZone||e.timeZone,method:e.method,gl:e.gl,ceid:e.ceid,source:`catalog`},!1)):F.modalType===`settings`&&Q(`settings`),requestAnimationFrame(()=>{let e=document.getElementById(`location-city-select`);e&&$(e)})}else if(t.id===`location-city-select`){let e=D(F.draftCountryCode||q().countryCode||`PS`),n=e.cities.find(e=>e.id===t.value)||e.cities[0];n&&(F.locationStatusText=`تم ربط ${n.name} (${e.name}) بالصلاة والوقت والطقس والأخبار والمناسبات.`,rd({countryCode:e.code,countryName:e.name,cityId:n.id,cityName:n.name,lat:n.lat,lon:n.lon,timeZone:n.timeZone||e.timeZone,method:e.method,gl:e.gl,ceid:e.ceid,source:`catalog`}))}else if(t.id===`onboarding-country-select`)F.draftCountryCode=D(t.value||`PS`).code,Q(`onboarding`),requestAnimationFrame(()=>{let e=document.getElementById(`onboarding-city-select`);e&&$(e)});else if(t.id===`onboarding-city-select`){let e=D(F.draftCountryCode||q().countryCode||`PS`),n=e.cities.find(e=>e.id===t.value)||e.cities[0];n&&rd({countryCode:e.code,countryName:e.name,cityId:n.id,cityName:n.name,lat:n.lat,lon:n.lon,timeZone:n.timeZone||e.timeZone,method:e.method,gl:e.gl,ceid:e.ceid,source:`catalog`},!1)}else if(t.id===`custom-theme-color-picker`)F.themeColorMode=`custom`,F.customColorHex=t.value,dd(),U();else if(t.id===`dock-glow-color-picker`)F.dockGlowColorMode=`custom`,F.dockGlowColorHex=t.value,G(),U();else if(t.classList.contains(`info-slot-select`)){let e=Number(t.dataset.slotIdx??-1),n=Array.isArray(F.compactBarSlots)?[...F.compactBarSlots]:structuredClone(co);e>=0&&e<n.length&&so.includes(t.value)&&(n[e]={...n[e],type:t.value},F.compactBarSlots=n,of(),U(),F.modalType===`settings`&&Q(`settings`))}else t.id===`forex-base-select`?(F.draftForexBase=t.value,U()):t.id===`forex-quote-select`?(F.draftForexQuote=t.value,U()):t.id===`custom-app-icon-select`?F.draftCustomAppIcon=t.value:t.id===`custom-app-color-select`?F.draftCustomAppColor=t.value:t.id===`mushaf-reciter-select`&&(F.mushafReciterId=t.value||C[0].id,U(),lc?fh(Number(F.activeSurahNum||1),F.mushafReciterId):F.modalType===`mushaf`&&Q(`mushaf`))}}),document.addEventListener(`click`,e=>{let t=e.target;if(!t||c_&&(c_=!1,t.closest(`.app-card, .apps-drawer-item`)))return;let n=t.closest(`#adhan-banner [data-modal-action]`);if(n){e.stopPropagation(),gg(n);return}if(F.screensaver){ag(!1);return}let r=t.closest(`.card-dot[data-tab-idx]`);if(r){e.stopPropagation(),Y(Number(r.dataset.tabIdx||0));return}let i=t.closest(`[data-action], [data-tool-action], [data-modal-action]`);i?($(i),gg(i)):(F.toolsOpen&&!F.toolsPinnedOpen&&!t.closest(`#tools-inline-bar`)&&!t.closest(`#btn-tools`)&&(F.toolsOpen=!1,hh(!1)),F.modalType&&t.classList.contains(`modal-veil`)&&ig())});let n=()=>{gp()};document.addEventListener(`pointerdown`,n,{capture:!0,passive:!0}),document.addEventListener(`keydown`,n,{capture:!0,passive:!0}),document.addEventListener(`visibilitychange`,()=>{document.hidden||(J(),ah())})}async function g1(e){if(!F.locationSearching){F.locationSearching=!0,F.locationSearchDone=!1,F.modalType===`settings`&&Q(`settings`);try{F.locationSearchResults=await pr(e),F.locationSearchDone=!0}catch{F.locationSearchResults=[],F.locationSearchDone=!0}finally{F.locationSearching=!1,F.modalType===`settings`&&Q(`settings`)}}}var _1={device:{method:`openDeviceSettings`,label:`إعدادات الجهاز`},home:{method:`openHomeSettings`,label:`إعدادات الواجهة الأساسية`},dream:{method:`openDreamSettings`,label:`إعدادات شاشة التوقف`},accessibility:{method:`openAccessibilitySettings`,label:`إعدادات تسهيلات الوصول`},location:{method:`openLocationSettings`,label:`إعدادات الموقع في النظام`},appInfo:{method:`openOwnAppInfo`,label:`معلومات التطبيق (الأذونات)`},display:{method:`openDisplaySettings`,label:`إعدادات الشاشة والعرض`},sound:{method:`openSoundSettings`,label:`إعدادات الصوت`},network:{method:`openNetworkSettings`,label:`إعدادات الشبكة`}};function e0(e){if(e===!0)return`ok`;if(e===!1||e==null)return`failed`;let t=String(e);return t===`ok`||t===`already`||t===`fallback`||t===`failed`?t:`ok`}function t0(e){let t=_1[e]||_1.device,n=window.AndroidTV,r=`failed`;if(n&&typeof n[t.method]==`function`)try{r=e0(n[t.method]())}catch{r=`failed`}return Z(r===`ok`?`تم فتح ${t.label}`:r===`already`?`هذا التطبيق هو الواجهة الأساسية بالفعل.`:r===`fallback`?`تعذّر فتح ${t.label} مباشرة — فُتحت إعدادات التلفاز، اخترها من هناك يدوياً.`:`تعذّر فتح ${t.label} على هذا الجهاز — افتح إعدادات التلفاز من الريموت.`),r}var n0=[`device`,`modes`,`location`,`appearance`,`topbar`,`card`,`modals`,`dock`,`infobar`,`ticker`,`fonts`,`radioWorship`,`notifications`,`screensaver`,`setup`,`backup`];function r0(e){let t=n0.indexOf(e);t>=0&&(F.settingsSectionIdx=t),F.settingsView=`detail`,F.settingsGroupIdx=null,F.settingsGroupSec=null,Q(`settings`)}function i0(e,t){e?(F.locationStatusText=`تم منح إذن الموقع — جاري قراءة الإحداثيات...`,F.modalType===`settings`&&Q(`settings`),a0()):(F.locationDetecting=!1,F.locationStatusText=t?`رفض النظام إذن الموقع نهائياً — تم فتح صفحة معلومات التطبيق: الأذونات ← الموقع ← السماح.`:`تم رفض إذن الموقع — أعد المحاولة أو فعّله من معلومات التطبيق ← الأذونات ← الموقع.`,F.modalType===`settings`&&Q(`settings`),Z(F.locationStatusText),t&&t0(`appInfo`))}function a0(){navigator.geolocation?navigator.geolocation.getCurrentPosition(async e=>{try{let t=Number(e.coords.latitude),n=Number(e.coords.longitude),r=Number(e.coords.accuracy||0),i=await mr(t,n);F.locationDetecting=!1,F.locationStatusText=`تم تحديد الموقع بدقة (${i.cityName}، ${i.countryName})${r?` — دقة الإحداثيات ±${Math.round(r)} متر`:``}.`,rd({...i,accuracyMeters:r>0?r:null,source:`gps`})}catch{F.locationDetecting=!1,F.locationStatusText=`تم التقاط الإحداثيات لكن تعذّر مطابقة اسم المدينة عبر الشبكة.`,F.modalType===`settings`&&Q(`settings`)}},e=>{F.locationDetecting=!1,F.locationStatusText=e.code===1?`النظام رفض إذن الموقع — افتح معلومات التطبيق ← الأذونات ← الموقع ← السماح، أو استخدم البحث اليدوي.`:e.code===3?`انتهت مهلة تحديد الموقع — تأكد من تفعيل خدمات الموقع في النظام أو استخدم البحث اليدوي.`:`جهاز التلفاز لا يوفّر مصدر تحديد موقع (لا GPS ولا شبكة) — اختر الدولة والمدينة أو ابحث يدوياً، ويمكنك فتح خدمات الموقع من النظام.`,F.modalType===`settings`&&Q(`settings`),Z(F.locationStatusText),e.code===1&&t0(`appInfo`)},{enableHighAccuracy:!0,timeout:15e3,maximumAge:0}):(F.locationDetecting=!1,F.locationStatusText=`هذا الجهاز لا يدعم خدمة تحديد الموقع — استخدم القوائم أو البحث اليدوي.`,F.modalType===`settings`&&Q(`settings`),Z(F.locationStatusText))}function o0(){if(F.locationDetecting)return;F.locationDetecting=!0,F.locationStatusText=`جاري طلب إذن الموقع من النظام...`,F.modalType===`settings`&&Q(`settings`);let e=window.AndroidTV;if(e&&typeof e.requestLocationPermission==`function`){let t=`failed`;try{t=String(e.requestLocationPermission())}catch{t=`failed`}if(t===`granted`){a0();return}if(t===`requested`){F.locationStatusText=`بانتظار موافقة النظام على إذن الموقع... إن لم تظهر نافذة الإذن فسيفتح التطبيق صفحة الأذونات تلقائياً.`,F.modalType===`settings`&&Q(`settings`),Z(`بانتظار موافقة النظام على إذن الموقع...`);return}F.locationDetecting=!1,F.locationStatusText=`تعذّر طلب إذن الموقع من النظام — تم فتح معلومات التطبيق لتفعيل إذن الموقع يدوياً.`,F.modalType===`settings`&&Q(`settings`),Z(F.locationStatusText),t0(`appInfo`)}else a0()}async function s0(e,t=!1){let n=q(),r=F.selectedNewsSources?.[e]||uo[e];try{let i=await ar(e,r,n,t);i.length>0&&(K.sourceNews[e]=i,W()[F.activeTabIdx]===e&&Y(F.activeTabIdx,!1),F.modalType===e&&Q(e))}catch{}}async function c0(e){let t=e&&typeof e==`object`?e:typeof e==`string`?hc(e):q(),n=ed(t),[r,i,a,o]=await Promise.allSettled([an(t),on(t,F.prayerMethod||`auto`,0),on(t,F.prayerMethod||`auto`,1),on(t,F.prayerMethod||`auto`,2)]),s=!1;if(!K.locationCache[n]){let e=K.cities[t.cityId]||K.cities.jericho;K.locationCache[n]=structuredClone(e)}let c=K.locationCache[n];if(c.id=t.cityId,c.name=t.cityName,r.status===`fulfilled`&&(c.weather=r.value,r.value.resolvedTimeZone&&(!F.location.timeZone||F.location.timeZone===`auto`)&&n===ed(q())&&(F.location.timeZone=r.value.resolvedTimeZone,U()),s=!0),i.status===`fulfilled`){c.prayers=i.value.prayers,od(c);let e=[];for(let[t,n]of[i,a,o].entries())n.status===`fulfilled`&&e.push({offset:t,label:n.value.hijriFormatted||(t===0?`اليوم`:`+${t} يوم`),prayers:n.value.prayers});e.length&&(c.prayerDays=e);try{_u(c.prayers)}catch{}if(cc=td(F.location?.timeZone&&F.location.timeZone!==`auto`?F.location.timeZone:t.timeZone&&t.timeZone!==`auto`?t.timeZone:`Asia/Hebron`).ymd,i.value.hijriFormatted)K.hijriDate=i.value.hijriFormatted;else{let e=window.AdhanTV;try{let t=e&&typeof e.getHijriDate==`function`?e.getHijriDate():``;t&&(K.hijriDate=t)}catch{}}i.value.metaTimezone&&(!F.location.timeZone||F.location.timeZone===`auto`)&&n===ed(q())&&(F.location.timeZone=i.value.metaTimezone,U()),s=!0}s&&n===ed(q())?(sf(),J(),Y(F.activeTabIdx,!1),(F.modalType===`prayer`||F.modalType===`weather`||F.modalType===`settings`)&&Q(F.modalType),s0(`localNews`)):n===ed(q())&&(sf(),J())}async function l0(){try{let e=await cn(F.forexItems);Array.isArray(e)&&e.length>0&&(K.markets=e,ip(),F.modalType===`settings`&&Q(`settings`))}catch{}}async function u0(e=!1){let[t,n,r,i]=await Promise.allSettled([cn(F.forexItems),ln(),un(),ir(e)]);if(s0(`worldNews`,e),s0(`localNews`,e),s0(`techNews`,e),t.status===`fulfilled`&&t.value.length>0&&(K.markets=t.value,ip()),n.status===`fulfilled`){let{standings:e,matches:t}=n.value;e.laliga&&(K.leagues.laliga.standings=e.laliga),e.epl&&(K.leagues.epl.standings=e.epl),t&&t.length>0&&(K.matches=t,J());let r=W()[F.activeTabIdx];(r===`standings`||r===`matches`)&&Y(F.activeTabIdx,!1)}if(r.status===`fulfilled`){let e=r.value;if(e.verse||e.hadith){let t=_[0];K.sacredItems.unshift({verse:e.verse||t.verse,surah:e.surah||t.surah,tafsir:e.tafsir||t.tafsir,hadith:e.hadith||t.hadith,hadithSource:e.hadithSource||t.hadithSource,hadithSharh:e.hadithSharh||t.hadithSharh}),F.sacredIdx=0,W()[F.activeTabIdx]===`sacred`&&Y(F.activeTabIdx,!1)}}if(i.status===`fulfilled`){let e=i.value,t=!1;for(let n of K.newsCategories)e[n.id]&&e[n.id].length>0&&(n.items=e[n.id],t=!0);if(t){let e=K.newsCategories.flatMap(e=>e.items.slice(0,2).map(e=>e.headline)).filter(Boolean);e.length>0&&(K.headlines=e,ip()),W()[F.activeTabIdx]===`news`&&Y(F.activeTabIdx,!1)}}}var d0=null;function f0(){if(window.AndroidHome)return;d0&&=(clearTimeout(d0),null);let e=Number(F.screensaverTimeout||0);F.screensaver||F.screensaverEnabled===!1||e<=0||(d0=setTimeout(()=>{try{!F.screensaver&&F.screensaverEnabled!==!1&&ag(!0)}catch{}},e*60*1e3))}function p0(e){return String(e||``).toLowerCase().replace(/[\u064B-\u065F\u0670\u06D6-\u06ED]/g,``).replace(/[أإآٱ]/g,`ا`).replace(/ى/g,`ي`).replace(/ؤ/g,`و`).replace(/ئ/g,`ي`).replace(/ة/g,`ه`).replace(/[٠-٩]/g,e=>String(`٠١٢٣٤٥٦٧٨٩`.indexOf(e))).replace(/\s+/g,` `).trim()}var m0=null;function h0(){if(F.screensaver)return;m0=I,F.searchOpen=!0,F.searchQuery=``,F.searchIndex=0;let e=document.getElementById(`search-overlay`),t=document.getElementById(`search-input`);e&&(e.hidden=!1),t&&(t.value=``,t.focus()),ev()}function g0(){let e=document.getElementById(`search-overlay`);if(e&&(e.hidden=!0),F.searchOpen=!1,F.searchQuery=``,m0&&m0.isConnected)$(m0);else{let e=rg();e&&$(e)}m0=null}function _0(){let e=p0(F.searchQuery||``),t=[];try{for(let e of nl())t.push({id:`app:`+e.id,kind:`app`,label:e.name||e.badgeText||e.id,sub:e.category||`تطبيق`,hay:p0((e.name||``)+` `+(e.badgeText||``)+` `+(e.category||``)),action:()=>{ol(e.id),Z(`جاري تشغيل تطبيق ${e.name||e.id}...`)}})}catch{}try{for(let e of ap())t.push({id:`radio:`+e.id,kind:`radio`,label:e.name||e.id,sub:e.city||`إذاعة`,hay:p0((e.name||``)+` `+(e.city||``)),action:()=>{sh(e.id),Z(`جاري تشغيل ${e.name||e.id}`)}})}catch{}try{let e=Array.isArray(F.notesTasks)?F.notesTasks:[];for(let n of e)t.push({id:`task:`+(n.id||n.text),kind:`task`,label:n.text||`مهمة`,sub:`مهمة`,hay:p0(n.text||``),action:()=>{r0(`notes`)}})}catch{}try{let e=Array.isArray(F.forexItems)?F.forexItems:[];for(let n of e)t.push({id:`market:`+n.id,kind:`market`,label:n.name||n.id,sub:`سوق`,hay:p0(n.name||``),action:()=>{r0(`ticker`)}})}catch{}try{for(let[e,n]of Object.entries(ci))t.push({id:`sec:`+e,kind:`section`,label:n,sub:`إعدادات`,hay:p0(n),action:()=>{r0(e)}})}catch{}return e?t.filter(t=>t.hay.includes(e)).slice(0,18):t.slice(0,12)}function ev(){let e=document.getElementById(`search-input`),t=document.getElementById(`search-results`),n=document.getElementById(`search-empty`);e&&(F.searchQuery=e.value);let r=_0();if(t){t.innerHTML=r.map((e,t)=>`<button type="button" class="search-result focusable ${t===F.searchIndex?`is-focused`:``}" data-search-idx="${t}" data-zone="search">${P(e.label)}<span class="search-result-sub">${P(e.sub)}</span></button>`).join(``);let e=Array.from(t.querySelectorAll(`.search-result`));e[F.searchIndex]&&$(e[F.searchIndex])}n&&(n.hidden=r.length>0)}function tv(e){let t=_0()[e];if(t){g0();try{t.action()}catch{}}}function nv(e){let t=document.getElementById(`search-input`),n=document.getElementById(`search-results`),r=n?Array.from(n.querySelectorAll(`.search-result`)):[];if(_g(e))e.preventDefault(),g0();else if(e.key===`ArrowDown`)e.preventDefault(),document.activeElement===t?(F.searchIndex=0,r[0]&&$(r[0])):(F.searchIndex=Math.min(r.length-1,F.searchIndex+1),r[F.searchIndex]&&$(r[F.searchIndex]));else if(e.key===`ArrowUp`)e.preventDefault(),F.searchIndex>0?(--F.searchIndex,r[F.searchIndex]&&$(r[F.searchIndex])):t&&t.focus();else if(e.key===`Enter`){if(e.preventDefault(),document.activeElement&&document.activeElement.classList&&document.activeElement.classList.contains(`search-result`)){let e=Number(document.activeElement.dataset.searchIdx);tv(Number.isNaN(e)?F.searchIndex:e)}else tv(0)}else e.key&&e.key.length===1&&!e.ctrlKey&&!e.metaKey&&document.activeElement&&document.activeElement!==t&&(e.preventDefault(),t&&(t.focus(),t.value+=e.key,F.searchQuery=t.value,ev()))}setTimeout(()=>{let e=document.getElementById(`search-input`);e&&e.addEventListener(`input`,()=>{F.searchIndex=0,ev()});let t=document.getElementById(`search-overlay`);t&&t.addEventListener(`click`,e=>{e.target===t&&g0()});let n=document.getElementById(`restore-prefs-input`);n&&n.addEventListener(`change`,sv)},0);function rv(e){if(!e)return;let t=Object.assign({},F.appLaunchCounts||{});t[e]=Number(t[e]||0)+1,F.appLaunchCounts=t,F.dockSortByUsage!==!1&&(ff=``,X()),U()}function iv(e){if(F.smartFavoritesEnabled===!1)return[];let t=nl(),n=new Set(t.map(e=>e.id));return Object.entries(F.appLaunchCounts||{}).filter(([e,t])=>n.has(e)&&Number(t)>0).sort((e,t)=>Number(t[1])-Number(e[1])).slice(0,e||6).map(([e])=>e)}function av(){let e=document.getElementById(`smart-favorites`),t=document.getElementById(`smart-favorites-row`);if(!e||!t)return;let n=iv(6);if(n.length===0){e.hidden=!0,t.innerHTML=``,dg();return}let r=nl(),i=new Map(r.map(e=>[e.id,e]));t.innerHTML=n.map(e=>{let t=i.get(e);if(!t)return``;let n=t.iconUrl?`<img class="smart-fav-icon" src="${P(t.iconUrl)}" alt="" loading="lazy" />`:ht(t.iconType);return`<button type="button" class="smart-fav-card focusable" data-zone="favs" data-action="launch-app" data-app-id="${P(t.id)}" data-app-name="${P(t.name||t.id)}">${n}<span class="smart-fav-label">${P(t.badgeText||t.name||t.id)}</span></button>`}).join(``),e.hidden=!1,dg()}function ov(){try{let e=localStorage.getItem(di)||`{}`,t=new Blob([e],{type:`application/json`}),n=URL.createObjectURL(t),r=document.createElement(`a`);r.href=n;let i=new Date;r.download=`wael-tv-backup-${i.getFullYear()}-${String(i.getMonth()+1).padStart(2,`0`)}-${String(i.getDate()).padStart(2,`0`)}.json`,document.body.appendChild(r),r.click(),document.body.removeChild(r),URL.revokeObjectURL(n),Z(`تم تنزيل النسخة الاحتياطية`)}catch{Z(`تعذّر تنزيل النسخة`)}}function sv(e){let t=e.target,n=t.files&&t.files[0];if(!n)return;let r=new FileReader;r.onload=()=>{try{let e=JSON.parse(String(r.result||`{}`));if(!e||typeof e!=`object`||Array.isArray(e))throw Error(`bad`);localStorage.setItem(di,JSON.stringify(e)),Z(`تمت الاستعادة — جارٍ إعادة التحميل`),setTimeout(()=>location.reload(),400)}catch{Z(`ملف غير صالح`)}t.value=``},r.readAsText(n)}function cv(){let e=[],t=(t,n,r)=>e.push({label:t,ok:!!n,detail:r||``}),n=null;try{n=JSON.parse(localStorage.getItem(di)||`{}`),t(`قراءة التفضيلات`,!0,`localStorage OK`)}catch(e){t(`قراءة التفضيلات`,!1,String(e))}t(`تحليل JSON`,n&&typeof n==`object`,n?`صالح`:`غير صالح`),t(`عنصر الساعة`,!!document.getElementById(`digital-clock`),``),t(`شريط المعلومات`,!!document.getElementById(`compact-info-bar`),``),t(`شريط التطبيقات`,!!document.getElementById(`app-dock`),``),t(`شريط البحث`,!!document.getElementById(`btn-search`),``);let r=Array.isArray(F.enabledAppIds)?F.enabledAppIds.length:0;t(`التطبيقات المفضلة`,r>0,`${r} تطبيق`),t(`الأذان مُهيأ`,!!F.selectedAdhanId,F.selectedAdhanId||`—`),t(`الجسر (Android)`,!!window.AndroidTV,window.AndroidTV?`موجود`:`غير موجود (متصفح)`);let i=0;try{i=Math.round((localStorage.getItem(di)||``).length/1024)}catch{}t(`حجم التخزين`,i<4e3,`${i} كيلوبايت`);try{localStorage.setItem(`__sc_test`,`1`),localStorage.removeItem(`__sc_test`),t(`كتابة التخزين`,!0,`OK`)}catch(e){t(`كتابة التخزين`,!1,String(e))}F.selfCheckResults=e,Z(`تم الفحص الداخلي`)}var lv=!1;function uv(){if(lv||F.perfHintShown===!0)return;lv=!0;let e=performance.now(),t=e,n=0,r=()=>{let i=performance.now(),a=i-t;t=i,F.screensaver||document.hidden?n=0:a>40?n+=1:a<25&&(n=Math.max(0,n-1)),n>=10&&!F.modalType&&F.perfHintShown!==!0?(F.perfHintShown=!0,U(),Z(`الجهاز يعمل ببطء. الإعدادات ← الأوضاع ← الوضع الخفيف (يدوي).`)):i-e<3e5&&requestAnimationFrame(r)};requestAnimationFrame(r)}(function(){try{window.AndroidTV&&typeof window.AndroidTV.isRadioPlaying==`function`&&(F.radioPlaying=!!window.AndroidTV.isRadioPlaying(),ds=F.radioPlaying?`يبث الآن`:`متوقف`)}catch{}if(Array.isArray(F.forexItems)&&F.forexItems.length>0&&(K.markets=structuredClone(F.forexItems)),G(),_c()){let e=rl();e.length>0&&(K.deviceApps=e,il(e))}X(),av(),window.addEventListener(`resize`,ug);let e=()=>{try{let e=nl(),t=new Set;for(let n of e)n&&n.iconUrl&&t.add(n.iconUrl),n&&n.banner&&t.add(n.banner);t.forEach(e=>{let t=new Image;t.src=e})}catch{}};typeof requestIdleCallback==`function`?requestIdleCallback(e,{timeout:3e3}):setTimeout(e,1500),ip(),hh(!1),sf(),J(),md(F.wallpaperIdx,!0),fd(),Y(0,!0),h1(),m_();let t=e=>!e||!(e instanceof HTMLElement)?`menu`:e.closest(`#app-dock`)?`apps`:e.closest(`#top-bar`)?`topbar`:`menu`;if(!window.AndroidHome||ho){document.addEventListener(`focusin`,e=>{let n=e.target;n instanceof HTMLElement&&(n.tagName===`BUTTON`||n.classList.contains(`focusable`))&&hp(t(n))}),document.addEventListener(`click`,e=>{let n=e.target instanceof HTMLElement?e.target.closest(`button, .focusable`):null;n&&hp(t(n))},!0);let e=new Set([`ArrowUp`,`ArrowDown`,`ArrowLeft`,`ArrowRight`,`Enter`,`Escape`,`Backspace`]);document.addEventListener(`keydown`,n=>{if(!e.has(n.key))return;let r=document.activeElement;r instanceof HTMLElement&&(r.tagName===`INPUT`||r.tagName===`TEXTAREA`||r.isContentEditable)||hp(t(r))},!0)}if(uv(),(!window.AndroidHome||ho)&&!F.screensaver){let e=rg();e&&$(e)}F.onboardingDone||window.AndroidHome||ho||go||Q(`onboarding`);let n=()=>{c0(q()),u0()};n(),window.setTimeout(n,3e3),window.setTimeout(n,9e3),op(q().countryCode,!1),window.setInterval(J,5e3),window.setInterval(ah,2e3),window.setInterval(rh,3e4),window.setTimeout(rh,8e3),window.setInterval(()=>c0(q()),6e5),window.setInterval(()=>u0(),3e5),window.addEventListener(`pagehide`,()=>{try{U()}catch{}}),document.addEventListener(`visibilitychange`,()=>{if(document.visibilityState===`hidden`)try{U()}catch{}}),ss=performance.now(),requestAnimationFrame(m1);try{let e=new URLSearchParams(window.location.search||``);if(!window.AndroidHome){if(e.get(`dream`)===`1`){document.documentElement.setAttribute(`data-dream`,`1`);try{ag(!0)}catch{}}else if(e.get(`screensaver`)===`1`&&F.screensaverEnabled!==!1)try{ag(!0)}catch{}}let t=e.get(`modal`);if(t)try{Q(t)}catch{}if(e.get(`onboarding`)===`1`)try{F.onboardingStep=0,Q(`onboarding`)}catch{}}catch{}let r=()=>{f0()};window.addEventListener(`keydown`,r,{capture:!0,passive:!0}),document.addEventListener(`pointerdown`,r,{capture:!0,passive:!0}),document.addEventListener(`mousemove`,r,{passive:!0}),f0()})(),window.addEventListener(`storage`,e=>{if(e.key===di&&e.newValue)try{let t=JSON.parse(e.newValue);t&&typeof t==`object`&&(Object.assign(F,t),X())}catch{}}),window.__tvBack=function(){try{return!!e_()}catch{return!1}};try{let e=window.AndroidHome,t={},n={},r=``,i=0,a=(n,r)=>{if(!e||typeof e[r]!=`function`)return;let i=document.getElementById(n);if(!i)return;let a=i.getBoundingClientRect(),o=window.innerWidth||0,s=window.innerHeight||0,c=`${Math.round(a.left)},${Math.round(a.top)},${Math.round(a.width)},${Math.round(a.height)},${o},${s}`;if(t[r]!==c){t[r]=c;try{e[r](JSON.stringify({x:a.left,y:a.top,width:a.width,height:a.height,viewW:o,viewH:s}))}catch{}}},o=(e,t)=>{n[t]||(n[t]=requestAnimationFrame(()=>{n[t]=0,a(e,t)}))},s=(e,t)=>{let n=document.getElementById(e);n&&(typeof ResizeObserver<`u`&&new ResizeObserver(()=>o(e,t)).observe(n),a(e,t))};s(`main-info-card`,`onCardRect`),s(`btn-adhkar`,`onAdhkarRect`),s(`btn-weather`,`onWeatherRect`);let c=()=>{if(!e||typeof e.onBottomChromeHeight!=`function`)return;let t=document.querySelector(`.bottom-chrome`),n=t?Math.round(t.getBoundingClientRect().height):0,i=window.innerHeight||0,a=`${n},${i}`;if(r!==a){r=a;try{e.onBottomChromeHeight(n,i)}catch{}}},l=()=>{i||=requestAnimationFrame(()=>{i=0,c()})},u=document.querySelector(`.bottom-chrome`);u&&typeof ResizeObserver<`u`&&new ResizeObserver(l).observe(u),c(),window.addEventListener(`resize`,()=>{o(`main-info-card`,`onCardRect`),o(`btn-adhkar`,`onAdhkarRect`),o(`btn-weather`,`onWeatherRect`),l()}),window.__tvHasBanner=()=>!!K.adhanBannerVisible,window.__tvDismissBanner=()=>{try{return sm(),K.adhanPlaying&&fm(!1),!0}catch{return!1}};let d=t=>{try{if(!W().length)return;let n=Number(t)||0;Y(F.activeTabIdx+n,!0);let r=W()[F.activeTabIdx]||`prayer`;e&&typeof e.onPanelChanged==`function`&&e.onPanelChanged(r),window.setTimeout(()=>o(`main-info-card`,`onCardRect`),360)}catch{}};window.sauditvStep=d,window.sauditvSetFocused=e=>{let t=e===!0||e===`on`||e===1,n=F.cardFocusGlow!==!1;document.documentElement.classList.toggle(`home-lit`,t&&n);let r=document.getElementById(`main-info-card`);r&&r.classList.toggle(`is-focused`,t),typeof p1==`function`&&p1()},window.setCardHovered=e=>{let t=e===!0||e===`on`||e===1,n=F.cardFocusGlow!==!1,r=document.getElementById(`main-info-card`);document.documentElement.classList.toggle(`card-hovered-lit`,t&&n),r&&r.classList.toggle(`is-hovered`,t&&n)},window.sauditvAdFocused=e=>{let t=e===!0||e===`on`||e===1;document.documentElement.classList.toggle(`adhkar-lit`,t)},window.sauditvWeatherFocused=e=>{let t=e===!0||e===`on`||e===1,n=document.getElementById(`btn-weather`);n&&n.classList.toggle(`is-focused`,t)},window.sauditvHold=e=>{try{typeof og==`function`&&og(!!e)}catch{}},window.sauditvCurrentPanel=()=>{try{return W()[F.activeTabIdx]||`prayer`}catch{return`prayer`}},window.sauditvDetailList=()=>{try{return W().join(`,`)}catch{return`prayer,weather,news,standings,matches,sacred,notes`}},window.__onHomeReserveChanged=()=>{o(`main-info-card`,`onCardRect`),o(`btn-adhkar`,`onAdhkarRect`),o(`btn-weather`,`onWeatherRect`)},window.__onHomeLighting=e=>{let t=e===!0||e===`on`||e===1;window.sauditvSetFocused(t)},window.__onHomeFlip=e=>{d(e===`prev`||e===-1||e===`-1`?-1:1)},window.__onNativePrefsChanged=()=>{try{let e=window.AndroidSettings&&typeof window.AndroidSettings.getPrefs==`function`?window.AndroidSettings.getPrefs():``;e&&localStorage.setItem(di,e);let t=F.wallpaperIdx,n=F.cityId,r=JSON.stringify(F.forexItems||[]),i=gc();if(Object.assign(F,i),window.AndroidHome&&F.screensaver)try{ag(!1)}catch{}G(),dd(),F.wallpaperIdx!==t&&md(F.wallpaperIdx,!0),fd(),F.cityId!==n&&c0(q()),JSON.stringify(F.forexItems||[])!==r&&(K.markets=structuredClone(F.forexItems||S),l0()),sf(),J(),of(),ip(),Y(F.activeTabIdx,!0),typeof p1==`function`&&p1(),window.setTimeout(()=>{l(),o(`main-info-card`,`onCardRect`),o(`btn-adhkar`,`onAdhkarRect`),o(`btn-weather`,`onWeatherRect`)},60)}catch{}}}catch{}