import{A as e,C as t,D as n,F as r,H as i,K as a,L as o,M as s,P as c,S as l,U as u,_ as d,b as f,c as p,g as m,h,i as g,k as _,l as v,m as y,p as b,t as x,v as S,y as C,z as w}from"./data-catalog-DhUBFK0g.js";import{a as T,i as E,n as D,o as ee,r as O,s as te,t as k}from"./index-DBCFC82t.js";var A=new Map;function ne(e,t){if(!t)return``;let n=A.get(e);if(n&&n.source===t)return n.url;let r=t;try{let e=t.indexOf(`,`),i=e>=0?t.slice(e+1):``;if(e>=0&&i){let e=atob(i),a=new Uint8Array(e.length);for(let t=0;t<e.length;t+=1)a[t]=e.charCodeAt(t);let o=/^data:([^;,]+)/.exec(t),s=new Blob([a],{type:o?o[1]:`image/png`}),c=URL.createObjectURL(s);n&&String(n.url).startsWith(`blob:`)&&URL.revokeObjectURL(n.url),r=c}}catch{r=t}return A.set(e,{source:t,url:r}),r}function j(e){return String(e||``).replace(/&/g,`&amp;`).replace(/</g,`&lt;`).replace(/>/g,`&gt;`).replace(/"/g,`&quot;`)}function M(e){let t=`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">`;switch(e){case`play`:return`${t}<circle cx="12" cy="12" r="9"></circle><path d="M10 8.5 16 12l-6 3.5z" fill="currentColor" stroke="none"></path></svg>`;case`star`:return`${t}<path d="m12 3 2.7 5.6 6.1.9-4.4 4.3 1 6.1-5.4-2.9-5.4 2.9 1-6.1L3.2 9.5l6.1-.9L12 3Z"></path></svg>`;case`move`:return`${t}<path d="M12 3v18M3 12h18M12 3l-3 3M12 3l3 3M12 21l-3-3M12 21l3-3M3 12l3-3M3 12l3 3M21 12l-3-3M21 12l-3 3"></path></svg>`;case`info`:return`${t}<circle cx="12" cy="12" r="9"></circle><path d="M12 11v5"></path><circle cx="12" cy="7.6" r="1" fill="currentColor" stroke="none"></circle></svg>`;case`trash`:return`${t}<path d="M4 7h16M9 7V5h6v2M6 7l1 13h10l1-13M10 11v5M14 11v5"></path></svg>`;case`sort`:return`${t}<path d="M4 6h16M4 12h11M4 18h7"></path></svg>`;case`reset`:return`${t}<path d="M3 4v6h6"></path><path d="M3.5 13a9 9 0 1 0 2.6-7.4L3 10"></path></svg>`;case`arrowRight`:return`${t}<path d="M5 12h14M13 6l6 6-6 6"></path></svg>`;case`arrowLeft`:return`${t}<path d="M19 12H5M11 6l-6 6 6 6"></path></svg>`;case`eye`:return`${t}<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z"></path><circle cx="12" cy="12" r="3"></circle></svg>`;default:return t}}function N(e){return j(e).replace(/[﴿﴾]/g,e=>`<span class="quran-bracket">${e}</span>`)}function re(e,t){let n=a(e,t),r=(n.form||[`W`,`W`,`W`,`W`,`W`]).map(e=>{let t=e.toLowerCase();return`<span class="form-pill ${t}" title="${e===`W`?`فوز`:e===`D`?`تعادل`:`خسارة`}">${t===`w`?`ف`:t===`d`?`ت`:`خ`}</span>`}).join(``);return`
    <div class="team-spotlight-card">
      <div class="team-spotlight-header">
        <div style="display:flex;align-items:center;gap:12px;">
          <div class="team-spotlight-emblem-wrap" style="border-color:${n.primaryColor||`var(--accent-color)`};">
            <span>${n.emblem||`⚽`}</span>
          </div>
          <div>
            <div class="team-spotlight-title">${j(n.name)}</div>
            <div class="team-spotlight-meta">${j(n.fullName||n.name)} · ${j(n.league||``)}</div>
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
          <span class="team-stat-value">${j(n.stadium||`—`)}</span>
        </div>
        <div class="team-stat-chip">
          <span class="team-stat-label">المدير الفني</span>
          <span class="team-stat-value">${j(n.coach||`—`)}</span>
        </div>
        <div class="team-stat-chip">
          <span class="team-stat-label">قائد الفريق</span>
          <span class="team-stat-value">${j(n.captain||`—`)}</span>
        </div>
        <div class="team-stat-chip">
          <span class="team-stat-label">الترتيب والنقاط</span>
          <span class="team-stat-value">${j(n.standing||`متصدر الدوري`)}</span>
        </div>
        <div class="team-stat-chip" style="grid-column:1/-1;">
          <span class="team-stat-label">أبرز الألقاب والبطولات</span>
          <span class="team-stat-value">${j(n.honors||`—`)}</span>
        </div>
      </div>
      ${n.upcomingFixture?`
        <div class="team-upcoming-fixture">
          <div>
            <span style="font-weight:700;color:var(--accent-color);">المباراة القادمة: </span>
            <span>${j(n.name)} ضد ${j(n.upcomingFixture.opponent)}</span>
            <span style="font-size:11.5px;color:var(--text-muted);margin-right:6px;">(${j(n.upcomingFixture.competition)})</span>
          </div>
          <div style="font-size:12px;color:var(--text-secondary);">
            <span>${j(n.upcomingFixture.date)} ${j(n.upcomingFixture.time)}</span>
            <span style="margin:0 4px;">·</span>
            <span>${j(n.upcomingFixture.channel)}</span>
          </div>
        </div>
      `:``}
    </div>
  `}function ie(e){let t=Math.max(0,Math.floor(Number(e)||0)),n=Math.floor(t/3600),r=Math.floor(t%3600/60),i=t%60;return n>0?`${n}:${String(r).padStart(2,`0`)}:${String(i).padStart(2,`0`)}`:`${String(r).padStart(2,`0`)}:${String(i).padStart(2,`0`)}`}function P(e,t=-1,n=6,r=!0){return`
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
  `}function F(a){let{modalType:A,state:F,cityData:I,nextPrayerInfo:L,tabOrder:R,newsCategories:z,sourceNewsMap:B={},leagues:V,matches:oe,sacredItems:se,hadithList:ce=[],tvApps:H,deviceApps:U=[],surahCache:le={},mushafAudioPlaying:ue=!1,mushafCurrentTime:de=0,mushafDuration:et=0,mushafAudioStatus:tt=`جاهز`,radioStatus:nt=`متوقف`,wallpapers:rt=i,wallpaperLoading:W=!1,activeLocation:it,localTimeLabel:G=``,markets:at=[],allStations:K=o,adhanPlaying:ot=!1,adhanStatus:st=`جاهز`,audioAutoplayUnlocked:ct=!1}=a,lt=v[F.cityId]||v.jericho,q=it||{countryCode:`PS`,countryName:`فلسطين`,cityId:lt.id,cityName:I?.name||lt.name,lat:31.8611,lon:35.4618,timeZone:`Asia/Hebron`,method:3,source:`catalog`},ut=g(q.countryCode||`PS`);if(A===`onboarding`){let e={prayer:`مواقيت اليوم`,weather:`الطقس`,news:`الأخبار`,standings:`ترتيب الدوري`,matches:`مباريات فرقك`,sacred:`آية اليوم / حديث اليوم`,notes:`المذكرة والمهام`,birthdays:`المناسبات والذكريات`,islamicEvents:`المناسبات الدينية`,nationalEvents:`المناسبات الوطنية`,globalEvents:`المناسبات العالمية`,worldNews:`الأخبار العالمية`,localNews:`الأخبار المحلية`,techNews:`الأخبار التقنية`},r=Math.max(0,Math.min(5,Number(F.onboardingStep||0))),i=[`مرحباً بك في مِحور TV`,`حدّد موقعك`,`اختر فريقك المفضل`,`اختر مصادر الأخبار`,`اختر التبويبات الظاهرة`,`جاهز للانطلاق`],a=[`ست خطوات سريعة فقط لتجهيز واجهتك: موقعك، فريقك، مصادر أخبارك، والتبويبات التي تهمّك. كل خطوة اختيارية ويمكن تخطيها الآن أو تعديلها لاحقاً من الإعدادات.`,`الموقع يضبط مواقيت الصلاة والوقت والتاريخ والطقس والأخبار المحلية والمناسبات الوطنية تلقائياً.`,`يُستخدم فريقك المفضل لترتيب تبويبي الدوري والمباريات وإبراز مبارياته أولاً.`,`اختر مصادر الأخبار التي تريد متابعتها في تبويبات الأخبار العالمية والمحلية والتقنية.`,`حدّد التبويبات التي تظهر في بطاقة المعلومات الرئيسية — ويمكنك إعادة ترتيبها لاحقاً.`,`راجع ملخّص إعداداتك، ثم ابدأ الاستخدام أو عدّل أي خطوة من الإعدادات في أي وقت.`],o=Array.isArray(F.enabledTabs)?F.enabledTabs:Object.keys(e),c=F.selectedNewsSources||{},l=F.draftCountryCode||q.countryCode||`PS`,u=g(l),d=x.map(e=>`<option value="${e.code}" ${e.code===l?`selected`:``}>${j(e.name)}</option>`).join(``),f=u.cities.map(e=>`<option value="${e.id}" ${e.id===q.cityId?`selected`:``}>${j(e.name)}</option>`).join(``),p=n[q.countryCode]||n.PS,m=Array.from(new Set([p.national.name,...p.clubs,...t])).slice(0,18),h=(e,t)=>{let n=s[e]||[],r=Array.isArray(c[e])?c[e]:[];return`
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
                  ${r.includes(t.id)?`✓ `:``}${t.id===`city_local`?`أخبار ${j(q.cityName)}`:j(t.name)}
                </button>
              `).join(``)}
          </div>
        </div>
      `},_=(Array.isArray(c.worldNews)?c.worldNews.length:0)+(Array.isArray(c.localNews)?c.localNews.length:0)+(Array.isArray(c.techNews)?c.techNews.length:0),v=``;return v=r===0?`
        <div class="onboarding-choice-grid">
          <div class="onboarding-choice">📍 موقعك ومدينتك</div>
          <div class="onboarding-choice">⚽ فريقك المفضل</div>
          <div class="onboarding-choice">📰 مصادر الأخبار</div>
          <div class="onboarding-choice">🗂️ التبويبات الظاهرة</div>
        </div>
        <div class="onboarding-hint">
          يمكنك الضغط على «لاحقاً» لإكمال الإعداد من قائمة الإعدادات لاحقاً، أو «البدء بالإعدادات الافتراضية» للانتقال مباشرة إلى الشاشة الرئيسية.
        </div>
      `:r===1?`
        <div class="settings-group-block">
          <div class="settings-group-title">اختر الدولة ثم المدينة</div>
          <div class="settings-location-grid">
            <label class="settings-location-field">
              <span class="settings-location-field-label">الدولة</span>
              <select id="onboarding-country-select" class="settings-select-input focusable">${d}</select>
            </label>
            <label class="settings-location-field">
              <span class="settings-location-field-label">المدينة (${u.cities.length} مدينة)</span>
              <select id="onboarding-city-select" class="settings-select-input focusable">${f}</select>
            </label>
          </div>
          <div class="settings-counter-pill">الموقع الحالي: ${j(q.cityName)} · ${j(q.countryName)}</div>
          <div class="modal-tabs-strip">
            <button type="button" class="modal-tab-btn focusable" data-modal-action="detect-device-location">
              📡 طلب إذن الموقع وتحديد موقعي (اختياري)
            </button>
          </div>
          <div class="onboarding-hint">هذا الإذن اختياري — يمكنك تخطي هذه الخطوة وضبط الموقع يدوياً.</div>
        </div>
      `:r===2?`
        <div class="settings-group-block">
          <div class="settings-group-title">اختر فريقك المفضل</div>
          <div class="onboarding-choice-grid">
            ${m.map(e=>`
                <button
                  type="button"
                  class="onboarding-choice focusable ${F.favoriteTeam===e?`is-active`:``}"
                  data-modal-action="onboarding-team"
                  data-team="${j(e)}"
                >
                  ${F.favoriteTeam===e?`✓ `:``}${j(e)}
                </button>
              `).join(``)}
          </div>
          <div class="onboarding-hint">المختار حالياً: ${j(F.favoriteTeam||`ريال مدريد`)}</div>
        </div>
      `:r===3?`
        <div class="settings-group-block">
          ${h(`worldNews`,`مصادر الأخبار العالمية`)}
          ${h(`localNews`,`مصادر الأخبار المحلية (${j(q.cityName)})`)}
          ${h(`techNews`,`مصادر الأخبار التقنية`)}
          <div class="onboarding-hint">المختار: ${_} مصدر · يجب إبقاء مصدر واحد على الأقل لكل تبويب.</div>
        </div>
      `:r===4?`
        <div class="settings-group-block">
          <div class="settings-group-title">التبويبات التي تظهر في البطاقة (${o.length} من ${Object.keys(e).length})</div>
          <div class="onboarding-choice-grid">
            ${Object.keys(e).map(t=>`
                <button
                  type="button"
                  class="onboarding-choice focusable ${o.includes(t)?`is-active`:``}"
                  data-modal-action="onboarding-toggle-tab"
                  data-tab-key="${t}"
                >
                  ${o.includes(t)?`✓ `:`○ `}${e[t]}
                </button>
              `).join(``)}
          </div>
          <div class="onboarding-hint">يمكنك إعادة ترتيب التبويبات لاحقاً من قسم «البطاقة والتبويبات».</div>
        </div>
      `:`
        <div class="settings-reorder-list">
          ${[{label:`📍 الموقع`,value:`${q.cityName} · ${q.countryName}`},{label:`⚽ الفريق المفضل`,value:F.favoriteTeam||`ريال مدريد`},{label:`📰 مصادر الأخبار`,value:`${_} مصدر مختار`},{label:`🗂️ التبويبات الظاهرة`,value:`${o.length} تبويب`},{label:`🔔 الإشعارات`,value:F.notificationsEnabled===!1?`ملغاة — يمكن تفعيلها من الإعدادات`:`مفعّلة · قبل ${Number(F.notifLeadDays??1)} يوم و ${Number(F.notifLeadHours??0)} ساعة`}].map(e=>`
              <div class="settings-reorder-row">
                <span style="font-size:14px;font-weight:600;">${e.label}</span>
                <span class="settings-counter-pill">${j(e.value)}</span>
              </div>
            `).join(``)}
        </div>
        <div class="onboarding-hint">
          كل هذه الإعدادات قابلة للتعديل من قائمة الإعدادات، ويمكنك إعادة هذا المعالج من زر «✨ معالج الترحيب» أسفل قائمة الإعدادات.
        </div>
      `,`
      <div class="modal-top-bar">
        <div class="modal-title-group">
          <h2 class="modal-title" id="modal-title">الإعداد الترحيبي · الخطوة ${r+1} من 6</h2>
          <div class="onboarding-progress-row" aria-hidden="true">
            ${Array.from({length:6},(e,t)=>`<span class="card-dot ${t===r?`is-active`:``}"></span>`).join(``)}
          </div>
        </div>
        <button type="button" class="modal-close-btn focusable" data-modal-action="close">إغلاق (Esc)</button>
      </div>

      <div class="onboarding-panel">
        <div class="onboarding-head">
          <div class="onboarding-hero-title">${i[r]}</div>
          <div class="onboarding-hero-text">${a[r]}</div>
        </div>
        <div class="onboarding-scroll">${v}</div>
        <div class="onboarding-actions">
          <div class="onboarding-actions-group">
            <button type="button" class="modal-tab-btn focusable" data-modal-action="onboarding-later">لاحقاً</button>
            <button type="button" class="modal-tab-btn focusable" data-modal-action="onboarding-defaults">البدء بالإعدادات الافتراضية</button>
          </div>
          <div class="onboarding-actions-group">
            ${r>0?`<button type="button" class="modal-tab-btn focusable" data-modal-action="onboarding-back">◀ السابق</button>`:``}
            ${r>0&&r<5?`<button type="button" class="modal-tab-btn focusable" data-modal-action="onboarding-skip">تخطي هذه الخطوة</button>`:``}
            ${r<5?`<button type="button" class="modal-tab-btn focusable is-active onboarding-primary" data-modal-action="onboarding-next">التالي ▶</button>`:`<button type="button" class="modal-tab-btn focusable is-active onboarding-primary" data-modal-action="onboarding-finish">ابدأ الآن ✓</button>`}
          </div>
        </div>
      </div>
    `}if(A===`weather`){let e=I.weather,t=R.indexOf(`weather`),n=e.hourly.map(e=>`
        <div class="weather-hour-col">
          <span class="weather-hour-time">${e.time}</span>
          ${D(e.icon,`row-icon`)}
          <span class="weather-hour-temp">${e.temp}°</span>
          <span class="weather-hour-rain">${e.rain}%</span>
        </div>
      `).join(``),r=e.fiveDay.map((e,t)=>`
        <tr class="${t===0?`is-accented`:``}">
          <td>${e.day}</td>
          <td><span style="display:inline-flex;align-items:center;gap:8px;">${D(e.icon,`row-icon`)}${e.condition}</span></td>
          <td>${e.high}° / ${e.low}°</td>
          <td>${e.rain}</td>
          <td>${e.sun}</td>
        </tr>
      `).join(``);return`
      ${P(`الطقس · ${q.cityName} (${q.countryName})`,t,R.length)}
      <div class="weather-hero-row">
        <div>
          <div class="weather-hero-temp">${e.currentTemp}°</div>
          <div style="font-size:20px;font-weight:500;margin-top:4px;">${e.condition}</div>
          <div style="font-size:14px;color:var(--text-secondary);margin-top:4px;">
            الإحساس ${e.feelsLike}° · الرطوبة ${e.humidity}% · الرياح ${e.windSpeed} كم/س · التوقيت: ${j(q.timeZone||``)}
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
          <tbody>${r}</tbody>
        </table>
      </div>
    `}if(A===`prayer`){let e=R.indexOf(`prayer`),t=I.prayers.map(e=>{let t=e.id===L.prayer.id,n=t?L.isIqamaPhase?`الإقامة بعد ${L.remainingLabel}`:`القادمة · بعد ${L.remainingLabel}`:e.minutes<L.nowMinutes?`أُقيمت`:`لاحقاً اليوم`;return`
          <tr class="${t?`is-accented`:``}">
            <td>${e.name}</td>
            <td>${e.adhan}</td>
            <td>${e.iqama}</td>
            <td>${n}</td>
          </tr>
        `}).join(``);return`
      ${P(`مواقيت الصلاة · ${q.cityName} (${q.countryName})`,e,R.length)}

      <div class="modal-glass-panel">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;flex-wrap:wrap;gap:8px;">
          <span style="font-size:16px;font-weight:700;color:var(--accent-color);">
            الصلاة القادمة: ${L.prayer.name} (${L.prayer.adhan})
          </span>
          <span style="font-size:14px;color:var(--text-secondary);">
            ${L.countdownSummary}${G?` · الساعة الآن: ${G}`:``}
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
      ${Array.isArray(I.prayerDays)&&I.prayerDays.length>1?I.prayerDays.slice(1).map(e=>`
        <div class="modal-glass-panel" style="margin-top:12px;">
          <div style="font-size:15px;font-weight:700;color:var(--accent-color);margin-bottom:8px;">${j(e.label||``)}</div>
          <div style="display:flex;flex-wrap:wrap;gap:6px 14px;font-size:14px;">
            ${(Array.isArray(e.prayers)?e.prayers:[]).map(e=>`<span>${j(e.name)}: ${j(e.adhan)}</span>`).join(``)}
          </div>
        </div>
      `).join(``):``}
    `}if(A===`worldNews`||A===`localNews`||A===`techNews`){let e=R.indexOf(A),t={worldNews:`الأخبار العالمية`,localNews:`الأخبار المحلية · ${q.cityName} (${q.countryName})`,techNews:`الأخبار التقنية`},n=Array.isArray(B[A])&&B[A].length>0?B[A]:z[0]?.items||[],r=Math.min(n.length-1,Math.max(0,Number(F.newsArticleIdx||0))),i=n[r]||n[0],a=n.map((e,t)=>`
        <button type="button" class="news-list-item focusable ${t===r?`is-selected`:``}" data-modal-action="select-article" data-idx="${t}">
          <span style="font-size:16px;font-weight:700;line-height:1.45;">${j(e.headline)}</span>
          <span style="font-size:13px;color:var(--text-muted);">${j(e.source)} · ${j(e.time)}</span>
        </button>
      `).join(``),o=(i?.bullets||[]).map(e=>`<li>${j(e)}</li>`).join(``);return`
      ${P(t[A],e,R.length)}

      <div class="news-split-layout">
        <div class="news-list-pane">${a}</div>
        <article class="modal-glass-panel news-preview-pane">
          <div style="font-size:13px;color:var(--accent-color);font-weight:500;">
            ${j(i?.source||``)} · ${j(i?.time||``)}
          </div>
          <h3 class="news-preview-headline">${j(i?.headline||``)}</h3>
          <p class="news-preview-summary">${j(i?.summary||``)}</p>
          <ul class="news-preview-bullets">${o}</ul>
        </article>
      </div>
    `}if(A===`notes`){let e=R.indexOf(`notes`),t=Array.isArray(F.notesTasks)?F.notesTasks:[],n=t.length===0?`<div style="font-size:14px;color:var(--text-muted);padding:10px 0;">لا توجد مذكرات أو مهام حالياً. أضف أول مذكرة من الحقل أعلاه.</div>`:t.map(e=>`
              <div class="settings-reorder-row">
                <div style="display:flex;align-items:center;gap:10px;min-width:0;">
                  <span class="settings-mini-btn ${e.done?``:`is-active`}">${j(e.kind||`مهمة`)}</span>
                  <span class="${e.done?`note-done-text`:``}" style="font-size:15px;">${j(e.text)}</span>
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
      ${P(`المذكرة والمهام`,e,R.length)}
      <div class="settings-inline-form">
        <input
          type="text"
          id="modal-note-input"
          class="settings-text-input"
          placeholder="اكتب مذكرة أو مهمة جديدة..."
          value="${j(F.draftNoteText||``)}"
        />
        <select id="modal-note-kind" class="settings-select-input">
          <option value="مهمة" ${F.draftNoteKind===`مذكرة`?``:`selected`}>مهمة</option>
          <option value="مذكرة" ${F.draftNoteKind===`مذكرة`?`selected`:``}>مذكرة</option>
        </select>
        <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="save-new-note" data-form-prefix="modal">
          إضافة وحفظ
        </button>
      </div>
      <div class="modal-glass-panel settings-reorder-list">${n}</div>
    `}if(A===`birthdays`){let e=R.indexOf(`birthdays`),t=E(F.birthdays||[],q.timeZone),n=!!F.editingBdId,r=F.draftBdType===`memorial`?`memorial`:`birthday`,i=Array.from({length:31},(e,t)=>t+1).map(e=>`<option value="${e}" ${Number(F.draftBdDay||1)===e?`selected`:``}>${e}</option>`).join(``),a=O.map((e,t)=>`<option value="${t+1}" ${Number(F.draftBdMonth||1)===t+1?`selected`:``}>${e}</option>`).join(``),o=t.length===0?`<div style="font-size:14px;color:var(--text-muted);padding:10px 0;">لا توجد مناسبات أو ذكريات مسجّلة. أضف أول مناسبة من النموذج أعلاه.</div>`:t.map((e,t)=>{let n=e.type===`memorial`,r=n?`🕯️`:`🎂`,i=n?`ذكرى وفاة ${j(e.name)}`:j(e.name),a=n?e.yearsLabel?`${e.yearsLabel} / ${e.countdownShort}`:e.countdownShort:e.countdownLabel;return`
              <div class="settings-reorder-row">
                <div style="display:flex;align-items:center;gap:12px;min-width:0;">
                  <span style="font-size:16px;">${r}</span>
                  <span style="font-size:15.5px;font-weight:700;color:${n?`#CBD5E1`:t===0?`var(--accent-color)`:`var(--text-primary)`};">
                    ${i}
                  </span>
                  <span style="font-size:13px;color:var(--text-muted);">${e.dateLabel}</span>
                </div>
                <div class="settings-reorder-controls">
                  <span class="settings-mini-btn ${t===0&&!n?`is-active`:``}">${a}</span>
                  <button type="button" class="settings-mini-btn focusable" data-modal-action="edit-birthday" data-bd-id="${e.id}">
                    تعديل
                  </button>
                  <button type="button" class="settings-mini-btn focusable" data-modal-action="delete-birthday" data-bd-id="${e.id}">
                    حذف
                  </button>
                </div>
              </div>
            `}).join(``);return`
      ${P(`أعياد الميلاد وذكريات الرحيل · التذكيرات العائلية`,e,R.length)}
      <div class="settings-inline-form" style="flex-wrap:wrap;">
        <select id="modal-bd-type" class="settings-select-input">
          <option value="birthday" ${r===`birthday`?`selected`:``}>🎂 عيد ميلاد</option>
          <option value="memorial" ${r===`memorial`?`selected`:``}>🕯️ تاريخ وفاة / ذكرى رحيل</option>
        </select>
        <input
          type="text"
          id="modal-bd-name"
          class="settings-text-input"
          placeholder="${r===`memorial`?`اسم الفقيد رحمه الله...`:`الاسم أو المناسبة...`}"
          value="${j(F.draftBdName||``)}"
        />
        <select id="modal-bd-day" class="settings-select-input">${i}</select>
        <select id="modal-bd-month" class="settings-select-input">${a}</select>
        <input
          type="number"
          id="modal-bd-year"
          class="settings-text-input"
          style="max-width:110px;"
          min="1900"
          max="2100"
          placeholder="السنة (اختياري)"
          value="${j(F.draftBdYear||``)}"
        />
        <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="save-new-birthday" data-form-prefix="modal">
          ${n?`حفظ التعديل`:`إضافة مناسبة`}
        </button>
        ${n?`<button type="button" class="modal-tab-btn focusable" data-modal-action="cancel-edit-birthday">إلغاء</button>`:``}
      </div>
      <div class="modal-glass-panel settings-reorder-list">${o}</div>
    `}if(A===`islamicEvents`){let e=R.indexOf(`islamicEvents`),t=ee(q.timeZone).map((e,t)=>`
        <tr class="${t===0?`is-accented`:``}">
          <td>${e.name}</td>
          <td>${e.hijriDateLabel}</td>
          <td>${e.gregDateLabel}</td>
          <td>${e.countdownLabel}</td>
        </tr>
      `).join(``);return`
      ${P(`المناسبات الدينية القادمة · التقويم الهجري`,e,R.length)}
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
    `}if(A===`nationalEvents`){let e=R.indexOf(`nationalEvents`),t=te(q.countryCode,q.countryName,q.timeZone).map((e,t)=>`
        <tr class="${t===0?`is-accented`:``}">
          <td>${j(e.name)}</td>
          <td>${j(e.gregDateLabel)}</td>
          <td>${j(e.countdownLabel)}</td>
        </tr>
      `).join(``);return`
      ${P(`المناسبات الوطنية · ${q.countryName}`,e,R.length)}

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
    `}if(A===`globalEvents`){let e=R.indexOf(`globalEvents`),t=T(q.timeZone).map((e,t)=>`
        <tr class="${t===0?`is-accented`:``}">
          <td>${e.name}</td>
          <td>${e.gregDateLabel}</td>
          <td>${e.countdownLabel}</td>
        </tr>
      `).join(``);return`
      ${P(`المناسبات العالمية القادمة · التقويم الميلادي`,e,R.length)}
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
    `}if(A===`news`){let e=R.indexOf(`news`),t=z[F.newsCategoryIdx]||z[0],n=t.items[F.newsArticleIdx]||t.items[0];z.map((e,t)=>`
        <button type="button" class="modal-tab-btn focusable ${t===F.newsCategoryIdx?`is-active`:``}" data-modal-action="set-news-cat" data-idx="${t}">
          ${e.label}
        </button>
      `).join(``);let r=t.items.map((e,t)=>`
        <button type="button" class="news-list-item focusable ${t===F.newsArticleIdx?`is-selected`:``}" data-modal-action="select-article" data-idx="${t}">
          <span style="font-size:16px;font-weight:700;line-height:1.45;">${e.headline}</span>
          <span style="font-size:13px;color:var(--text-muted);">${e.source} · ${e.time}</span>
        </button>
      `).join(``),i=(n.bullets||[]).map(e=>`<li>${e}</li>`).join(``);return`
      ${P(`الأخبار · ${t.label}`,e,R.length)}

      <div class="news-split-layout">
        <div class="news-list-pane">${r}</div>
        <article class="modal-glass-panel news-preview-pane">
          <div style="font-size:13px;color:var(--accent-color);font-weight:500;">
            ${n.source} · ${n.time} · وقت القراءة: ${n.readTime}
          </div>
          <h3 class="news-preview-headline">${n.headline}</h3>
          <p class="news-preview-summary">${n.summary}</p>
          <ul class="news-preview-bullets">${i}</ul>
        </article>
      </div>
    `}if(A===`standings`){let e=R.indexOf(`standings`),t=V[F.leagueId]||V.laliga,n=t.standings.map(e=>`
          <tr class="${e.team===F.favoriteTeam?`is-accented`:``}">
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
      ${P(t.name,e,R.length)}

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
          <tbody>${n}</tbody>
        </table>
      </div>
    `}if(A===`matches`){let e=R.indexOf(`matches`),t=F.matchesFilterMode||`all`,n=F.favoriteTeam||`ريال مدريد`,r=oe.filter(e=>e.home.includes(n)||e.away.includes(n)||n.includes(e.home)||n.includes(e.away)),i=(t===`fav`?r:oe).map(e=>`
      <div class="modal-glass-panel match-modal-card ${e.home.includes(n)||e.away.includes(n)?`is-accented`:``}">
        <div style="display:flex;justify-content:space-between;font-size:13px;color:var(--text-muted);">
          <span>${e.league}</span>
          <span class="${e.status===`مباشر`?`match-live-tag`:``}">${e.displayTime}</span>
        </div>
        <div class="match-modal-teams">
          <span style="${e.home.includes(n)?`font-weight:800;color:var(--accent-color);`:``}">${e.home}</span>
          <span style="color:var(--accent-color);font-variant-numeric:tabular-nums;">${e.status===`مباشر`||e.status===`انتهت`?e.scoreOrTime:`×`}</span>
          <span style="${e.away.includes(n)?`font-weight:800;color:var(--accent-color);`:``}">${e.away}</span>
        </div>
        <div style="display:flex;justify-content:space-between;font-size:13.5px;color:var(--text-secondary);border-top:1px solid var(--row-divider);padding-top:8px;">
          <span>${e.channel} · ${e.commentator}</span>
          <span>${e.stadium}</span>
        </div>
      </div>
    `).join(``);return`
      ${P(`مباريات فرقك والبطولات الكبرى`,e,R.length)}

      ${re(n,q.countryCode)}
      <div class="matches-modal-grid" style="margin-top:12px;">
        ${i.length>0?i:`<div class="modal-glass-panel" style="grid-column:1/-1;text-align:center;padding:24px;font-size:14px;color:var(--text-secondary);">لا توجد مباريات جارية اليوم لفريق ${j(n)} — تفاصيل اللقاء القادم والقناة الناقلة موضحة في بطاقة الفريق أعلاه.</div>`}
      </div>
    `}if(A===`sacred`){let e=R.indexOf(`sacred`),t=se[F.sacredIdx%se.length];return`
      ${P(`آية اليوم والتفسير · حديث اليوم`,e,R.length)}

      <div class="dual-sacred-grid">
        <section class="modal-glass-panel sacred-modal-card">
          <div class="sacred-modal-title">آية اليوم · ${t.surah}</div>
          <div class="sacred-modal-arabic">${N(t.verse)}</div>
          <div class="sacred-modal-tafsir"><strong style="color:var(--text-primary);">التفسير الميسر:</strong> ${t.tafsir}</div>
        </section>
        <section class="modal-glass-panel sacred-modal-card">
          <div class="sacred-modal-title">حديث اليوم · ${t.hadithSource}</div>
          <div class="sacred-modal-arabic" style="font-size:21px;">${t.hadith}</div>
          <div class="sacred-modal-tafsir"><strong style="color:var(--text-primary);">معنى الحديث:</strong> ${t.hadithSharh}</div>
        </section>
      </div>
    `}if(A===`adhkar`){let e=p.map(e=>{let t=F.adhkarRemaining[e.id]??e.count;return`
        <button type="button" class="adhkar-row-btn focusable" data-modal-action="tap-dhikr" data-dhikr-id="${e.id}">
          <div>
            <div class="adhkar-row-text">${e.text}</div>
            <div style="font-size:13px;color:var(--text-muted);margin-top:4px;">${e.note}</div>
          </div>
          <span class="adhkar-counter-badge">${t>0?`${t} متبقي`:`تم ✓`}</span>
        </button>
      `}).join(``);return`
      ${P(`أذكار الصباح والمساء · اضغط للتسبيح`)}

      <div class="modal-glass-panel adhkar-list">${e}</div>
    `}if(A===`app-options`){let e=Array.isArray(H)?H:[],t=Array.isArray(U)?U:[],n=String(F.appOptionsId||``),r=e.find(e=>e.id===n)||null;if(!r&&n.startsWith(`device:`)){let e=n.slice(7),i=t.find(t=>t.packageName===e);i&&(r={id:n,name:i.name,packageName:e,iconUrl:i.icon||``,category:`تطبيق مثبّت`,bg:`rgba(255, 255, 255, 0.08)`,color:`#f8fafc`})}if(!r)return`
        <h2 class="visually-hidden" id="modal-title">خيارات التطبيق</h2>
        <div class="app-ctx-menu">
          <div class="app-ctx-row" style="cursor:default;">لم يعد هذا التطبيق موجوداً في الشبكة.</div>
        </div>
      `;let i=Array.isArray(F.enabledAppIds)&&F.enabledAppIds.includes(r.id),a=!!r.packageName,o=String(r.id).startsWith(`custom-`),s=!!F.appOptionsMoveOpen,c=j(r.id),l=[`<button type="button" class="app-ctx-row focusable" role="menuitem" ${a?`data-modal-action="launch-device-app" data-package="${j(r.packageName)}" data-device-package="${j(r.packageName)}" data-app-name="${j(r.name)}"`:`data-modal-action="launch-app" data-app-id="${c}" data-app-name="${j(r.name)}"`}><span class="app-ctx-label">فتح</span><span class="app-ctx-icon">${M(`play`)}</span></button>`,`<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="toggle-favorite-app" data-app-id="${c}"><span class="app-ctx-label">${i?`إزالة من المفضلة`:`إضافة إلى المفضلة`}</span><span class="app-ctx-icon">${M(`star`)}</span></button>`];i&&(l.push(`<button type="button" class="app-ctx-row focusable ${s?`is-open`:``}" role="menuitem" data-modal-action="toggle-move-menu"><span class="app-ctx-label">نقل</span><span class="app-ctx-icon">${M(`move`)}</span></button>`),s&&l.push(`<button type="button" class="app-ctx-row app-ctx-sub focusable" role="menuitem" data-modal-action="move-dock-app" data-app-id="${c}" data-dir="prev"><span class="app-ctx-label">تحريك لليمين</span><span class="app-ctx-icon">${M(`arrowRight`)}</span></button>`,`<button type="button" class="app-ctx-row app-ctx-sub focusable" role="menuitem" data-modal-action="move-dock-app" data-app-id="${c}" data-dir="next"><span class="app-ctx-label">تحريك لليسار</span><span class="app-ctx-icon">${M(`arrowLeft`)}</span></button>`));let u=Array.isArray(F.expAppHidden)&&F.expAppHidden.includes(r.id);return l.push(`<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="toggle-hide-app" data-app-id="${c}"><span class="app-ctx-label">${u?`إظهار التطبيق`:`إخفاء التطبيق`}</span><span class="app-ctx-icon">${M(`eye`)}</span></button>`),l.push(`<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="app-info" data-app-id="${c}"><span class="app-ctx-label">معلومات التطبيق</span><span class="app-ctx-icon">${M(`info`)}</span></button>`),(a||o)&&l.push(`<button type="button" class="app-ctx-row is-danger focusable" role="menuitem" data-modal-action="uninstall-app" data-app-id="${c}"><span class="app-ctx-label">إلغاء التثبيت</span><span class="app-ctx-icon">${M(`trash`)}</span></button>`),l.push(`<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="open-dock-order"><span class="app-ctx-label">ترتيب المفضلة...</span><span class="app-ctx-icon">${M(`sort`)}</span></button>`,`<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="reset-favorites"><span class="app-ctx-label">إعادة المفضلة الافتراضية</span><span class="app-ctx-icon">${M(`reset`)}</span></button>`),`
      <h2 class="visually-hidden" id="modal-title">خيارات ${j(r.name)}</h2>
      <div class="app-ctx-menu" role="menu" aria-label="خيارات ${j(r.name)}">
        ${l.join(``)}
      </div>
    `}if(A===`apps`){let e=Array.isArray(U)?U:[],t=Array.isArray(H)?H:[],n=!!(window.AndroidTV&&typeof window.AndroidTV.getInstalledApps==`function`),r=Array.isArray(F.enabledAppIds)?F.enabledAppIds:[],i=`<span class="apps-fav-badge" title="في المفضلة" aria-hidden="true">★</span>`,a=F.experimentalMode===!0,o=new Set(Array.isArray(F.expAppHidden)?F.expAppHidden:[]),s=(a?e.filter(e=>!o.has(`device:${e.packageName}`)&&!o.has(e.packageName)):e).map(e=>{let t=`device:${e.packageName}`,n=r.includes(t),o=e.dominantColor||``,s=ne(e.packageName,e.banner||``),c=ne(`${e.packageName}:icon`,e.icon||``),l=!s,u=!s&&(!a||F.expShowAppNames!==!1),d=a?` apps-drawer-item--exp`:``,f=o||`#1e293b`,p=!!s,m=p?`style="background-image:url('${j(s)}');background-size:cover;background-repeat:no-repeat;background-position:center;background-color:${j(f)};"`:a&&l?`style="background:linear-gradient(135deg, ${j(o||`#38bdf8`)}, rgba(0,0,0,0.55));"`:`style="background:${j(f)};"`;return`
        <button
          type="button"
          class="apps-drawer-item is-device focusable ${n?`is-favorite`:``}${d} ${a&&l?`is-phone-app`:``}"
          ${m}
          data-modal-action="launch-device-app"
          data-device-package="${j(e.packageName)}"
          data-app-id="${j(t)}"
          data-app-name="${j(e.name)}"
        >
          ${n?i:``}
          ${p?``:c?a&&l?`<img class="apps-drawer-icon apps-drawer-icon--center" src="${j(c)}" alt="" loading="lazy" decoding="async" />`:`<img class="apps-drawer-icon apps-drawer-icon--fill" src="${j(c)}" alt="" loading="lazy" decoding="async" />`:`<span class="apps-drawer-icon apps-drawer-icon--fallback">${j((e.name||`?`).charAt(0))}</span>`}
          ${u?`<span class="apps-drawer-name">${j(e.name)}</span>`:``}
        </button>`}).join(``),c=(a?t.filter(e=>!o.has(e.id)):t).map(e=>{let t=r.includes(e.id),n=!a||F.expShowAppNames!==!1;return`
      <button
        type="button"
        class="apps-drawer-item focusable ${t?`is-favorite`:``}${a?` apps-drawer-item--exp`:``}"
        style="background:${e.bg};color:${e.color};"
        data-modal-action="launch-app"
        data-app-id="${j(e.id)}"
        data-app-name="${j(e.name)}"
      >
        ${t?i:``}
        ${e.iconUrl?`<img class="apps-drawer-icon" src="${j(e.iconUrl)}" alt="" loading="lazy" decoding="async" />`:k(e.iconType)}
        ${n?`<span class="apps-drawer-name">${j(e.name)}</span>`:``}
      </button>`}).join(``),l=e.length>0,u=l?e.length:t.length,d=n&&!l?`<div class="apps-empty-state">لا توجد تطبيقات مثبتة — اضغط لإعادة المحاولة</div>`:``;return`
      ${P(l?`التطبيقات المثبّتة (${u})`:`كل التطبيقات (${u})`,-1,6,F.showNavHints!==!1)}
      <div class="modal-glass-panel apps-panel">
        <div class="apps-hint">اضغط OK للتشغيل · اضغط مطولاً على OK لخيارات التطبيق وإلغاء التثبيت</div>
        ${d||`<div class="apps-drawer-grid">${l?s:c}</div>`}
      </div>
    `}if(A===`mushaf`){let t=Number(F.activeSurahNum||1),n=e.find(e=>e.number===t)||e[0],i=_.find(e=>e.number===t),a=le[t]||i||{number:n.number,name:`سورة ${n.name}`,type:`${n.revelation} · ${n.ayahCount} آية`,juz:n.juz,bismillah:n.number!==1&&n.number!==9,ayahs:[]},o=!!F.mushafFullscreen,s=F.mushafSidebarMode===`tafsir`,c=!!F.mushafSearchOpen,l=String(F.mushafSearchQuery||``).trim(),u=Number(F.mushafBookmarkAyah||1),d=Number(F.mushafBookmarkSurah||t),f=e.find(e=>e.number===d)||n,p=l?e.filter(e=>e.name.includes(l)||String(e.number)===l||e.revelation.includes(l)):e,m=F.mushafSelectedAyah!=null&&!Number.isNaN(Number(F.mushafSelectedAyah))?Number(F.mushafSelectedAyah):null,h=m&&Array.isArray(a.ayahs)?a.ayahs.find(e=>e.n===m):null,g=``;g=s?h?`
          <div class="mushaf-single-tafsir-card">
            <div class="mushaf-single-tafsir-header">
              <div style="display:flex;align-items:center;gap:6px;">
                <span class="mushaf-surah-num-badge" style="width:auto;padding:0 8px;border-radius:6px;font-size:12px;">آية ${h.n}</span>
                <span style="font-size:12.5px;color:var(--text-secondary);font-weight:700;">سورة ${j(n.name)}</span>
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
              ${j(h.text)}
            </div>
            <div class="mushaf-single-tafsir-body">
              <div class="mushaf-tafsir-section-title">
                <span>📖</span>
                <span>التفسير الميسر:</span>
              </div>
              <p class="mushaf-single-tafsir-p">
                ${j(h.tafsir||`التفسير الميسر لهذه الآية الكريمة.`)}
              </p>
            </div>
            <div class="mushaf-single-tafsir-nav">
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="mushaf-prev-ayah"
                data-ayah-num="${h.n-1}"
                ${h.n<=1?`disabled`:``}
              >
                ▶ الآية السابقة (${h.n>1?h.n-1:`—`})
              </button>
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="mushaf-next-ayah"
                data-ayah-num="${h.n+1}"
                ${h.n>=(a.ayahs?.length||1)?`disabled`:``}
              >
                الآية التالية (${h.n<(a.ayahs?.length||1)?h.n+1:`—`}) ◀
              </button>
            </div>
          </div>
        `:Array.isArray(a.ayahs)&&a.ayahs.length>0?`
          <div style="padding:4px 8px 10px;font-size:12px;color:var(--text-muted);display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid rgba(255,255,255,0.06);margin-bottom:6px;">
            <span>تفسير سورة ${j(n.name)} كاملة (${a.ayahs.length} آية)</span>
            <span style="font-size:11px;">انقر على أي آية لعزل تفسيرها</span>
          </div>
          ${a.ayahs.map(e=>`
              <button
                type="button"
                class="mushaf-tafsir-item focusable ${u===e.n?`is-active`:``}"
                data-modal-action="mushaf-focus-verse"
                data-ayah-num="${e.n}"
              >
                <span class="mushaf-tafsir-ayah-tag">الآية ${e.n} · الجزء ${e.juz||n.juz}</span>
                <span class="mushaf-tafsir-text">${j(e.tafsir||`التفسير الميسر غير متوفر بدون اتصال لهذه السورة.`)}</span>
              </button>
            `).join(``)}
        `:`<div style="font-size:13.5px;color:var(--text-secondary);padding:12px;">جاري تحميل التفسير الميسر...</div>`:(p.length>0?p:e).map(e=>`
          <button
            type="button"
            class="mushaf-surah-btn focusable ${e.number===t?`is-active`:``}"
            data-modal-action="select-surah"
            data-surah-num="${e.number}"
          >
            <div style="display:flex;align-items:center;gap:10px;min-width:0;">
              <span class="mushaf-surah-num-badge">${e.number}</span>
              <span style="font-size:14.5px;font-weight:700;">سورة ${j(e.name)}</span>
            </div>
            <span style="font-size:11.5px;color:var(--text-muted);">${e.ayahCount} آية</span>
          </button>
        `).join(``);let v=l&&Array.isArray(a.ayahs)?a.ayahs.filter(e=>String(e.text||``).includes(l)):[],y=v.length>0?v:a.ayahs||[],b=y.length>0?y.map(e=>`<span class="mushaf-verse-span focusable ${m===e.n?`is-selected`:``}" tabindex="0" role="button" data-modal-action="mushaf-focus-verse" data-ayah-num="${e.n}" aria-label="الآية ${e.n}"><span class="mushaf-verse-text">${j(e.text)}</span> <button type="button" class="mushaf-ayah-num focusable ${u===e.n?`is-active`:``}" data-modal-action="mushaf-select-ayah" data-ayah-num="${e.n}" title="الآية ${e.n}">﴿${e.n}﴾</button></span>`).join(` `):`<div style="text-align:center;padding:36px 12px;font-size:16px;color:var(--text-secondary);">جاري تحميل آيات سورة ${j(n.name)} بالرسم العثماني والتفسير الميسر...</div>`,x=F.mushafReciterId||r[0].id,S=r.find(e=>e.id===x)||r[0],C=r.map(e=>`<option value="${e.id}" ${e.id===S.id?`selected`:``}>${j(e.name)} · ${j(e.style)}</option>`).join(``),w=Number(de||0),T=Number(et||0);return`
      <div class="mushaf-tv-shell ${o?`is-fullscreen`:``}">
        <aside class="mushaf-tv-sidebar" aria-label="${s?`التفسير الميسر`:`فهرس السور`}">
          <div class="mushaf-sidebar-header">
            <div class="mushaf-sidebar-title-row">
              <div class="mushaf-sidebar-title">${s?h?`تفسير الآية ${h.n}`:`التفسير الميسر`:`القرآن الكريم`}</div>
              <span style="font-size:12px;color:var(--text-muted);">${s?h?`سورة ${n.name}`:`${n.name}`:`114 سورة`}</span>
            </div>
            <button
              type="button"
              class="mushaf-resume-pill focusable"
              data-modal-action="mushaf-resume-bookmark"
            >
              <span>تابع: ${j(f.name)} · آية ${u}</span>
              <span>🔖</span>
            </button>
          </div>
          <div class="mushaf-sidebar-scroll">${g}</div>
        </aside>

        <section class="mushaf-tv-main">
          <div class="mushaf-top-controls">
            <div style="display:flex;flex-direction:column;gap:2px;">
              <div style="font-size:20px;font-weight:700;">سورة ${j(n.name)}</div>
              <div style="font-size:12.5px;color:var(--text-secondary);">
                حفص عن عاصم · ${n.revelation} · الجزء ${n.juz} · ${n.ayahCount} آية
              </div>
            </div>
            <div class="mushaf-top-btn-group">
              <button
                type="button"
                class="modal-tab-btn focusable ${c?`is-active`:``}"
                data-modal-action="mushaf-toggle-search"
              >بحث</button>
              <button
                type="button"
                class="modal-tab-btn focusable ${s?`is-active`:``}"
                data-modal-action="mushaf-toggle-tafsir"
              >${s?`قائمة السور`:`التفسير`}</button>
              <button
                type="button"
                class="modal-tab-btn focusable ${o?`is-active`:``}"
                data-modal-action="mushaf-toggle-fullscreen"
              >${o?`إلغاء ملء الشاشة`:`ملء الشاشة`}</button>
              <button type="button" class="modal-close-btn focusable" data-modal-action="close">إغلاق</button>
            </div>
          </div>

          ${c?`<div class="mushaf-search-bar">
                  <input
                    type="text"
                    id="mushaf-search-input"
                    class="settings-text-input focusable"
                    placeholder="ابحث باسم السورة أو كلمة من الآيات..."
                    value="${j(F.mushafSearchQuery||``)}"
                  />
                  ${l&&v.length>0?`<span class="settings-counter-pill">${v.length} آية مطابقة</span>`:``}
                </div>`:``}

          <div class="mushaf-page-panel">
            <div class="mushaf-page-frame">
              <div class="mushaf-surah-banner">
                <span class="mushaf-surah-banner-title">سورة ${j(n.name)}</span>
                <span class="mushaf-surah-banner-meta">الجزء ${n.juz} · ${n.revelation} · ${n.ayahCount} آية</span>
              </div>
              ${a.bismillah?`<div class="mushaf-bismillah">بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ</div>`:``}
              <div class="mushaf-verses-flow">${b}</div>
            </div>
          </div>
        </section>

        <footer class="mushaf-player-bar" aria-label="مشغل تلاوة المصحف">
          <div class="mushaf-player-reciter-wrap">
            <select id="mushaf-reciter-select" class="mushaf-reciter-select focusable" aria-label="اختر القارئ">
              ${C}
            </select>
          </div>
          <div class="mushaf-player-progress-wrap">
            <div class="mushaf-player-meta-row">
              <span>تلاوة: سورة ${j(n.name)} — ${j(S.name)} (${j(tt)})</span>
              <span id="mushaf-time-label" style="font-variant-numeric:tabular-nums;">
                ${ie(w)} / ${T>0?ie(T):`--:--`}
              </span>
            </div>
            <input
              type="range"
              id="mushaf-progress-range"
              class="mushaf-progress-range focusable"
              min="0"
              max="${T>0?Math.ceil(T):100}"
              value="${Math.min(T>0?Math.ceil(T):100,Math.floor(w))}"
              ${T<=0?`disabled`:``}
            />
          </div>
          <div class="mushaf-player-controls">
            <button
              type="button"
              class="mushaf-ctrl-btn focusable"
              data-modal-action="mushaf-prev-surah"
              ${t<=1?`disabled style="opacity:0.4;"`:``}
              title="السورة السابقة"
            >⏮ السابق</button>
            <button
              type="button"
              class="mushaf-ctrl-btn focusable ${ue?`is-active`:``}"
              data-modal-action="mushaf-toggle-play"
            >${ue?`⏸ إيقاف`:`▶ تشغيل`}</button>
            <button
              type="button"
              class="mushaf-ctrl-btn focusable"
              data-modal-action="mushaf-next-surah"
              ${t>=114?`disabled style="opacity:0.4;"`:``}
              title="السورة التالية"
            >التالي ⏭</button>
            <button
              type="button"
              class="mushaf-ctrl-btn focusable ${F.mushafAutoNext===!1?``:`is-active`}"
              data-modal-action="mushaf-toggle-autonext"
            >متابعة</button>
          </div>
        </footer>
      </div>
    `}if(A===`hadith`){let e=Array.isArray(ce)&&ce.length>0?ce:[...se.filter(e=>e.hadith).map((e,t)=>({id:`live-h-${t}`,topic:`الحديث اليومي`,sourceGroup:`الموسوعة`,title:`حديث نبوي مختار`,hadith:e.hadith,source:e.hadithSource||`الموسوعة الحديثية`,narrator:``,sharh:e.hadithSharh||``,benefits:[]})),...l],t=F.hadithTopicFilter||`الكل`,n=F.hadithSourceFilter||`الكل`,r=!!F.hadithFavoritesOnly,i=Array.isArray(F.favoriteHadithIds)?F.favoriteHadithIds:[],a=String(F.hadithSearchQuery||``).trim().toLowerCase(),o=e.filter(e=>!(t!==`الكل`&&e.topic!==t||n!==`الكل`&&e.sourceGroup!==n||r&&!i.includes(e.id)||a&&!`${e.title} ${e.hadith} ${e.source} ${e.sharh||``} ${e.topic}`.toLowerCase().includes(a))),s=o.find(e=>e.id===F.selectedHadithId)||o[0]||e[0],c=s?i.includes(s.id):!1,u=o.length>0?o.map(e=>`
              <button
                type="button"
                class="hadith-sidebar-card focusable ${s&&e.id===s.id?`is-selected`:``}"
                data-modal-action="hadith-select"
                data-hadith-id="${j(e.id)}"
              >
                <div class="hadith-card-snippet">${j(e.hadith)}</div>
                <div class="hadith-card-meta">
                  <span>${j(e.source)}</span>
                  <span>${i.includes(e.id)?`★ مفضلة`:j(e.topic)}</span>
                </div>
              </button>
            `).join(``):`<div style="font-size:13.5px;color:var(--text-secondary);padding:16px;text-align:center;">لا توجد أحاديث مطابقة للتصفية الحالية.</div>`,d=s?.benefits&&s.benefits.length>0?`<ul class="news-preview-bullets" style="margin-top:4px;">${s.benefits.map(e=>`<li>${j(e)}</li>`).join(``)}</ul>`:``;return`
      <div class="hadith-tv-shell">
        <aside class="hadith-tv-sidebar" aria-label="قائمة الأحاديث النبوية">
          <div style="font-size:20px;font-weight:700;">الأحاديث</div>
          <div class="hadith-filter-strip">
            <button
              type="button"
              class="hadith-filter-btn focusable ${t===`الكل`?``:`is-active`}"
              data-modal-action="hadith-cycle-topic"
              title="تبديل الموضوع: ${j(t)}"
            >الموضوع: ${j(t)}</button>
            <button
              type="button"
              class="hadith-filter-btn focusable ${n===`الكل`?``:`is-active`}"
              data-modal-action="hadith-cycle-source"
              title="تبديل المصدر: ${j(n)}"
            >المصدر: ${j(n)}</button>
            <button
              type="button"
              class="hadith-filter-btn focusable ${r?`is-active`:``}"
              data-modal-action="hadith-toggle-favorites-only"
            >المفضلة (${i.length})</button>
          </div>
          <div class="hadith-sidebar-count">${o.length} حديثاً</div>
          <div class="hadith-sidebar-list">${u}</div>
        </aside>

        <section class="hadith-tv-main">
          <div class="mushaf-top-controls">
            <div style="font-size:20px;font-weight:700;">الحديث الشريف · شرح وفوائد</div>
            <div class="mushaf-top-btn-group">
              <button
                type="button"
                class="modal-tab-btn focusable ${F.hadithSearchOpen?`is-active`:``}"
                data-modal-action="hadith-toggle-search"
              >بحث</button>
              <button
                type="button"
                class="modal-tab-btn focusable ${c?`is-active`:``}"
                data-modal-action="hadith-toggle-favorite"
                data-hadith-id="${j(s?.id||``)}"
              >${c?`★ في المفضلة`:`☆ أضف إلى المفضلة`}</button>
              <button type="button" class="modal-close-btn focusable" data-modal-action="close">إغلاق</button>
            </div>
          </div>

          ${F.hadithSearchOpen?`<div class="mushaf-search-bar">
                  <input
                    type="text"
                    id="hadith-search-input"
                    class="settings-text-input focusable"
                    placeholder="ابحث في متن الحديث أو الشرح أو المصدر..."
                    value="${j(F.hadithSearchQuery||``)}"
                  />
                </div>`:``}

          <div class="modal-glass-panel hadith-detail-panel">
            ${s?`
                <div class="hadith-topic-badge">${j(s.topic)} · ${j(s.title)}</div>
                <div class="hadith-detail-body">${j(s.hadith)}</div>
                <div class="hadith-detail-source">
                  ${j(s.source)}${s.narrator?` · ${j(s.narrator)}`:``}
                </div>
                ${s.sharh?`<div style="border-top:1px solid var(--row-divider);padding-top:14px;">
                        <div class="hadith-sharh-heading">الشرح</div>
                        <div class="sacred-modal-tafsir">${j(s.sharh)}</div>
                      </div>`:``}
                ${d}
              `:`<div style="font-size:15px;color:var(--text-secondary);">اختر حديثاً من القائمة لعرض نصه وشرحه.</div>`}
          </div>
        </section>
      </div>
    `}if(A===`radio`){let e=K.find(e=>e.id===F.radioStationId)||o[0],t=Math.round((F.radioVolume??.8)*100);return`
      ${P(`الإذاعة المباشرة`)}
      <div class="modal-glass-panel" style="display:flex;flex-direction:column;gap:14px;">
        <div style="font-size:16px;font-weight:700;color:var(--accent-color);">${j(e.name)}</div>
        <div style="font-size:13.5px;color:var(--text-secondary);">الحالة: ${j(nt)} · مستوى الصوت: ${t}%</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.radioPlaying?`is-active`:``}" data-modal-action="toggle-radio">
            ${F.radioPlaying?`إيقاف البث`:`تشغيل الإذاعة`}
          </button>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="open-radio-worship-settings">
            فتح إعدادات الإذاعة والعبادة الكاملة
          </button>
        </div>
      </div>
    `}if(A===`device-settings`){let e=Number(F.screenDim??0),t=Math.round((F.radioVolume??.8)*100);return`
      ${P(`نبذة عن الجهاز والنظام`)}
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
            <button type="button" class="modal-tab-btn focusable ${F.use24HourClock?`is-active`:``}" data-modal-action="toggle-clock-format">
              ${F.use24HourClock?`نظام 24 ساعة`:`نظام 12 ساعة (ص/م)`}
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
    `}let J=F.showNavHints!==!1;v[F.cityId]||v.jericho;let dt=Array.isArray(rt)&&rt.length>0?rt:i,en=dt[F.wallpaperIdx]||dt[0],tn=Array.isArray(F.enabledTabs)?F.enabledTabs:R,nn=Array.isArray(F.enabledAppIds)?F.enabledAppIds:H.map(e=>e.id),rn={prayer:`مواقيت اليوم`,weather:`الطقس`,news:`الأخبار`,standings:`ترتيب الدوري`,matches:`مباريات فرقك`,sacred:`آية اليوم / حديث اليوم`,notes:`المذكرة والمهام`,birthdays:`أعياد الميلاد والذكريات`,islamicEvents:`المناسبات الدينية`,nationalEvents:`المناسبات الوطنية`,globalEvents:`المناسبات العالمية`,worldNews:`الأخبار العالمية`,localNews:`الأخبار المحلية`,techNews:`الأخبار التقنية`},an=Array.isArray(F.tabOrder)?F.tabOrder:Object.keys(rn),on=[`prayer`,`weather`,`notes`,`birthdays`,`islamicEvents`,`nationalEvents`,`globalEvents`,`standings`,`matches`,`sacred`,`worldNews`,`localNews`,`techNews`,`news`],sn={prayer:`مواقيت الصلاة والإقامة`,weather:`الطقس والتوقعات المفصلة`,notes:`المذكرة والمهام`,birthdays:`أعياد الميلاد والذكريات`,islamicEvents:`المناسبات الدينية`,nationalEvents:`المناسبات الوطنية`,globalEvents:`المناسبات العالمية`,standings:`ترتيب الدوري`,matches:`جدول المباريات`,sacred:`آية اليوم والحديث الشريف`,worldNews:`الأخبار العالمية`,localNews:`الأخبار المحلية`,techNews:`الأخبار التقنية`,news:`الأخبار العامة`},cn=Array.isArray(F.modalOrder)&&F.modalOrder.length>0?F.modalOrder:on,ln=Array.isArray(F.hiddenModalIds)?F.hiddenModalIds:[],un=cn.filter(e=>!ln.includes(e)),dn=Array.isArray(F.compactBarSlots)&&F.compactBarSlots.length===3?F.compactBarSlots:[{id:`slot-1`,type:`prayer`,visible:!0},{id:`slot-2`,type:`islamicEvents`,visible:!0},{id:`slot-3`,type:`match`,visible:!0}],er=dn.filter(e=>e.visible!==!1).length,tr=Number(F.tickerAlpha??.76),nr=Number(F.tickerScale??1),rr=F.tickerSections&&typeof F.tickerSections==`object`?Object.values(F.tickerSections).filter(Boolean).length:5,Y=[{id:`device`,label:`إعدادات الجهاز`,meta:`إعدادات التلفاز الفعلية · الشاشة · الصوت · الشبكة`,linkedArea:`إعدادات Android TV الأصلية + الأذونات + الواجهة الأساسية وشاشة التوقف`,jumpLabel:`فتح إعدادات التلفاز الآن`},{id:`modes`,label:`الأوضاع`,meta:`${F.ultraSmoothMode===!1?F.balancedSmoothMode===!0?`متوسط السلاسة: مُفعّل`:F.proMode===!0?`برو: مُفعّل`:F.customMode===!0?`مخصص: مُفعّل`:`الأوضاع: متوقف`:`السلاسة الفائقة: مُفعّل`}${F.balancedPackMode===!0?` · المتوازنة: مُفعّلة`:F.safePackMode===!0?` · الآمنة: مُفعّلة`:``}${F.perfPackMode===!0?` · الأداء: مُفعّلة`:``}${F.simpleListMode===!0?` · قائمة بسيطه`:` · قائمة برو (أصلية)`}`,linkedArea:`الأوضاع (السلاسة الفائقة · الأداء · الحركات)`,jumpLabel:`الانتقال إلى الأوضاع`},{id:`location`,label:`الموقع`,meta:`${q.cityName} · ${q.countryName}`,linkedArea:`مواقيت الصلاة + الوقت والتاريخ + الطقس + الأخبار المحلية + المناسبات الوطنية`,jumpLabel:`تحديد الموقع في الواجهة`},{id:`appearance`,label:`الخلفيات والساعة`,meta:en.name,linkedArea:`الخلفية الكاملة + الساعة الرقمية + ألوان الإعدادات والواجهة`,jumpLabel:`معاينة الخلفية والساعة`},{id:`topbar`,label:`الشريط العلوي`,meta:`${Math.round((F.topbarScale??1)*100)}% · ${F.topbarCircularMode?`دائري`:`قياسي`}`,linkedArea:`الشريط العلوي (الإعدادات · التطبيقات · الأدوات · الشبكة · الطقس)`,jumpLabel:`تحديد الشريط العلوي`},{id:`card`,label:`البطاقة والتبويبات`,meta:`${tn.length} / ${an.length} تبويب`,linkedArea:`بطاقة المعلومات الرئيسية يمين الشاشة`,jumpLabel:`الانتقال إلى البطاقة`},{id:`modals`,label:`نوافذ التوسعة`,meta:`${un.length} / ${cn.length} نافذة · ${F.modalAutoRotate===!1?`ثابت`:`تقليب ${Number(F.modalRotateSeconds||12)}ث`}`,linkedArea:`النوافذ التفصيلية المنبثقة فوق الخلفية`,jumpLabel:`فتح نافذة البطاقة الحالية`},{id:`dock`,label:`شريط التطبيقات المفضلة`,meta:F.showAppDock===!1?`مخفي`:`${nn.length} مفضلة · ${Math.round(Number(F.dockScale??1)*100)}%`,linkedArea:`شريط التطبيقات السريع أسفل الوسط`,jumpLabel:`الانتقال إلى التطبيقات`},{id:`infobar`,label:`شريط المعلومات`,meta:F.showCompactBar===!1?`مخفي`:`${er} / 3 عناصر`,linkedArea:`شريط المعلومات المختصر فوق الشريط المتحرك`,jumpLabel:`تحديد شريط المعلومات`},{id:`ticker`,label:`الشريط المتحرك`,meta:`${F.tickerNoBlur?`شفاف كامل`:`${Math.round(tr*100)}%`} · ${Math.round(nr*100)}% · ${rr} أقسام`,linkedArea:`الشريط المتحرك أسفل الشاشة (الأسعار والفوركس والأخبار)`,jumpLabel:`تحديد الشريط المتحرك`},{id:`fonts`,label:`الخطوط`,meta:`${S.find(e=>e.id===(F.fontUi||`tajawal`))?.label.split(` `)[0]||`تجوال`} · ${Math.round(Number(F.fontScale??1)*100)}%`,linkedArea:`خط الواجهة + خط الآيات والأحاديث + خط الساعة`,jumpLabel:`معاينة الخطوط في الواجهة`},{id:`radioWorship`,label:`الإذاعة والعبادة`,meta:`${F.radioPlaying?`يبث الآن`:`إذاعة متوقفة`} · ${F.adhanScope===`off`||F.adhanEnabled===!1?`الأذان متوقف`:`الأذان مفعّل`}`,linkedArea:`الزر العلوي للإذاعة + شاشة التوقف + تنبيهات الأذان والمواقيت`,jumpLabel:`تحديد زر الإذاعة العلوي`},{id:`notifications`,label:`الإشعارات`,meta:F.notificationsEnabled===!1?`ملغاة`:`${[F.notifTasks,F.notifBirthdays,F.notifNational,F.notifGlobal,F.notifIslamic].filter(e=>e!==!1).length} فئات · قبل ${Number(F.notifLeadDays??1)} يوم ${Number(F.notifLeadHours??0)} س`,linkedArea:`التذكيرات والمهام + أعياد الميلاد + المناسبات الوطنية والعالمية والدينية + شريط التنبيهات العلوي`,jumpLabel:`معاينة شريط التنبيهات`},{id:`screensaver`,label:`شاشة التوقف`,meta:`${F.screensaverEnabled===!1?`متوقفة`:`${F.screensaverTimeout||5} د`} · ${F.screensaverClockStyle===`analog-simple`?`عقارب بسيطة`:F.screensaverClockStyle===`analog-classic`?`عقارب كلاسيكية`:`رقمية`} · ${F.screensaverOledProtection?`حماية OLED`:`عادي`}`,linkedArea:`شاشة التوقف المحيطية + حماية شاشات OLED من التطبيع + إيقاف الشاشة التلقائي`,jumpLabel:`معاينة شاشة التوقف الآن`},{id:`setup`,label:`الإعداد الكامل`,meta:`الإعداد الكامل عبر ADB المحلي · شاشة التوقف · الواجهة الأساسية · التراجع`,linkedArea:`إعدادات التلفاز الفعلية · الواجهة الأساسية · شاشة التوقف`,jumpLabel:`فتح الإعداد`},{id:`backup`,label:`النسخ الاحتياطي والفحص`,meta:`نسخة احتياطية · استعادة · إعادة ضبط · فحص داخلي`,linkedArea:`النسخ الاحتياطي والفحص`,jumpLabel:`فتح النسخ الاحتياطي`}],X=Math.max(0,Math.min(Y.length-1,Number(F.settingsSectionIdx||0)));Y[X]?.id===`device`&&(X=Math.min(Y.length-1,X+1));let Z=Y[X],ir=Y.map((e,t)=>`
      <button
        type="button"
        class="settings-nav-item focusable ${t===X?`is-active`:``}"
        data-modal-action="${e.id===`device`?`open-real-device-settings`:`select-settings-section`}"
        ${e.id===`device`?``:`data-idx="${t}"`}
      >
        <span class="settings-nav-label">${e.label}</span>
        <span class="settings-nav-meta">${j(e.meta)}</span>
      </button>
    `).join(``)+`
      <button
        type="button"
        class="settings-nav-item focusable"
        data-modal-action="onboarding-open-wizard"
      >
        <span class="settings-nav-label">✨ معالج الترحيب ${F.onboardingDone===!1?`(لم يكتمل)`:`(إعادة)`}</span>
      </button>
    `,ar={device:`📺`,modes:`⚡`,location:`📍`,appearance:`🎨`,topbar:`📊`,card:`🗂️`,modals:`🪟`,dock:`📌`,infobar:`ℹ️`,ticker:`📰`,fonts:`🔤`,radioWorship:`📻`,notifications:`🔔`,screensaver:`💤`,setup:`🛠️`,backup:`💾`},Q=``;if(Z.id===`modes`)Q=`
      <div class="settings-group-block">
        <div class="settings-group-title">أصوات الواجهة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.uiSoundsEnabled===!1?``:`is-active`}" data-modal-action="toggle-ui-sounds">الصوت: ${F.uiSoundsEnabled===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.uiSoundsMenu===!1?``:`is-active`}" data-modal-action="toggle-ui-sounds-menu">قائمة: ${F.uiSoundsMenu===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.uiSoundsTopbar===!1?``:`is-active`}" data-modal-action="toggle-ui-sounds-topbar">علوي: ${F.uiSoundsTopbar===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.uiSoundsApps===!1?``:`is-active`}" data-modal-action="toggle-ui-sounds-apps">تطبيقات: ${F.uiSoundsApps===!1?`متوقف`:`مُفعّل`}</button>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">الوضع الخفيف (يدوي بالكامل)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;margin-bottom:8px;">
          لا يشتغل وحده أبداً. لا كشف تلقائي، لا تشغيل تلقائي. اختره بحرية، وأوقفه من هنا في أي وقت.
          الحزم الخمس (الآمنة، المتوازنة، الأداء، السلاسة الفائقة، برو) كلها اختيارية ومستقلة.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.safePackMode===!0?`is-active`:``}" data-modal-action="toggle-light-mode">
            الوضع الخفيف: ${F.safePackMode===!0?`مُفعّل`:`متوقف`}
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
            class="modal-tab-btn focusable ${F.ultraSmoothMode===!1?``:`is-active`}"
            data-modal-action="toggle-ultra-smooth"
          >
            وضع السلاسة الفائقة (Ultra Smooth): ${F.ultraSmoothMode===!1?`متوقف`:`مُفعّل`}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${F.experimentalMode===!0?`is-active`:``}"
            data-modal-action="toggle-experimental-mode"
            style="background:linear-gradient(135deg,#7c3aed,#ec4899);color:#fff;"
          >
            الوضع التجريبي (Experimental): ${F.experimentalMode===!0?`مُفعّل`:`متوقف`}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${F.proMode===!0?`is-active`:``}"
            data-modal-action="toggle-pro-mode"
          >
            وضع برو (Pro Mode): ${F.proMode===!0?`مُفعّل`:`متوقف`}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${F.customMode===!0?`is-active`:``}"
            data-modal-action="toggle-custom-mode"
          >
            الوضع المخصص (Custom Mode): ${F.customMode===!0?`مُفعّل`:`متوقف`}
          </button>
        </div>
        ${F.customMode===!0?`
        <div class="modal-tabs-strip" style="margin-top:8px;flex-wrap:wrap;">
          <button type="button" class="modal-tab-btn focusable ${F.customShadows===!1?``:`is-active`}" data-modal-action="toggle-custom-shadows">الظلال: ${F.customShadows===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.customGlow===!1?``:`is-active`}" data-modal-action="toggle-custom-glow">التوهج: ${F.customGlow===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.customBlur===!1?``:`is-active`}" data-modal-action="toggle-custom-blur">التمويه: ${F.customBlur===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.customMotion===!1?``:`is-active`}" data-modal-action="toggle-custom-motion">الحركات: ${F.customMotion===!1?`متوقف`:`مُفعّل`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.customTickerFast===!0?`is-active`:``}" data-modal-action="toggle-custom-ticker-fast">تمرير سريع: ${F.customTickerFast===!0?`مُفعّل`:`متوقف`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.customPerf===!1?``:`is-active`}" data-modal-action="toggle-custom-perf">تحسينات الأداء: ${F.customPerf===!1?`متوقف`:`مُفعّل`}</button>
        </div>`:``}
      </div>
      <div class="settings-group-block" style="margin-top:6px;">
        <div class="settings-group-title">معمل الأداء (قياس)</div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${F.perfLabMode===!0?`is-active`:``}"
            data-modal-action="toggle-perf-lab"
            style="background:linear-gradient(135deg,#0e7490,#22d3ee);color:#fff;"
          >
            معمل الأداء: ${F.perfLabMode===!0?`مُفعّل`:`متوقف`}
          </button>
          ${F.perfLabMode===!0?`
          <button type="button" class="modal-tab-btn focusable ${F.perfLabHud===!1?``:`is-active`}" data-modal-action="toggle-perf-lab-hud">العدّاد: ${F.perfLabHud===!1?`مخفي`:`ظاهر`}</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="reset-perf-lab" style="background:linear-gradient(135deg,#7f1d1d,#dc2626);color:#fff;">إرجاع كل شيء</button>`:``}
        </div>
        ${F.perfLabMode===!0?`
        <div class="settings-group-title" style="margin-top:6px;">كل التأثيرات تعمل الآن. أطفئ واحداً في كل مرة، وقارن رقم «أسوأ إطار».</div>
        <div class="modal-tabs-strip" style="margin-top:8px;flex-wrap:wrap;">
          <button type="button" class="modal-tab-btn focusable ${F.labNoBlur===!0?`is-active`:``}" data-modal-action="toggle-lab-blur">قطع التمويه: ${F.labNoBlur===!0?`مقطوع`:`يعمل`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.labNoShadow===!0?`is-active`:``}" data-modal-action="toggle-lab-shadow">قطع الظلال: ${F.labNoShadow===!0?`مقطوع`:`يعمل`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.labNoFocusShadowAnim===!0?`is-active`:``}" data-modal-action="toggle-lab-focus-shadow-anim">تحريك ظل التركيز: ${F.labNoFocusShadowAnim===!0?`متوقف`:`يعمل`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.labNoFilter===!0?`is-active`:``}" data-modal-action="toggle-lab-filter">الفلاتر (drop-shadow): ${F.labNoFilter===!0?`مقطوعة`:`تعمل`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.labNoMotion===!0?`is-active`:``}" data-modal-action="toggle-lab-motion">الحركات (transitions): ${F.labNoMotion===!0?`مقطوعة`:`تعمل`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.labNoAnim===!0?`is-active`:``}" data-modal-action="toggle-lab-anim">الشريط والوهج (animations): ${F.labNoAnim===!0?`مقطوعة`:`تعمل`}</button>
        </div>`:``}
      </div>
      <div class="settings-group-block" style="margin-top:6px;">
        <div class="settings-group-title">القائمة</div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${F.gridListMode===!0?`is-active`:``}"
            data-modal-action="toggle-grid-list"
            style="background:linear-gradient(135deg,#7c3aed,#a855f7);color:#fff;"
          >
            قائمة شبكة (مثل النظام): ${F.gridListMode===!0?`مُفعّلة`:`متوقفة`}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${F.simpleListMode===!0?`is-active`:``}"
            data-modal-action="toggle-simple-list"
            style="background:linear-gradient(135deg,#2563eb,#3b82f6);color:#fff;"
          >
            قائمة بسيطه (Simple List): ${F.simpleListMode===!0?`مُفعّلة`:`متوقفة`}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${F.proListMode===!0?`is-active`:``}"
            data-modal-action="toggle-pro-list"
          >
            قائمة برو (Pro List - أصلية): ${F.proListMode===!0?`مُفعّلة`:`متوقفة`}
          </button>
        </div>
      </div>
    `;else if(Z.id===`location`){let e=F.draftCountryCode||q.countryCode||`PS`,t=g(e),n=x.map(t=>`<option value="${t.code}" ${t.code===e?`selected`:``}>${j(t.name)} (${t.cities.length} مدينة)</option>`).join(``),r=t.cities.map(e=>`<option value="${e.id}" ${e.id===q.cityId?`selected`:``}>${j(e.name)}</option>`).join(``),i=q.source===`gps`?`تحديد دقيق من الجهاز (GPS)`:q.source===`search`?`بحث يدوي`:`قائمة الدول والمدن`,a=typeof q.accuracyMeters==`number`&&q.accuracyMeters>0?` · الدقة ±${Math.round(q.accuracyMeters)} م`:``,o=Array.isArray(F.locationSearchResults)?F.locationSearchResults:[],s=F.locationSearching?`<div style="font-size:13px;color:var(--accent-color);padding:6px 2px;">جاري البحث عن الموقع...</div>`:o.length>0?`<div class="settings-location-results">
            ${o.map((e,t)=>`
                <div class="settings-reorder-row">
                  <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                    <span style="font-size:14px;font-weight:700;">${j(e.cityName)} — ${j(e.countryName)}</span>
                    <span style="font-size:12px;color:var(--text-muted);">${j(e.admin1||e.timeZone||``)} (${Number(e.lat).toFixed(2)}, ${Number(e.lon).toFixed(2)})</span>
                  </div>
                  <button type="button" class="settings-mini-btn is-active focusable" data-modal-action="select-searched-location" data-result-idx="${t}">
                    اعتماد الموقع
                  </button>
                </div>
              `).join(``)}
          </div>`:F.locationSearchQuery&&F.locationSearchDone?`<div style="font-size:13px;color:var(--text-muted);padding:4px 2px;">لم يتم العثور على نتائج مطابقة — جرّب كتابة اسم المدينة بالعربية أو الإنجليزية.</div>`:``;Q=`
      <div class="settings-group-block">
        <div class="settings-location-summary">
          <div style="display:flex;flex-direction:column;gap:4px;">
            <div style="font-size:16px;font-weight:700;color:var(--accent-color);">
              ${j(q.cityName)} · ${j(q.countryName)}
            </div>
            <div class="settings-location-meta-row">
              <span>المصدر: ${i}${a}</span>
              <span>الإحداثيات: ${Number(q.lat).toFixed(4)}, ${Number(q.lon).toFixed(4)}</span>
              <span>المنطقة الزمنية: ${j(q.timeZone||``)}</span>
            </div>
            <div class="settings-location-meta-row">
              <span>الوقت المحلي الآن: <strong style="color:var(--text-primary);">${j(G)}</strong></span>
              <span>الطقس: ${I.weather.currentTemp}° (${I.weather.condition})</span>
              <span>الصلاة القادمة: ${L.prayer.name} (${L.prayer.adhan})</span>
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
              ${n}
            </select>
          </label>
          <label class="settings-location-field">
            <span class="settings-location-field-label">الخطوة الثانية: اختر المدينة (${t.cities.length} مدينة)</span>
            <select id="location-city-select" class="settings-select-input focusable">
              ${r}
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
            ${F.locationDetecting?`disabled`:``}
          >
            ${F.locationDetecting?`جاري تحديد الموقع بدقة (GPS)...`:`تحديد الموقع الحالي بدقة عبر الجهاز (GPS)`}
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
            value="${j(F.locationSearchQuery||``)}"
          />
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="search-location">
            بحث عن الموقع
          </button>
        </div>
        ${s}
      </div>
    `}else if(Z.id===`appearance`){let e=dt.map((e,t)=>`
      <button
        type="button"
        class="wallpaper-thumb-btn focusable ${t===F.wallpaperIdx?`is-active`:``}"
        data-modal-action="set-wallpaper"
        data-idx="${t}"
      >
        <img src="${j(e.url)}" alt="${j(e.name)}" class="wallpaper-thumb-img" referrerpolicy="no-referrer" loading="lazy" onerror="var b=this.closest('button');if(b)b.style.display='none';" />
        <span style="font-size:13.5px;font-weight:700;">${j(e.name)}</span>
        <span style="font-size:11.5px;color:var(--text-muted);">${j(e.location||e.source||``)}</span>
      </button>
    `).join(``),t=Number(F.screenDim??0),n=Number(F.wallpaperRotateMinutes??5),r=F.themeColorMode===`custom`?`custom`:`adaptive`,a=F.customColorHex||`#38bdf8`,o=F.clockNumerals===`ar`?`ar`:`en`,s=F.clockStyle||`classic`;Q=`
      <div class="settings-group-block">
        <div class="settings-group-title">الأداء والسلاسة (موصى به للتلفاز)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;">
          وضع سلاسة TV يوقف الضبابية الخلفية والظلال الثقيلة في الشريط العلوي والبطاقة والشريط المتحرك
          ليبقى التنقل سريعاً بلا تعليق، مع الحفاظ الكامل على الألوان والدرجات والشفافية.
        </div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${F.tvSmoothMode===!1?``:`is-active`}"
            data-modal-action="toggle-tv-smooth"
          >
            وضع سلاسة TV: ${F.tvSmoothMode===!1?`متوقف`:`مُفعّل`}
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
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-reddit" ${W?`disabled`:``}>
            جلب من Reddit
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-bing" ${W?`disabled`:``}>
            جلب من Bing 4K
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-wiki" ${W?`disabled`:``}>
            جلب من ويكيبيديا
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-unsplash" ${W?`disabled`:``}>
            جلب من Wallhaven 4K
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-nasa" ${W?`disabled`:``}>
            جلب من NASA الفضاء
          </button>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="fetch-wp-all" ${W?`disabled`:``}>
            ${W?`جاري الفحص والجلب...`:`جلب من جميع المواقع معاً`}
          </button>
          ${dt.length>i.length?`<button type="button" class="modal-tab-btn focusable" data-modal-action="reset-wallpapers">استعادة الافتراضية</button>`:``}
        </div>
        <div class="wallpaper-picker-grid">${e}</div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">التقليب التلقائي للخلفيات (بالدقائق) وسطوع الشاشة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${n===0?`is-active`:``}" data-modal-action="set-wallpaper-rotate-min" data-min="0">
            بدون تقليب (ثابت)
          </button>
          ${[1,3,5,10,15,30].map(e=>`
              <button type="button" class="modal-tab-btn focusable ${n===e?`is-active`:``}" data-modal-action="set-wallpaper-rotate-min" data-min="${e}">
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
          <button type="button" class="modal-tab-btn focusable ${r===`adaptive`?`is-active`:``}" data-modal-action="set-theme-color-mode" data-mode="adaptive">
            تكيّفية تلقائياً من الخلفية
          </button>
          <button type="button" class="modal-tab-btn focusable ${r===`custom`?`is-active`:``}" data-modal-action="set-theme-color-mode" data-mode="custom">
            لون محدد يدوياً
          </button>
        </div>
        ${r===`custom`?`<div class="settings-color-row">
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
                  <input type="color" id="custom-theme-color-picker" class="settings-color-input" value="${j(a)}" />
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
          <button type="button" class="modal-tab-btn focusable ${F.use24HourClock?`is-active`:``}" data-modal-action="toggle-clock-format">
            ${F.use24HourClock?`نظام 24 ساعة`:`نظام 12 ساعة (ص/م)`}
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${s===`classic`?`is-active`:``}" data-modal-action="set-clock-style" data-style="classic">
            كلاسيكية أنيقة
          </button>
          <button type="button" class="modal-tab-btn focusable ${s===`arabic-thin`?`is-active`:``}" data-modal-action="set-clock-style" data-style="arabic-thin">
            عربي رفيع أنيق
          </button>
          <button type="button" class="modal-tab-btn focusable ${s===`digital-bold`?`is-active`:``}" data-modal-action="set-clock-style" data-style="digital-bold">
            رقمي عريض عصري
          </button>
          <button type="button" class="modal-tab-btn focusable ${s===`classic-balanced`?`is-active`:``}" data-modal-action="set-clock-style" data-style="classic-balanced">
            كلاسيكي متوازن
          </button>
          <button type="button" class="modal-tab-btn focusable ${s===`ruqaa`?`is-active`:``}" data-modal-action="set-clock-style" data-style="ruqaa">
            خط الرقعة المزخرف
          </button>
          <button type="button" class="modal-tab-btn focusable ${s===`kufi`?`is-active`:``}" data-modal-action="set-clock-style" data-style="kufi">
            كوفي ريم الحديث
          </button>
          <button type="button" class="modal-tab-btn focusable ${s===`amiri`?`is-active`:``}" data-modal-action="set-clock-style" data-style="amiri">
            أميري نسخي فاخر
          </button>
          <button type="button" class="modal-tab-btn focusable ${s===`diwani`?`is-active`:``}" data-modal-action="set-clock-style" data-style="diwani">
            ثلث / ديواني مزخرف
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.clockAdaptiveColor?`is-active`:``}" data-modal-action="toggle-clock-adaptive-color">
            🎨 تلوين الساعة باللون التكيفي
          </button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;margin-bottom:6px;">اتجاه تدرج لون الساعة:</div>
        <div class="modal-tabs-strip">
          ${[{id:`to-left`,label:`من اليمين لليسار`},{id:`to-right`,label:`من اليسار لليمين`},{id:`to-top`,label:`من الأسفل للأعلى`},{id:`to-bottom`,label:`من الأعلى للأسفل`}].map(e=>`
            <button type="button" class="modal-tab-btn focusable ${F.clockGradientDirection===e.id?`is-active`:``}" data-modal-action="set-clock-gradient-direction" data-dir="${e.id}">
              ${e.label}
            </button>
          `).join(``)}
        </div>
      </div>
    `}else if(Z.id===`topbar`){let e=Math.round((F.topbarAlpha??.62)*100),t=Math.round((F.topbarScale??1)*100),n=Array.isArray(F.hiddenTopIds)?F.hiddenTopIds:[],r=Array.isArray(F.topBarOrder)?F.topBarOrder:[`settings`,`apps`,`tools`,`wifi`],i=Array.isArray(F.toolsOrder)?F.toolsOrder:[`mushaf`,`hadith`,`radio`,`device`],a={settings:`الإعدادات`,apps:`التطبيقات`,tools:`الأدوات`,wifi:`شارة الشبكة (Wi-Fi)`,weather:`شارة الطقس العلوية`,mushaf:`أداة: المصحف`,hadith:`أداة: الحديث الشريف`,radio:`أداة: إذاعة`,device:`أداة: نبذة عن الجهاز`},o=(e,t,r,i)=>{let o=!n.includes(e),s=t!==`weather`,c=e===`settings`;return`
        <div class="settings-reorder-row">
          <span style="font-size:14px;font-weight:600;">${a[e]||e}</span>
          <div class="settings-reorder-controls">
            ${s?`
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="move-top-item"
                data-group="${t}"
                data-btn-id="${e}"
                data-dir="prev"
                ${r===0?`disabled style="opacity:0.4;"`:``}
              >يمين ►</button>
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="move-top-item"
                data-group="${t}"
                data-btn-id="${e}"
                data-dir="next"
                ${r===i-1?`disabled style="opacity:0.4;"`:``}
              >◄ يسار</button>
            `:``}
            ${c?`<span class="settings-mini-btn is-active" style="opacity:0.85;">أساسي (ظاهر)</span>`:`<button
                    type="button"
                    class="settings-mini-btn focusable ${o?`is-active`:``}"
                    data-modal-action="toggle-top-visibility"
                    data-btn-id="${e}"
                  >${o?`ظاهر`:`مخفي`}</button>`}
          </div>
        </div>
      `};Q=`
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
          <button type="button" class="modal-tab-btn focusable ${F.topbarCircularMode?`is-active`:``}" data-modal-action="toggle-topbar-circular">
            أزرار دائرية (تتسع عند التمرير): ${F.topbarCircularMode?`مُفعّل`:`متوقف`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.toolsPinnedOpen?`is-active`:``}" data-modal-action="toggle-tools-pinned">
            أزرار الأدوات: ${F.toolsPinnedOpen?`منبثقة دائماً`:`مُجمّعة في الأدوات`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.topbarSwappedSides?`is-active`:``}" data-modal-action="toggle-topbar-swap-sides">
            تبديل الجهتين (يمين ↔ يسار): ${F.topbarSwappedSides?`مُبدّل`:`قياسي`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.use24HourClock?`is-active`:``}" data-modal-action="toggle-clock-format">
            الساعة: ${F.use24HourClock?`24 ساعة`:`12 ساعة`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">ترتيب الأزرار وإظهارها أو إخفاؤها بشكل منفرد</div>
        <div class="settings-reorder-list">
          ${r.map((e,t)=>o(e,`top`,t,r.length)).join(``)}
          ${o(`weather`,`weather`,0,1)}
          ${i.map((e,t)=>o(e,`tool`,t,i.length)).join(``)}
        </div>
      </div>
    `}else if(Z.id===`card`){let e=Number(F.cardRotateSeconds||10),r=Math.round((F.cardScale??1)*100),i=Math.round((F.cardAlpha??.78)*100),a=Math.round((F.cardGlow??.6)*100),o=Math.round((F.cardLight??1)*100),c=Number(F.cardFrame??1.3),l=Array.isArray(F.notesTasks)?F.notesTasks:[],d=E(F.birthdays||[],q.timeZone),f=F.selectedNewsSources||{},p=Array.from({length:31},(e,t)=>t+1).map(e=>`<option value="${e}" ${Number(F.draftBdDay||1)===e?`selected`:``}>${e}</option>`).join(``),m=O.map((e,t)=>`<option value="${t+1}" ${Number(F.draftBdMonth||1)===t+1?`selected`:``}>${e}</option>`).join(``),g=an.map((e,t)=>{let n=tn.includes(e);return`
          <div class="settings-reorder-row">
            <div style="display:flex;align-items:center;gap:8px;min-width:0;">
              <span style="font-size:14px;font-weight:600;">${rn[e]||e}</span>
              ${e===`notes`?`<button type="button" class="settings-mini-btn is-active focusable" data-modal-action="toggle-add-note-form">+ إضافة مذكرة/مهمة</button>`:e===`birthdays`?`<button type="button" class="settings-mini-btn is-active focusable" data-modal-action="toggle-add-birthday-form">+ إضافة مناسبة / ذكرى رحيل</button>`:``}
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
                ${t===an.length-1?`disabled style="opacity:0.4;"`:``}
              >▼ أسفل</button>
              <button
                type="button"
                class="settings-mini-btn focusable ${n?`is-active`:``}"
                data-modal-action="toggle-card-tab"
                data-tab-key="${e}"
              >${n?`ظاهر`:`مخفي`}</button>
            </div>
          </div>
        `}).join(``),_=(e,t)=>{let n=s[e]||[],r=Array.isArray(f[e])?f[e]:[];return`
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
                  ${t.id===`city_local`?`أخبار ${j(q.cityName)}`:t.name}
                </button>
              `).join(``)}
          </div>
        </div>
      `},v=F.cardNoBlur?0:i,y=100-v;Q=`
      <div class="settings-group-block">
        <div class="settings-group-title">حركة الرموز (أيقونة الطقس)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;margin-bottom:8px;">
          أوقف حركة الأيقونة في أي شاشة بحسب رغبتك.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.iconMotionHome===!1?``:`is-active`}" data-modal-action="toggle-icon-motion-home">
            الشاشة الرئيسية: ${F.iconMotionHome===!1?`متوقفة`:`مُفعّلة`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.iconMotionCard===!1?``:`is-active`}" data-modal-action="toggle-icon-motion-card">
            البطاقة: ${F.iconMotionCard===!1?`متوقفة`:`مُفعّلة`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.iconMotionSs===!1?``:`is-active`}" data-modal-action="toggle-icon-motion-ss">
            شاشة التوقف: ${F.iconMotionSs===!1?`متوقفة`:`مُفعّلة`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">إطار البطاقة والوهج والإضاءة</div>
          <div class="settings-counter-pill">
            الإطار: ظاهر · سمك ${c.toFixed(1)}px · ${a===0?`بدون وهج`:`الوهج: ${a}%`} · الإضاءة: ${o}%
          </div>
        </div>
        <div class="onboarding-hint" style="margin-bottom:6px;">
          تتحكّم هذه الأزرار في نحف وسمك إطار بطاقة المعلومات، وفي وهجه المحيط، وفي سطوع خلفيتها الزجاجية — دون أي تغيير في الشفافية أو الألوان.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-frame-down">إطار أنحف (-0.3px)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-frame-up">إطار أسمك (+0.3px)</button>
          <button type="button" class="modal-tab-btn focusable ${Math.abs(c-1.3)<.05?`is-active`:``}" data-modal-action="card-frame-reset">السمك الطبيعي (1.3px)</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-glow-down">تقليل الوهج (-15%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-glow-up">زيادة الوهج (+15%)</button>
          <button type="button" class="modal-tab-btn focusable ${a>=55&&a<=65?`is-active`:``}" data-modal-action="card-glow-reset">الوهج الطبيعي (60%)</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-light-down">تقليل الإضاءة (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-light-up">زيادة الإضاءة (+10%)</button>
          <button type="button" class="modal-tab-btn focusable ${o===100?`is-active`:``}" data-modal-action="card-light-reset">الإضاءة الطبيعية (100%)</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">عرض البطاقة وموقعها في الشاشة الرئيسية</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.showMainCard===!1?``:`is-active`}" data-modal-action="toggle-main-card">
            حالة البطاقة: ${F.showMainCard===!1?`مخفية بالكامل`:`ظاهرة`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.swapCenterStage?`is-active`:``}" data-modal-action="toggle-center-swap">
            تبديل الساعة مكان البطاقة: ${F.swapCenterStage?`مُبدّل (الساعة يمين)`:`قياسي (البطاقة يمين)`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">حجم البطاقة والشفافية (${r}% حجم)</div>
          <div class="settings-counter-pill" id="card-opacity-counter">
            ${F.cardNoBlur?`الشفافية: 100% · العتامة: 0% (بدون ضبابية)`:`العتامة: ${v}% · الشفافية: ${y}%`}
          </div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-scale-down">تصغير البطاقة (-)</button>
          <button type="button" class="modal-tab-btn focusable ${r===100?`is-active`:``}" data-modal-action="card-scale-reset">الحجم الطبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-scale-up">تكبير البطاقة (+) · حد 112%</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-alpha-down">شفافية أعلى (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-alpha-up">عتامة أعلى (+10%)</button>
          <button type="button" class="modal-tab-btn focusable ${!F.cardNoBlur&&i<=45?`is-active`:``}" data-modal-action="card-alpha-set" data-alpha="0.38">زجاجي 38%</button>
          <button type="button" class="modal-tab-btn focusable ${!F.cardNoBlur&&i>=70&&i<=82?`is-active`:``}" data-modal-action="card-alpha-set" data-alpha="0.78">قياسي 78%</button>
          <button type="button" class="modal-tab-btn focusable ${!F.cardNoBlur&&i>=88?`is-active`:``}" data-modal-action="card-alpha-set" data-alpha="0.92">واضح 92%</button>
          <button type="button" class="modal-tab-btn focusable ${F.cardNoBlur?`is-active`:``}" data-modal-action="toggle-card-noblur">
            شفافية كاملة بدون ضبابية (الإطارات والكتابة فقط): ${F.cardNoBlur?`مُفعّل`:`متوقف`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">التقليب التلقائي واختيار وقت التبديل</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.autoRotate?`is-active`:``}" data-modal-action="toggle-autorotate">
            التقليب التلقائي: ${F.autoRotate?`مُفعّل`:`متوقف`}
          </button>
          ${[5,8,10,15,20,30].map(t=>`
              <button type="button" class="modal-tab-btn focusable ${e===t?`is-active`:``}" data-modal-action="set-card-duration" data-sec="${t}">
                كل ${t} ث
              </button>
            `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">المذكرة والمهام وأعياد الميلاد وذكريات الرحيل</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.showAddNoteForm?`is-active`:``}" data-modal-action="toggle-add-note-form">
            + إضافة مذكرة أو مهمة جديدة (${l.length})
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="open-target-modal" data-target="notes">
            إدارة المهام والمذكرات
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.showAddBirthdayForm?`is-active`:``}" data-modal-action="toggle-add-birthday-form">
            + إضافة عيد ميلاد / ذكرى رحيل (${d.length})
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="open-target-modal" data-target="birthdays">
            عرض وإدارة التذكيرات
          </button>
        </div>

        ${F.showAddNoteForm?`<div class="settings-inline-form">
                <input
                  type="text"
                  id="settings-note-input"
                  class="settings-text-input"
                  placeholder="أدخل نص المذكرة أو المهمة..."
                  value="${j(F.draftNoteText||``)}"
                />
                <select id="settings-note-kind" class="settings-select-input">
                  <option value="مهمة" ${F.draftNoteKind===`مذكرة`?``:`selected`}>مهمة</option>
                  <option value="مذكرة" ${F.draftNoteKind===`مذكرة`?`selected`:``}>مذكرة</option>
                </select>
                <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="save-new-note" data-form-prefix="settings">
                  حفظ الإضافة
                </button>
              </div>`:``}

        ${F.showAddBirthdayForm?`<div class="settings-inline-form" style="flex-wrap:wrap;">
                <select id="settings-bd-type" class="settings-select-input">
                  <option value="birthday" ${F.draftBdType===`memorial`?``:`selected`}>🎂 عيد ميلاد</option>
                  <option value="memorial" ${F.draftBdType===`memorial`?`selected`:``}>🕯️ تاريخ وفاة / ذكرى رحيل</option>
                </select>
                <input
                  type="text"
                  id="settings-bd-name"
                  class="settings-text-input"
                  placeholder="الاسم أو المناسبة..."
                  value="${j(F.draftBdName||``)}"
                />
                <select id="settings-bd-day" class="settings-select-input">${p}</select>
                <select id="settings-bd-month" class="settings-select-input">${m}</select>
                <input
                  type="number"
                  id="settings-bd-year"
                  class="settings-text-input"
                  style="max-width:110px;"
                  min="1900"
                  max="2100"
                  placeholder="السنة (اختياري)"
                  value="${j(F.draftBdYear||``)}"
                />
                <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="save-new-birthday" data-form-prefix="settings">
                  حفظ المناسبة
                </button>
              </div>`:``}

        ${d.length>0?`<div style="font-size:13px;color:${d[0].type===`memorial`?`var(--text-secondary)`:`var(--accent-color)`};">
                ${d[0].type===`memorial`?`🕯️ أقرب ذكرى رحيل:`:`🎂 أقرب مناسبة:`} ${j(d[0].displayTitle||d[0].name)} (${d[0].dateLabel} · ${d[0].countdownLabel})
              </div>`:``}
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">إظهار وإخفاء وإعادة ترتيب جميع التبويبات</div>
        <div class="settings-reorder-list">${g}</div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">مصادر الأخبار المختارة لتبويبات الأخبار</div>
        ${_(`worldNews`,`مصادر الأخبار العالمية`)}
        ${_(`localNews`,`مصادر الأخبار المحلية (مرتبطة بـ ${j(q.cityName)} · ${j(q.countryName)})`)}
        ${_(`techNews`,`مصادر الأخبار التقنية`)}
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">الفريق المفضل والرياضة (المحلي والدولي)</div>
          <div class="settings-counter-pill">المختار: ${j(F.favoriteTeam||`ريال مدريد`)}</div>
        </div>

        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:6px;">1. المنتخب المحلي والأندية المحلية (مرتبطة بـ ${j(q.countryName)}):</div>
        <div class="modal-tabs-strip">
          ${(()=>{let e=n[q.countryCode]||n.PS;return[e.national.name,...e.clubs].map(t=>`
                <button
                  type="button"
                  class="modal-tab-btn focusable ${F.favoriteTeam===t?`is-active`:``}"
                  data-modal-action="set-fav-team"
                  data-team="${j(t)}"
                >
                  ${t===e.national.name?`⭐ `:``}${j(t)}
                </button>
              `).join(``)})()}
        </div>

        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;">2. أشهر الأندية العالمية:</div>
        <div class="modal-tabs-strip">
          ${t.map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${F.favoriteTeam===e?`is-active`:``}"
              data-modal-action="set-fav-team"
              data-team="${j(e)}"
            >
              ${j(e)}
            </button>
          `).join(``)}
        </div>

        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;">3. منتخبات كأس العالم الشهيرة:</div>
        <div class="modal-tabs-strip">
          ${u.map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${F.favoriteTeam===e?`is-active`:``}"
              data-modal-action="set-fav-team"
              data-team="${j(e)}"
            >
              ${j(e)}
            </button>
          `).join(``)}
        </div>

        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;">4. الدوريات والبطولات العالمية والمحلية:</div>
        <div class="modal-tabs-strip">
          ${h.map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${e.id===F.leagueId?`is-active`:``}"
              data-modal-action="set-league-pref"
              data-league="${e.id}"
            >
              ${j(e.name)} (${j(e.country)})
            </button>
          `).join(``)}
        </div>

        <div style="font-size:13px;font-weight:700;color:var(--text-primary);margin-top:12px;">ملف وبيانات الفريق المفضل المختار (${j(F.favoriteTeam||`ريال مدريد`)}):</div>
        ${re(F.favoriteTeam||`ريال مدريد`,q.countryCode)}
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">بطاقة الصور (تجربة)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;margin-bottom:8px;">
          وضع عرض: إيقاف / تبديل (صور مكان المعلومات).
        </div>
        <div style="font-size:13px;font-weight:600;margin-bottom:4px;">الشاشة الرئيسية</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.photoCardModeHome===`off`?`is-active`:``}" data-modal-action="set-photo-mode-home" data-mode="off">إيقاف</button>
          <button type="button" class="modal-tab-btn focusable ${F.photoCardModeHome===`replace`?`is-active`:``}" data-modal-action="set-photo-mode-home" data-mode="replace">تبديل</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">شاشة التوقف</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.photoCardModeSs===`off`?`is-active`:``}" data-modal-action="set-photo-mode-ss" data-mode="off">إيقاف</button>
          <button type="button" class="modal-tab-btn focusable ${F.photoCardModeSs===`replace`?`is-active`:``}" data-modal-action="set-photo-mode-ss" data-mode="replace">تبديل</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">وقت التبديل</div>
        <div class="modal-tabs-strip">
          ${[2,3,5,8,10,15,30,60].map(e=>`<button type="button" class="modal-tab-btn focusable ${Number(F.photoCardIntervalSec)===e?`is-active`:``}" data-modal-action="set-photo-interval" data-sec="${e}">${e<60?e+` ث`:`1 د`}</button>`).join(``)}
        </div>
        <div class="modal-tabs-strip" style="margin-top:8px;">
          <button type="button" class="modal-tab-btn focusable ${F.photoCardShowDots===!1?``:`is-active`}" data-modal-action="toggle-photo-dots">النقاط: ${F.photoCardShowDots===!1?`مخفي`:`ظاهر`}</button>
          <button type="button" class="modal-tab-btn focusable ${F.photoCardShowProgress===!1?``:`is-active`}" data-modal-action="toggle-photo-progress">التقدم: ${F.photoCardShowProgress===!1?`مخفي`:`ظاهر`}</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">انتقال الصور</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.photoCardTransition===`fade`?`is-active`:``}" data-modal-action="set-photo-transition" data-transition="fade">تلاشي</button>
          <button type="button" class="modal-tab-btn focusable ${F.photoCardTransition===`slide`?`is-active`:``}" data-modal-action="set-photo-transition" data-transition="slide">انزلاق</button>
          <button type="button" class="modal-tab-btn focusable ${F.photoCardTransition===`zoom`?`is-active`:``}" data-modal-action="set-photo-transition" data-transition="zoom">تكبير</button>
          <button type="button" class="modal-tab-btn focusable ${F.photoCardTransition===`none`?`is-active`:``}" data-modal-action="set-photo-transition" data-transition="none">بلا حركة</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">مصادر جلب الصور</div>
        <div class="modal-tabs-strip" style="margin-bottom:8px;">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-reddit" ${W?`disabled`:``}>Reddit</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-bing" ${W?`disabled`:``}>Bing</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-wiki" ${W?`disabled`:``}>Wikipedia</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-unsplash" ${W?`disabled`:``}>Unsplash</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-nasa" ${W?`disabled`:``}>NASA</button>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="fetch-card-all" ${W?`disabled`:``}>${W?`جاري الفحص...`:`جلب من جميع`}</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">ملاءمة الصورة</div>
        <div class="modal-tabs-strip" style="margin-bottom:8px;">
          <button type="button" class="modal-tab-btn focusable ${F.photoCardFit===`cover`?`is-active`:``}" data-modal-action="set-photo-fit" data-fit="cover">ملء</button>
          <button type="button" class="modal-tab-btn focusable ${F.photoCardFit===`contain`?`is-active`:``}" data-modal-action="set-photo-fit" data-fit="contain">احتواء</button>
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
          ${(Array.isArray(F.photoCardImages)?F.photoCardImages:[]).map((e,t)=>`
            <div style="display:flex;align-items:center;gap:6px;padding:4px 0;border-bottom:1px solid var(--border);">
              <span style="flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${j(String(e))}</span>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="remove-photo-image" data-index="${t}">حذف</button>
            </div>
          `).join(``)||`<div style="color:var(--text-secondary);">لا توجد صور</div>`}
        </div>
      </div>
    `}else if(Z.id===`modals`){let e=F.modalVeilMode||`balanced`,t=F.modalAutoRotate!==!1,n=Number(F.modalRotateSeconds||12),r=cn.map((e,t)=>{let n=!ln.includes(e);return`
          <div class="settings-reorder-row">
            <span style="font-size:14px;font-weight:700;">${t+1}. ${sn[e]||e}</span>
            <div class="settings-reorder-controls">
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-modal-window" data-modal-id="${e}" data-dir="prev" ${t===0?`disabled`:``}>▲</button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-modal-window" data-modal-id="${e}" data-dir="next" ${t===cn.length-1?`disabled`:``}>▼</button>
              <button type="button" class="settings-mini-btn focusable ${n?`is-active`:``}" data-modal-action="toggle-modal-visibility" data-modal-id="${e}">
                ${n?`ظاهرة`:`مخفية`}
              </button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="open-target-modal" data-target="${e}" ${n?``:`disabled`}>
                معاينة
              </button>
            </div>
          </div>
        `}).join(``);Q=`
      <div class="settings-group-block">
        <div class="settings-group-title">التقليب التلقائي لنوافذ التوسعة عند فتحها (${t?`كل ${n} ثانية`:`متوقف`})</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${t?`is-active`:``}" data-modal-action="toggle-modal-autorotate">
            التقليب التلقائي: ${t?`مُفعّل (افتراضي)`:`متوقف`}
          </button>
          ${[5,8,10,12,15,20,30].map(e=>`
              <button type="button" class="modal-tab-btn focusable ${n===e?`is-active`:``}" data-modal-action="set-modal-rotate-sec" data-sec="${e}">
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
          <button type="button" class="modal-tab-btn focusable ${J?`is-active`:``}" data-modal-action="toggle-nav-hints">
            تلميحات الريموت: ${J?`ظاهرة`:`مخفية`}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">فتح ومعاينة نوافذ التوسعة المفعّلة (حسب الترتيب)</div>
        <div class="modal-tabs-strip">
          ${un.map(e=>`
              <button type="button" class="modal-tab-btn focusable" data-modal-action="open-target-modal" data-target="${e}">
                ${sn[e]||e}
              </button>
            `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">إعادة ترتيب وإظهار وإخفاء كل نافذة توسعة</div>
        <div class="settings-reorder-list">${r}</div>
      </div>
    `}else if(Z.id===`dock`){let e=Math.round(Number(F.dockScale??1)*100),t=Math.round(Number(F.dockFocusScale??1.08)*100),n=Number(F.dockGlow??.45),r=Math.round(n*100),i=[`app`,`custom`].includes(F.dockGlowColorMode)?F.dockGlowColorMode:`adaptive`,a=F.dockGlowColorHex||`#38bdf8`,o=Math.min(1,Math.max(0,Number(F.dockBgAlpha??0))),s=Math.round(o*100),c=Math.round(Number(F.dockRoundness??25)),l=F.dockShape||`custom`,u=[{hex:`#38bdf8`,name:`سماوي`},{hex:`#fbbf24`,name:`ذهبي`},{hex:`#34d399`,name:`زمردي`},{hex:`#a78bfa`,name:`بنفسجي`},{hex:`#fb7185`,name:`وردي`},{hex:`#ef4444`,name:`أحمر`},{hex:`#f97316`,name:`برتقالي`},{hex:`#e2e8f0`,name:`أبيض فضي`}],d={adaptive:`تكيّفي مع الخلفية`,app:`ديناميكي بلون التطبيقات`,custom:`يدوي بلون محدد`},f={custom:`تدرج حر (${c}%)`,sharp:`مستطيل حاد`,rounded:`مستطيل ناعم`,pill:`كبسولة بيضاوية`,circle:`دائري كامل`,chamfer:`معين مشطوف`,hexagon:`سداسي هندسي`,leaf:`ورقة مائلة`},p=[{id:`sharp`,label:`مستطيل حاد`},{id:`rounded`,label:`مستطيل ناعم`},{id:`pill`,label:`كبسولة`},{id:`circle`,label:`دائري كامل`},{id:`chamfer`,label:`مشطوف`},{id:`hexagon`,label:`سداسي`},{id:`leaf`,label:`ورقة مائلة`}],m=new Map(H.map(e=>[e.id,e])),h=(Array.isArray(F.dockOrder)&&F.dockOrder.length>0?F.dockOrder:nn).filter(e=>nn.includes(e)&&m.has(e));for(let e of nn)!h.includes(e)&&m.has(e)&&h.push(e);let g=h.map((e,t)=>{let n=m.get(e);return n?`
          <div class="settings-reorder-row">
            <div style="display:flex;align-items:center;gap:10px;min-width:0;">
              <span style="display:inline-flex;align-items:center;justify-content:center;width:28px;height:28px;border-radius:8px;background:${j(n.bg)};color:${j(n.color)};flex-shrink:0;">
                ${k(n.iconType)}
              </span>
              <span style="font-size:14px;font-weight:700;">${t+1}. ${j(n.name)}</span>
              <span style="font-size:12px;color:var(--text-muted);">${j(n.category||`مفضلة`)}</span>
            </div>
            <div class="settings-reorder-controls">
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-dock-app" data-app-id="${j(n.id)}" data-dir="prev" ${t===0?`disabled`:``}>يمين ▲</button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-dock-app" data-app-id="${j(n.id)}" data-dir="next" ${t===h.length-1?`disabled`:``}>يسار ▼</button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="remove-dock-app" data-app-id="${j(n.id)}">
                إزالة
              </button>
            </div>
          </div>
        `:``}).join(``),_=H.filter(e=>!h.includes(e.id)),v=_.length===0?`<div style="font-size:12.5px;color:var(--text-muted);">جميع التطبيقات المتوفرة مضافة حالياً إلى المفضلة.</div>`:`<div class="modal-tabs-strip">
            ${_.map(e=>`
                <button type="button" class="modal-tab-btn focusable" data-modal-action="add-dock-app" data-app-id="${j(e.id)}">
                  + إضافة ${j(e.name)}
                </button>
              `).join(``)}
          </div>`;Q=`
      <div class="settings-group-block">
        <div class="settings-group-title">عرض شريط التطبيقات المفضلة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.showAppDock===!1?``:`is-active`}" data-modal-action="toggle-app-dock">
            شريط التطبيقات: ${F.showAppDock===!1?`مخفي`:`ظاهر في الواجهة`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.openAppsGridOnDockDown===!1?``:`is-active`}" data-modal-action="toggle-apps-grid-on-dock-down">
            فتح درج التطبيقات عند النزول: ${F.openAppsGridOnDockDown===!1?`متوقف`:`مُفعّل`}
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
          <div class="settings-counter-pill">${F.dockSortByUsage===!1?`يدوي`:`حسب الاستعمال`}</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.dockSortByUsage===!1?``:`is-active`}" data-modal-action="toggle-dock-sort-by-usage">
            ترتيب حسب الاستعمال (افتراضي)
          </button>
        </div>
        <p style="font-size:12px;color:var(--text-muted);margin:6px 0 0;">عند التفعيل، تُرتَّب التطبيقات حسب كثرة الفتح (الأكثر استعمالاً أولاً). عند الإيقاف، يُستخدم الترتيب اليدوي.</p>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">شدة ولون وهج إطار التطبيقات (${d[i]})</div>
          <div class="settings-counter-pill">شدة الوهج: ${r}%</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${i===`adaptive`?`is-active`:``}" data-modal-action="set-dock-glow-mode" data-mode="adaptive">
            تكيّفي مع الخلفية
          </button>
          <button type="button" class="modal-tab-btn focusable ${i===`app`?`is-active`:``}" data-modal-action="set-dock-glow-mode" data-mode="app">
            ديناميكي بلون التطبيقات
          </button>
          <button type="button" class="modal-tab-btn focusable ${i===`custom`?`is-active`:``}" data-modal-action="set-dock-glow-mode" data-mode="custom">
            يدوي بلون محدد
          </button>
        </div>
        ${i===`custom`?`<div class="settings-color-row">
                ${u.map(e=>`
                    <button
                      type="button"
                      class="settings-color-swatch focusable ${a.toLowerCase()===e.hex?`is-active`:``}"
                      style="background:${e.hex};"
                      title="${e.name}"
                      aria-label="اختيار لون وهج ${e.name}"
                      data-modal-action="set-dock-glow-color"
                      data-color-hex="${e.hex}"
                    ></button>
                  `).join(``)}
                <label class="settings-color-picker-wrap">
                  <span>لون الوهج:</span>
                  <input type="color" id="dock-glow-color-picker" class="settings-color-input" value="${j(a)}" />
                </label>
              </div>`:`<div style="font-size:12px;color:var(--text-muted);">${i===`app`?`يتلوّن وهج كل بطاقة تطبيق تلقائياً حسب اللون المميز للتطبيق نفسه.`:`يتناغم الوهج مع اللون المستخرج من الخلفية الحالية.`}</div>`}
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-glow-down">تقليل الوهج (-20%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-glow-up">زيادة الوهج (+20%)</button>
          <button type="button" class="modal-tab-btn focusable ${r===0?`is-active`:``}" data-modal-action="dock-glow-set" data-glow="0">بدون وهج</button>
          <button type="button" class="modal-tab-btn focusable ${r>=40&&r<=55?`is-active`:``}" data-modal-action="dock-glow-set" data-glow="0.45">خفيف 45%</button>
          <button type="button" class="modal-tab-btn focusable ${r>=85&&r<=100?`is-active`:``}" data-modal-action="dock-glow-set" data-glow="0.9">متوسط 90%</button>
          <button type="button" class="modal-tab-btn focusable ${r>=130&&r<=150?`is-active`:``}" data-modal-action="dock-glow-set" data-glow="1.4">قوي 140%</button>
          <button type="button" class="modal-tab-btn focusable ${r>=170?`is-active`:``}" data-modal-action="dock-glow-set" data-glow="1.8">فائق 180%</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">شفافية خلفية شريط التطبيقات (من أقل درجة إلى أعتَم درجة)</div>
          <div class="settings-counter-pill">${s===0?`أقل درجة (شفاف 0%)`:s===100?`أعتَم درجة (100%)`:`عتامة الخلفية: ${s}%`}</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-bg-alpha-down">أقل عتامة (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-bg-alpha-up">أكثر عتامة (+10%)</button>
          <button type="button" class="modal-tab-btn focusable ${s===0?`is-active`:``}" data-modal-action="dock-bg-alpha-set" data-alpha="0">أقل درجة (شفاف 0%)</button>
          <button type="button" class="modal-tab-btn focusable ${s===25?`is-active`:``}" data-modal-action="dock-bg-alpha-set" data-alpha="0.25">خفيف 25%</button>
          <button type="button" class="modal-tab-btn focusable ${s===50?`is-active`:``}" data-modal-action="dock-bg-alpha-set" data-alpha="0.5">متوسط 50%</button>
          <button type="button" class="modal-tab-btn focusable ${s===75?`is-active`:``}" data-modal-action="dock-bg-alpha-set" data-alpha="0.75">داكن 75%</button>
          <button type="button" class="modal-tab-btn focusable ${s===95?`is-active`:``}" data-modal-action="dock-bg-alpha-set" data-alpha="0.95">أعتم 95%</button>
          <button type="button" class="modal-tab-btn focusable ${s===100?`is-active`:``}" data-modal-action="dock-bg-alpha-set" data-alpha="1">أعتَم درجة 100%</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">شكل أزرار التطبيقات (تدرج من مستطيل إلى دائري + أشكال هندسية)</div>
          <div class="settings-counter-pill">${f[l]||f.custom}</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-round-down">أقرب للمستطيل (-)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-round-up">أقرب للدائري (+)</button>
        </div>
        <div class="modal-tabs-strip">
          ${p.map(e=>`
              <button
                type="button"
                class="modal-tab-btn focusable ${l===e.id?`is-active`:``}"
                data-modal-action="set-dock-shape"
                data-shape="${e.id}"
              >
                ${e.label}
              </button>
            `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">ترتيب وإزالة التطبيقات المفضلة (${h.length})</div>
        <div class="settings-reorder-list">${g}</div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">إضافة إلى المفضلة أو إنشاء اختصار تطبيق جديد</div>
        ${v}
        <div class="settings-inline-form">
          <input
            type="text"
            id="custom-app-name-input"
            class="settings-text-input focusable"
            placeholder="اسم التطبيق المراد إضافته (مثال: شاهد أطفال، Kodi)..."
            value="${j(F.draftCustomAppName||``)}"
          />
          <select id="custom-app-icon-select" class="settings-select-input focusable" aria-label="أيقونة التطبيق">
            <option value="play" ${F.draftCustomAppIcon===`play`?`selected`:``}>تشغيل فيديو</option>
            <option value="tv" ${F.draftCustomAppIcon===`tv`?`selected`:``}>بث وقنوات</option>
            <option value="film" ${F.draftCustomAppIcon===`film`?`selected`:``}>أفلام وسينما</option>
            <option value="music" ${F.draftCustomAppIcon===`music`?`selected`:``}>صوتيات</option>
            <option value="trophy" ${F.draftCustomAppIcon===`trophy`?`selected`:``}>رياضة</option>
            <option value="book" ${F.draftCustomAppIcon===`book`?`selected`:``}>محتوى ديني</option>
            <option value="globe" ${F.draftCustomAppIcon===`globe`?`selected`:``}>أخبار وويب</option>
          </select>
          <select id="custom-app-color-select" class="settings-select-input focusable" aria-label="لون بطاقة التطبيق">
            <option value="blue" ${F.draftCustomAppColor===`blue`?`selected`:``}>أزرق ليلي</option>
            <option value="emerald" ${F.draftCustomAppColor===`emerald`?`selected`:``}>زمردي</option>
            <option value="crimson" ${F.draftCustomAppColor===`crimson`?`selected`:``}>ياقوتي</option>
            <option value="violet" ${F.draftCustomAppColor===`violet`?`selected`:``}>بنفسجي</option>
            <option value="amber" ${F.draftCustomAppColor===`amber`?`selected`:``}>ذهبي داكن</option>
          </select>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="add-custom-dock-app">
            + إضافة للمفضلة
          </button>
        </div>
      </div>
    `,F.experimentalMode===!0&&(Q+=`
      <div class="settings-group-block">
        <div class="settings-group-title">الوضع التجريبي — خيارات البطاقات</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.expShowAppNames===!1?``:`is-active`}" data-modal-action="toggle-exp-show-names">
            اسم التطبيق: ${F.expShowAppNames===!1?`مخفي`:`ظاهر`}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="cycle-exp-focus-effect">
            تأثير التركيز: ${{none:`بدون تأثير`,shadow:`ظل ساقط`,glow:`وهج مضيء`}[F.expFocusEffect]||`وهج مضيء`}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="cycle-exp-glow-shape">
            شكل الوهج: ${{static:`ثابت`,"pulse-fast":`نبض سريع`,breathe:`تنفس هادئ`,border:`إطار متحرك`}[F.expGlowShape]||`تنفس هادئ`}
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-scale-down">حجم -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-scale-up">حجم + (${Math.round((F.expCardScale||1.08)*100)}%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-gap-down">مسافة -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-gap-up">مسافة + (${F.expCardGap||12}px)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-radius-down">استدارة -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-radius-up">استدارة + (${F.expCardRadius||16}px)</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-glow-spread-down">انتشار وهج -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-glow-spread-up">انتشار وهج + (${F.expGlowSpread??18}px)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-glow-opacity-down">قوة الوهج -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-glow-opacity-up">قوة الوهج + (${Math.round((F.expGlowOpacity??.85)*100)}%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="cycle-exp-glow-color">لون الوهج: ${F.expGlowColorMode===`unified`?`موحد`:`ديناميكي`}</button>
        </div>
      </div>
      `)}else if(Z.id===`infobar`){let e=[{id:`prayer`,label:`الصلاة القادمة والإقامة`},{id:`islamicEvents`,label:`المناسبات الدينية القادمة (رمضان والأعياد)`},{id:`match`,label:`المباراة القادمة لفرقك`},{id:`notes`,label:`المذكرة والمهام`},{id:`birthdays`,label:`أعياد الميلاد القادمة (بالعداد)`},{id:`nationalEvents`,label:`المناسبات الوطنية`},{id:`globalEvents`,label:`المناسبات العالمية`},{id:`weather`,label:`حالة الطقس الحالية`}],t=[`المكان الأول (يمين)`,`المكان الثاني (الوسط)`,`المكان الثالث (يسار)`],n=dn.map((n,r)=>{let i=n.visible!==!1,a=e.map(e=>`<option value="${e.id}" ${n.type===e.id?`selected`:``}>${e.label}</option>`).join(``);return`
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
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-info-slot" data-slot-idx="${r}" data-dir="next" ${r===dn.length-1?`disabled`:``}>يسار ▼</button>
              <button type="button" class="settings-mini-btn focusable ${i?`is-active`:``}" data-modal-action="toggle-info-slot-visibility" data-slot-idx="${r}">
                ${i?`ظاهرة`:`مخفية`}
              </button>
            </div>
          </div>
        `}).join(``);Q=`
      <div class="settings-group-block">
        <div class="settings-group-title">إظهار شريط المعلومات المختصر (فوق الشريط المتحرك)</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.showCompactBar===!1?``:`is-active`}" data-modal-action="toggle-compact-bar">
            شريط المعلومات: ${F.showCompactBar===!1?`مخفي`:`ظاهر`}
          </button>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">شفافية شريط المعلومات (الشاشة الرئيسية)</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="compact-bar-alpha-down">شفافية أعلى (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="compact-bar-alpha-up">عتامة أعلى (+10%)</button>
          <span class="settings-counter-pill">العتامة: ${F.compactBarNoBlur?`0%`:Math.round((F.compactBarAlpha??.78)*100)+`%`}</span>
          <button type="button" class="modal-tab-btn focusable ${F.compactBarNoBlur?`is-active`:``}" data-modal-action="toggle-compact-bar-noblur">
            شفافية كاملة بدون ضبابية: ${F.compactBarNoBlur?`مُفعّل`:`متوقف`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.compactBarGlass?`is-active`:``}" data-modal-action="toggle-compact-bar-glass">
            نمط زجاجي (مثل شاشة التوقف): ${F.compactBarGlass?`مُفعّل`:`متوقف`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.compactBarDividers===!1?``:`is-active`}" data-modal-action="toggle-compact-bar-dividers">
            الخطوط الفاصلة بين الخانات الثلاث: ${F.compactBarDividers===!1?`متوقف`:`مُفعّل`}
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="compact-bar-color-pull-down">نسبة سحب اللون (-10%)</button>
          <button type="button" class="modal-tab-btn focusable ${Math.round((F.compactBarColorPull??1)*100)===100?`is-active`:``}" data-modal-action="compact-bar-color-pull-reset">طبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="compact-bar-color-pull-up">نسبة سحب اللون (+10%)</button>
          <span class="settings-counter-pill">سحب لون الشريط: ${Math.round((F.compactBarColorPull??1)*100)}%</span>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">تبديل أماكن الخانات الـ 3 واستبدال كل معلومة وإظهارها أو إخفائها</div>
        <div class="settings-reorder-list">${n}</div>
      </div>
    `}else if(Z.id===`ticker`){let e=Number(F.tickerSpeed||45),t=Math.round(nr*100),n=Math.round(tr*100),r=F.tickerNoBlur?0:n,i=100-r,a=F.tickerSections||{markets:!0,localNews:!0,worldNews:!0,techNews:!0,sportsNews:!0},o=Array.isArray(F.forexItems)&&F.forexItems.length>0?F.forexItems:w,s=new Map((Array.isArray(at)?at:[]).map(e=>[e.id||e.label,e])),c=ut.currencyCode||`ILS`,l=ut.currencyName||`العملة المحلية`,u=ut.currencySymbol||c,d=F.draftForexBase||`USD`,p=F.draftForexQuote||c,m=f.map(e=>`<option value="${e.code}" ${e.code===d?`selected`:``}>${j(e.name)} (${e.code})</option>`).join(``),h=f.map(e=>`<option value="${e.code}" ${e.code===p?`selected`:``}>${j(e.name)} (${e.code})</option>`).join(``),g=[{key:`markets`,label:`الأسواق والفوركس والعملات`},{key:`localNews`,label:`الأخبار المحلية (${j(ut.name)})`},{key:`worldNews`,label:`الأخبار العالمية`},{key:`techNews`,label:`الأخبار التقنية`},{key:`sportsNews`,label:`أخبار الرياضة`}],_=o.map((e,t)=>{let n=s.get(e.id)||s.get(e.label),r=n?.value||e.value||`مباشر`,i=n?.delta||e.delta||``;return`
          <div class="settings-reorder-row">
            <div style="display:flex;align-items:center;gap:10px;min-width:0;flex-wrap:wrap;">
              <span style="font-size:14px;font-weight:700;">${t+1}. ${j(e.label)}</span>
              <span style="font-size:12.5px;color:var(--accent-color);font-weight:700;">${j(r)}</span>
              ${i?`<span style="font-size:12px;color:var(--text-muted);">${j(i)}</span>`:``}
            </div>
            <button type="button" class="settings-mini-btn focusable" data-modal-action="remove-forex-item" data-item-id="${j(e.id)}">
              إزالة
            </button>
          </div>
        `}).join(``);Q=`
      <div class="settings-group-block">
        <div class="settings-group-title">إظهار الشريط المتحرك وسرعة الحركة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.showTickerBar===!1?``:`is-active`}" data-modal-action="toggle-ticker-bar">
            الشريط المتحرك: ${F.showTickerBar===!1?`مخفي`:`ظاهر`}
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
            ${F.tickerNoBlur?`الشفافية: 100% · العتامة: 0% (بدون ضبابية)`:`العتامة: ${r}% · الشفافية: ${i}%`}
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
          <button type="button" class="modal-tab-btn focusable ${!F.tickerNoBlur&&n<=45?`is-active`:``}" data-modal-action="ticker-alpha-set" data-alpha="0.38">زجاجي 38%</button>
          <button type="button" class="modal-tab-btn focusable ${!F.tickerNoBlur&&n>=70&&n<=82?`is-active`:``}" data-modal-action="ticker-alpha-set" data-alpha="0.76">قياسي 76%</button>
          <button type="button" class="modal-tab-btn focusable ${!F.tickerNoBlur&&n>=88?`is-active`:``}" data-modal-action="ticker-alpha-set" data-alpha="0.92">واضح 92%</button>
          <button type="button" class="modal-tab-btn focusable ${F.tickerNoBlur?`is-active`:``}" data-modal-action="toggle-ticker-noblur">
            شفافية كاملة بدون ضبابية (الخط والإطار فقط): ${F.tickerNoBlur?`مُفعّل`:`متوقف`}
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.tickerAdaptiveColor===!1?``:`is-active`}" data-modal-action="toggle-ticker-adaptive-color">
            اللون المتكيف (من الخلفية): ${F.tickerAdaptiveColor===!1?`متوقف`:`مُفعّل`}
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="ticker-color-pull-down">نسبة سحب اللون (-10%)</button>
          <button type="button" class="modal-tab-btn focusable ${Math.round((F.tickerColorPull??1)*100)===100?`is-active`:``}" data-modal-action="ticker-color-pull-reset">طبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="ticker-color-pull-up">نسبة سحب اللون (+10%)</button>
          <span class="settings-counter-pill">سحب لون الشريط: ${Math.round((F.tickerColorPull??1)*100)}%</span>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="color-pull-down">تقليل سحب اللون (-10%)</button>
          <button type="button" class="modal-tab-btn focusable ${Math.round((F.colorPullDegree??1)*100)===100?`is-active`:``}" data-modal-action="color-pull-reset">طبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="color-pull-up">زيادة سحب اللون (+10%)</button>
          <span class="settings-counter-pill">الدرجة: ${Math.round((F.colorPullDegree??1)*100)}%</span>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">المحتوى المعروض داخل الشريط المتحرك (اختر ما تريد دمجه)</div>
        <div class="modal-tabs-strip">
          ${g.map(e=>`
              <button
                type="button"
                class="modal-tab-btn focusable ${a[e.key]?`is-active`:``}"
                data-modal-action="toggle-ticker-section"
                data-section="${e.key}"
              >
                ${e.label}
              </button>
            `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">الفوركس والعملة المحلية (${j(l)} · ${j(c)} ${j(u)})</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="add-local-forex-pairs">
            + إضافة أزواج ${j(l)} (${j(c)}) مقابل العملات المشهورة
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
          ${C.map(e=>{let t=o.some(t=>t.id===e.id);return`
              <button
                type="button"
                class="modal-tab-btn focusable ${t?`is-active`:``}"
                data-modal-action="toggle-forex-commodity"
                data-item-id="${e.id}"
              >
                ${t?`✓ `:`+ `}${j(e.label)}
              </button>
            `}).join(``)}
        </div>
        <div class="settings-reorder-list">${_||`<div style="font-size:13px;color:var(--text-muted);padding:4px 2px;">لا توجد أزواج مضافة حالياً</div>`}</div>
      </div>
    `}else if(Z.id===`fonts`){let e=F.fontUi||`tajawal`,t=F.fontSacred||`amiri`,n=F.fontClock||`tajawal`,r=Math.round(Number(F.fontScale??1)*100),i=Number(F.fontWeightMode??400),a=S.find(t=>t.id===e)||S[0],o=d.find(e=>e.id===t)||d[0],s=m.find(e=>e.id===n)||m[0];Q=`
      <div class="settings-group-block">
        <div class="settings-group-title">معاينة حيّة للخطوط المختارة</div>
        <div class="font-preview-card">
          <div style="font-family:${a.css};font-size:${Math.round(r/100*16)}px;font-weight:${Math.max(500,i)};color:var(--text-primary);">
            نموذج خط الواجهة: ${j(q.cityName)} · مواقيت الصلاة والأخبار العاجلة
          </div>
          <div style="font-family:${o.css};font-size:${Math.round(r/100*20)}px;color:var(--text-primary);line-height:1.8;">
            ${N(`﴿وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ﴾`)}
          </div>
          <div style="display:flex;align-items:center;justify-content:space-between;gap:12px;">
            <span style="font-size:12.5px;color:var(--text-muted);">خط الساعة الرئيسية وشاشة التوقف:</span>
            <span style="font-family:${s.css};font-size:28px;font-weight:700;color:var(--accent-color);font-variant-numeric:tabular-nums;" dir="ltr">
              ${j(G||`12:45`)}
            </span>
          </div>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">1. خط الواجهة العام (القوائم، البطاقات، الشريط العلوي والمتحرك)</div>
        <div class="font-option-grid">
          ${S.map(t=>`
            <button
              type="button"
              class="font-option-btn focusable ${e===t.id?`is-active`:``}"
              style="font-family:${t.css};"
              data-modal-action="set-font-ui"
              data-font-id="${t.id}"
            >
              <span style="font-size:14px;font-weight:700;">${j(t.label)}</span>
              <span style="font-size:12px;color:var(--text-secondary);">${j(t.sample)}</span>
            </button>
          `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">2. خط الآيات القرآنية والأحاديث والمصحف</div>
        <div class="font-option-grid">
          ${d.map(e=>`
            <button
              type="button"
              class="font-option-btn focusable ${t===e.id?`is-active`:``}"
              style="font-family:${e.css};"
              data-modal-action="set-font-sacred"
              data-font-id="${e.id}"
            >
              <span style="font-size:14px;font-weight:700;">${j(e.label)}</span>
              <span style="font-size:13.5px;color:var(--accent-color);">${j(e.sample)}</span>
            </button>
          `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">3. خط الساعة الرئيسية وشاشة التوقف</div>
        <div class="modal-tabs-strip">
          ${m.map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${n===e.id?`is-active`:``}"
              style="font-family:${e.css};"
              data-modal-action="set-font-clock"
              data-font-id="${e.id}"
            >
              ${j(e.label)}
            </button>
          `).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">4. حجم وسماكة الخط العام</div>
          <div class="settings-counter-pill">الحجم: ${r}% · السماكة: ${i}</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="font-scale-down">تصغير الخط (-5%)</button>
          <button type="button" class="modal-tab-btn focusable ${r===100?`is-active`:``}" data-modal-action="font-scale-reset">الحجم القياسي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="font-scale-up">تكبير الخط (+5%) · حد 125%</button>
          <button type="button" class="modal-tab-btn focusable ${i===400?`is-active`:``}" data-modal-action="set-font-weight" data-weight="400">وزن عادي</button>
          <button type="button" class="modal-tab-btn focusable ${i===500?`is-active`:``}" data-modal-action="set-font-weight" data-weight="500">وزن متوسط</button>
          <button type="button" class="modal-tab-btn focusable ${i===700?`is-active`:``}" data-modal-action="set-font-weight" data-weight="700">وزن سميك</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="reset-fonts">استعادة الافتراضي</button>
        </div>
      </div>
    `}else if(Z.id===`radioWorship`){let e=K.find(e=>e.id===F.radioStationId)||K[0]||o[0],t=Math.round(Number(F.radioVolume??.8)*100),n=F.radioPlaybackScope||`both`,r=F.radioCatalogTab||`general`,i=String(F.radioSearchQuery||``).trim().toLowerCase(),a=Array.isArray(F.favoriteRadioIds)?F.favoriteRadioIds:[],s=K.filter(e=>e.group===`general`),l=K.filter(e=>e.group===`local`),u=K.filter(e=>e.group===`reciters`),d=K.filter(e=>e.group===`custom`),f=K.filter(e=>a.includes(e.id)),p=s;i?p=K.filter(e=>String(e.name||``).toLowerCase().includes(i)||String(e.city||``).toLowerCase().includes(i)||String(e.category||``).toLowerCase().includes(i)):r===`local`?p=l:r===`reciters`?p=u:r===`favorites`&&(p=[...f,...d.filter(e=>!a.includes(e.id))]);let m=[{id:`both`,label:`في الرئيسية وشاشة التوقف معاً`},{id:`screensaver`,label:`في شاشة التوقف فقط`},{id:`main`,label:`في الشاشة الرئيسية فقط`},{id:`off`,label:`إيقاف الإذاعة`}],h=F.adhanEnabled===!1?`off`:F.adhanScope||`both`;F.adhanAutoPlay;let _=F.adhanPlayMode===`snippet`?`snippet`:`full`,v=Number(F.adhanSnippetSeconds??25),x=!!F.adhanReminderEnabled,S=Number(F.adhanReminderMinutes??10),C=!!F.adhanReminderSound,w=!!F.adhanDuaEnabled,T=Math.round(Number(F.adhanVolume??.8)*100),E=Math.round(Number(F.adhanDuckLevel??.1)*100),D=F.selectedAdhanId||y[0].id,ee=y.find(e=>e.id===D)||y[0],O=F.selectedFajrAdhanId||b[0].id,te=b.find(e=>e.id===O)||b[0],k=String(F.prayerMethod||`auto`),A=g(q.countryCode||`PS`),ne=c.find(e=>e.id===String(A.method||3))||c[1],M=c.find(e=>e.id===k)||c[0],N=k===`auto`?`تلقائي: ${ne.label}`:M.label,re=F.adhanPrayerModes&&typeof F.adhanPrayerModes==`object`?F.adhanPrayerModes:{fajr:`full`,dhuhr:`full`,asr:`full`,maghrib:`full`,isha:`full`},ie=[{id:`fajr`,label:`الفجر`},{id:`dhuhr`,label:`الظهر`},{id:`asr`,label:`العصر`},{id:`maghrib`,label:`المغرب`},{id:`isha`,label:`العشاء`}],P={full:`كامل`,snippet:`مقطع`,silent:`صامت`,off:`إيقاف`},ae=F.prayerOffsets&&typeof F.prayerOffsets==`object`?F.prayerOffsets:{fajr:0,sunrise:0,dhuhr:0,asr:0,maghrib:0,isha:0},R=[{id:`fajr`,label:`الفجر`},{id:`sunrise`,label:`الشروق`},{id:`dhuhr`,label:`الظهر`},{id:`asr`,label:`العصر`},{id:`maghrib`,label:`المغرب`},{id:`isha`,label:`العشاء`}],z=R.some(e=>Number(ae[e.id]||0)!==0),B=Array.isArray(F.adhanHistoryLog)?F.adhanHistoryLog:[],V=String(F.adhanSubPanel||`main`),oe=p.length===0?`<div style="font-size:13px;color:var(--text-muted);padding:8px 2px;">
            ${r===`favorites`?`لم تضف إذاعات لقائمتك المفضلة بعد — اضغط "☆ مفضلة" بجانب أي إذاعة أو قارئ لإضافته هنا.`:`لا توجد محطات مطابقة لبحثك — جرّب كلمة أخرى أو اضغط جلب محطات البلد/القرّاء.`}
          </div>`:`<div class="radio-station-compact-list">
            ${p.map(t=>{let n=t.id===e.id,r=n&&F.radioPlaying,i=a.includes(t.id);return`
                  <div class="radio-station-compact-card ${n?`is-active`:``}">
                    <div style="display:flex;flex-direction:column;gap:2px;min-width:0;flex:1;">
                      <span style="font-size:13.5px;font-weight:700;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">
                        ${j(t.name)}
                      </span>
                      <span style="font-size:11.5px;color:var(--text-muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">
                        ${j(t.city)} · ${j(t.category)}
                      </span>
                    </div>
                    <div style="display:flex;align-items:center;gap:5px;flex-shrink:0;">
                      <button
                        type="button"
                        class="settings-mini-btn focusable ${n?`is-active`:``}"
                        data-modal-action="select-radio-station"
                        data-station-id="${j(t.id)}"
                      >
                        ${r?`يبث الآن`:n?`مختارة`:`تشغيل`}
                      </button>
                      <button
                        type="button"
                        class="settings-mini-btn focusable ${i?`is-active`:``}"
                        data-modal-action="toggle-radio-favorite"
                        data-station-id="${j(t.id)}"
                        title="إضافة أو إزالة من قائمتي المفضلة"
                      >
                        ${i?`★`:`☆`}
                      </button>
                    </div>
                  </div>
                `}).join(``)}
          </div>`;Q=`
      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">1. مشغّل الإذاعة المباشرة (الزر العلوي للتشغيل والإيقاف السريع)</div>
          <div class="settings-counter-pill">${j(e.name)} · ${j(nt)} · ${t}%</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${F.radioPlaying?`is-active`:``}" data-modal-action="toggle-radio">
            ${F.radioPlaying?`إيقاف البث الآن`:`تشغيل المحطة المختارة`}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="radio-vol-down">خفض الصوت (-15%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="radio-vol-up">رفع الصوت (+15%)</button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">أين تعمل الإذاعة تلقائياً:</div>
        <div class="modal-tabs-strip">
          ${m.map(e=>`
              <button
                type="button"
                class="modal-tab-btn focusable ${n===e.id?`is-active`:``}"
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
          <div class="settings-group-title">2. الإذاعات المحلية لـ ${j(q.countryName)} وقرّاء القرآن المشهورون</div>
          <div class="settings-counter-pill">إجمالي المتاح: ${K.length} محطة وقارئ</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${r===`general`&&!i?`is-active`:``}" data-modal-action="set-radio-catalog-tab" data-tab="general">
            الإذاعات العامة والقرآنية (${s.length})
          </button>
          <button type="button" class="modal-tab-btn focusable ${r===`local`&&!i?`is-active`:``}" data-modal-action="set-radio-catalog-tab" data-tab="local">
            إذاعات ${j(q.countryName)} (${l.length})
          </button>
          <button type="button" class="modal-tab-btn focusable ${r===`reciters`&&!i?`is-active`:``}" data-modal-action="set-radio-catalog-tab" data-tab="reciters">
            قرّاء القرآن المشهورون (${u.length})
          </button>
          <button type="button" class="modal-tab-btn focusable ${r===`favorites`&&!i?`is-active`:``}" data-modal-action="set-radio-catalog-tab" data-tab="favorites">
            قائمتي المفضلة (${f.length})
          </button>
        </div>
        <div class="settings-inline-form">
          <input
            type="text"
            id="radio-search-input"
            class="settings-text-input focusable"
            placeholder="ابحث عن قارئ أو إذاعة محلية..."
            value="${j(F.radioSearchQuery||``)}"
          />
          <button type="button" class="modal-tab-btn focusable" data-modal-action="load-more-local-radios">
            جلب محليات ${j(q.countryName)}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="load-all-reciters">
            توسيع قائمة القراء (177+)
          </button>
        </div>
        ${oe}
        <div class="settings-inline-form" style="margin-top:4px;">
          <input
            type="text"
            id="custom-radio-name-input"
            class="settings-text-input focusable"
            placeholder="اسم إذاعة جديدة تريد إضافتها..."
            value="${j(F.draftCustomRadioName||``)}"
          />
          <input
            type="text"
            id="custom-radio-url-input"
            class="settings-text-input focusable"
            placeholder="رابط البث المباشر (https://...)"
            value="${j(F.draftCustomRadioUrl||``)}"
          />
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="add-custom-radio">
            + إضافة إذاعة
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">3. الأذان والصلاة (مربوط بدقة بموقع: ${j(q.cityName)} · ${j(q.countryName)})</div>
          <div class="settings-counter-pill">
            ${h===`off`?`متوقف`:`يعمل · التالي: ${L.prayer.name} ${j(L.prayer.adhan)}`} · ${j(G)} · ${ct?`الصوت التلقائي جاهز`:`اضغط أي زر لتفعيل الصوت`}
          </div>
        </div>

        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${V===`main`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="main">
            الإعدادات الأساسية
          </button>
          <button type="button" class="modal-tab-btn focusable ${V===`prayers`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="prayers">
            الصلوات الخمس
          </button>
          <button type="button" class="modal-tab-btn focusable ${V===`muezzin`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="muezzin">
            صوت المؤذن (${y.length})
          </button>
          <button type="button" class="modal-tab-btn focusable ${V===`fajr`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="fajr">
            صوت أذان الفجر
          </button>
          <button type="button" class="modal-tab-btn focusable ${V===`method`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="method">
            طريقة الحساب
          </button>
          <button type="button" class="modal-tab-btn focusable ${V===`adjust`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="adjust">
            تعديل الأوقات${z?` (معدّل)`:``}
          </button>
          <button type="button" class="modal-tab-btn focusable ${V===`log`?`is-active`:``}" data-modal-action="set-adhan-subpanel" data-subpanel="log">
            سجل الأذان (${B.length})
          </button>
        </div>

        ${V===`prayers`?`
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
              <span style="font-size:12.5px;color:var(--text-secondary);">اضغط على أي صلاة لتبديل وضعها (كامل ← مقطع ← صامت ← إيقاف):</span>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="set-all-prayers-full">
                الصلوات الخمس: الأذان كاملاً
              </button>
            </div>
            <div class="modal-tabs-strip">
              ${ie.map(e=>{let t=re[e.id]||`full`;return`
                  <button
                    type="button"
                    class="modal-tab-btn focusable ${t===`off`?``:`is-active`}"
                    data-modal-action="cycle-adhan-prayer-mode"
                    data-prayer-id="${e.id}"
                  >
                    ${e.label}: ${P[t]||`كامل`}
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
          `:V===`muezzin`?`
            <div style="font-size:12.5px;color:var(--text-secondary);">صوت المؤذن (أذان ويكيميديا كومنز والشيخ أحمد الحداد في رأس القائمة):</div>
            <div class="radio-station-compact-list" style="max-height:250px;">
              ${y.map(e=>`
                <button
                  type="button"
                  class="radio-station-compact-card focusable ${D===e.id?`is-active`:``}"
                  data-modal-action="select-adhan-voice"
                  data-adhan-id="${e.id}"
                >
                  <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                    <span style="font-size:13px;font-weight:700;">${j(e.name)}</span>
                    <span style="font-size:11.5px;color:var(--text-muted);">${j(e.muezzin)} · ${j(e.city)}</span>
                  </div>
                  <span class="radio-status-badge">${D===e.id?`مختار`:`اختيار`}</span>
                </button>
              `).join(``)}
            </div>
          `:V===`fajr`?`
            <div style="font-size:12.5px;color:var(--text-secondary);">صوت أذان الفجر (مخصص لنداء «الصلاة خير من النوم» عند صلاة الفجر):</div>
            <div class="radio-station-compact-list" style="max-height:240px;">
              ${b.map(e=>`
                <button
                  type="button"
                  class="radio-station-compact-card focusable ${O===e.id?`is-active`:``}"
                  data-modal-action="select-fajr-adhan-voice"
                  data-adhan-id="${e.id}"
                >
                  <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                    <span style="font-size:13px;font-weight:700;">${j(e.name)}</span>
                    <span style="font-size:11.5px;color:var(--text-muted);">${j(e.muezzin)} · ${j(e.city)}</span>
                  </div>
                  <span class="radio-status-badge">${O===e.id?`مختار`:`اختيار`}</span>
                </button>
              `).join(``)}
            </div>
          `:V===`method`?`
            <div style="font-size:12.5px;color:var(--text-secondary);">طريقة الحساب لمواقيت الصلاة (الحالية: ${j(N)}):</div>
            <div class="radio-station-compact-list" style="max-height:250px;">
              ${c.map(e=>{let t=e.id===`auto`?`تلقائي: ${ne.label}`:e.label;return`
                <button
                  type="button"
                  class="radio-station-compact-card focusable ${k===e.id?`is-active`:``}"
                  data-modal-action="set-prayer-method"
                  data-method-id="${e.id}"
                >
                  <span style="font-size:13.5px;font-weight:700;">${j(t)}</span>
                  <span class="radio-status-badge">${k===e.id?`مختارة`:`اختيار`}</span>
                </button>
              `}).join(``)}
            </div>
          `:V===`adjust`?`
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
              <span style="font-size:12.5px;color:var(--text-secondary);">تعديل الأوقات يدوياً بالدقائق (لتطابق مسجدك المحلي بدقة تامة):</span>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="reset-prayer-offsets">
                بدون تعديل (تصفير الكل)
              </button>
            </div>
            <div class="radio-station-compact-list" style="max-height:245px;">
              ${R.map(e=>{let t=Number(ae[e.id]||0),n=(I?.prayers||[]).find(t=>t.id===e.id)?.adhan||``,r=t===0?`0 د`:t>0?`+${t} د`:`${t} د`;return`
                  <div class="radio-station-compact-card">
                    <div style="display:flex;flex-direction:column;gap:2px;">
                      <span style="font-size:13.5px;font-weight:700;">${e.label} (${j(n)})</span>
                      <span style="font-size:11.5px;color:var(--text-muted);">التعديل: ${r}</span>
                    </div>
                    <div style="display:flex;align-items:center;gap:6px;">
                      <button type="button" class="settings-mini-btn focusable" data-modal-action="adjust-prayer-offset" data-prayer-id="${e.id}" data-delta="-1">-1 د</button>
                      <button type="button" class="settings-mini-btn focusable" data-modal-action="adjust-prayer-offset" data-prayer-id="${e.id}" data-delta="1">+1 د</button>
                    </div>
                  </div>
                `}).join(``)}
            </div>
          `:V===`log`?`
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
              <span style="font-size:12.5px;color:var(--text-secondary);">سجل الأذان (آخر عشرة أذانات وما حدث في كل منها):</span>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="clear-adhan-log">مسح السجل</button>
            </div>
            ${B.length===0?`<div style="font-size:13px;color:var(--text-muted);padding:10px 4px;">لا توجد أذانات مسجلة بعد — يمكنك الضغط على «تجربة الأذان الآن» للتحقق والتسجيل.</div>`:`<div class="radio-station-compact-list" style="max-height:245px;">
                    ${B.map(e=>`
                      <div class="radio-station-compact-card">
                        <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                          <span style="font-size:13px;font-weight:700;">${j(e.prayerName)} (${j(e.scheduledTime)}) · ${j(e.cityName)}</span>
                          <span style="font-size:11.5px;color:var(--text-muted);">${j(e.timeLabel)} · ${j(e.modeLabel)} · ${j(e.voiceName||``)}</span>
                        </div>
                        <span class="radio-status-badge">${j(e.statusText)}</span>
                      </div>
                    `).join(``)}
                  </div>`}
          `:`
            <div style="font-size:12.5px;color:var(--text-secondary);">موضع وحالة تشغيل الأذان عند دخول الوقت:</div>
            <div class="modal-tabs-strip">
              <button type="button" class="modal-tab-btn focusable ${h===`both`?`is-active`:``}" data-modal-action="set-adhan-scope" data-scope="both">
                في الرئيسية وشاشة التوقف معاً
              </button>
              <button type="button" class="modal-tab-btn focusable ${h===`screensaver`?`is-active`:``}" data-modal-action="set-adhan-scope" data-scope="screensaver">
                في شاشة التوقف فقط
              </button>
              <button type="button" class="modal-tab-btn focusable ${h===`main`?`is-active`:``}" data-modal-action="set-adhan-scope" data-scope="main">
                في الشاشة الرئيسية فقط
              </button>
              <button type="button" class="modal-tab-btn focusable ${h===`off`?`is-active`:``}" data-modal-action="set-adhan-scope" data-scope="off">
                إيقاف الأذان
              </button>
            </div>

            <div style="font-size:12.5px;color:var(--text-secondary);">طريقة التشغيل عند دخول الوقت (لكل الصلوات الخمس):</div>
            <div class="onboarding-hint" style="margin-bottom:4px;">
              يشغّل الأذان تلقائياً عند دخول الوقت. إذا منع المتصفح أو النظام التشغيل التلقائي قبل أي لمسة على الشاشة فسيظهر إشعار بزر تشغيل — اضغط أي زر مرة واحدة بعد التشغيل لتفعيل الصوت تلقائياً لبقية الأوقات.
            </div>

            <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
              <span style="font-size:12.5px;color:var(--text-secondary);">مستوى صوت الأذان (${T}%) وحد الصوت عند الأذان (${E===0?`كتم الصوت`:`${E}%`}):</span>
              <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
                <button type="button" class="settings-mini-btn focusable" data-modal-action="adhan-vol-down">صوت الأذان -10%</button>
                <button type="button" class="settings-mini-btn focusable" data-modal-action="adhan-vol-up">صوت الأذان +10%</button>
                ${[0,10,20,30].map(e=>`
                  <button type="button" class="settings-mini-btn focusable ${E===e?`is-active`:``}" data-modal-action="set-adhan-duck" data-pct="${e}">
                    حد الصوت: ${e===0?`كتم`:`${e}%`}
                  </button>
                `).join(``)}
              </div>
            </div>

            <div style="font-size:12.5px;color:var(--text-secondary);">تذكير قبل الأذان ودعاء بعد الأذان:</div>
            <div class="modal-tabs-strip">
              <button type="button" class="modal-tab-btn focusable ${x?`is-active`:``}" data-modal-action="toggle-adhan-reminder">
                تذكير قبل الأذان: ${x?`قبل ${S} د`:`متوقف`}
              </button>
              ${[5,10,15,20,30].map(e=>`
                <button type="button" class="modal-tab-btn focusable ${S===e?`is-active`:``}" data-modal-action="set-adhan-reminder-min" data-min="${e}">
                  ${e} د
                </button>
              `).join(``)}
              <button type="button" class="modal-tab-btn focusable ${C?``:`is-active`}" data-modal-action="toggle-adhan-reminder-sound">
                التذكير: ${C?`شريط + نغمة تنبيه`:`شريط على الشاشة فقط`}
              </button>
              <button type="button" class="modal-tab-btn focusable ${w?`is-active`:``}" data-modal-action="toggle-adhan-dua">
                دعاء بعد الأذان: ${w?`مُفعّل`:`متوقف`}
              </button>
            </div>

            <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;margin-top:4px;">
              <span style="font-size:12.5px;color:var(--text-secondary);">
                المؤذن: ${j(ee.name)} · الفجر: ${j(te.name)} · الحساب: ${j(N)}
              </span>
              <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
                <button type="button" class="modal-tab-btn focusable ${ot?`is-active`:``}" data-modal-action="${ot?`stop-adhan`:`test-adhan`}">
                  ${ot?`إيقاف التجربة (${j(st)})`:`تجربة الأذان الآن`}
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
              ${y.map(e=>`
                <button
                  type="button"
                  class="radio-station-compact-card focusable ${D===e.id?`is-active`:``}"
                  data-modal-action="select-adhan-voice"
                  data-adhan-id="${e.id}"
                >
                  <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                    <span style="font-size:13px;font-weight:700;">${j(e.name)}</span>
                    <span style="font-size:11.5px;color:var(--text-muted);">${j(e.muezzin)} · ${j(e.city)}</span>
                  </div>
                  <span class="radio-status-badge">${D===e.id?`مختار`:`اختيار`}</span>
                </button>
              `).join(``)}
            </div>
          `}
      </div>
    `}else if(Z.id===`notifications`){let e=F.notificationsEnabled!==!1,t=Number(F.notifLeadDays??1),n=Number(F.notifLeadHours??0),r=Number(F.notifRepeatCount??2),i=Number(F.notifRepeatEveryMinutes??30),a=Number(F.notifTasksReminderHour??20),o=!!F.notifQuietEnabled,s=Number(F.notifQuietStart??23),c=Number(F.notifQuietEnd??7),l=F.notifSound!==!1,u=[{flag:`notifTasks`,label:`⏰ التذكيرات والمهام اليومية`,active:F.notifTasks!==!1},{flag:`notifBirthdays`,label:`🎂 أعياد الميلاد القادمة`,active:F.notifBirthdays!==!1},{flag:`notifNational`,label:`🏳️ المناسبات الوطنية`,active:F.notifNational!==!1},{flag:`notifGlobal`,label:`🌍 المناسبات العالمية`,active:F.notifGlobal!==!1},{flag:`notifIslamic`,label:`🕌 المناسبات الدينية`,active:F.notifIslamic!==!1}],d=u.filter(e=>e.active).length,f=[];F.notifBirthdays!==!1&&E(F.birthdays||[],q.timeZone).slice(0,2).forEach(e=>{f.push({label:e.type===`memorial`?`🕯️ ذكرى وفاة ${e.name}`:`عيد ميلاد ${e.name}`,meta:`${e.dateLabel} · ${e.countdownLabel}`,days:e.daysLeft})}),F.notifNational!==!1&&te(q.countryCode,q.countryName,q.timeZone).slice(0,2).forEach(e=>{f.push({label:e.name,meta:`${e.gregDateLabel} · ${e.countdownLabel}`,days:e.daysLeft})}),F.notifGlobal!==!1&&T(q.timeZone).slice(0,2).forEach(e=>{f.push({label:e.name,meta:`${e.gregDateLabel} · ${e.countdownLabel}`,days:e.daysLeft})}),F.notifIslamic!==!1&&ee(q.timeZone).slice(0,2).forEach(e=>{f.push({label:e.name,meta:`${e.gregDateLabel} · ${e.countdownLabel}`,days:e.daysLeft})}),f.sort((e,t)=>e.days-t.days);let p=f.slice(0,4),m=e=>`${String(e).padStart(2,`0`)}:00`,h=e=>e===0?`يوم الحدث`:e===1?`يوم واحد`:e===2?`يومان`:e<=10?`${e} أيام`:`${e} يوماً`,g=e=>e===0?`بدون ساعات`:e===1?`ساعة واحدة`:e===2?`ساعتان`:e<=10?`${e} ساعات`:`${e} ساعة`,_=e=>e===1?`مرة واحدة`:e===2?`مرتان`:e<=10?`${e} مرات`:`${e} مرة`,v=e=>e>=60?e===60?`ساعة واحدة`:e===120?`ساعتان`:`${e/60} ساعات`:`${e} دقيقة`,y=(e,t,n,r)=>`<button type="button" class="modal-tab-btn focusable ${n?`is-active`:``}" data-modal-action="set-notif-option" data-key="${e}" data-value="${t}">${r}</button>`;Q=`
      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">التشغيل العام للإشعارات</div>
          <div class="settings-counter-pill">${e?`مُشغّلة · ${d} فئات`:`ملغاة بالكامل`}</div>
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
            class="modal-tab-btn focusable ${l?`is-active`:``}"
            data-modal-action="toggle-notif-flag"
            data-flag="notifSound"
          >
            نغمة التنبيه: ${l?`مُفعّلة`:`صامتة`}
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
          ${u.map(e=>`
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
          ${[6,8,12,15,18,20,21,22].map(e=>y(`notifTasksReminderHour`,e,a===e,m(e))).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">وقت ظهور الإشعار قبل الحدث (بالأيام والساعات)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);">عدد الأيام قبل الحدث:</div>
        <div class="modal-tabs-strip">
          ${[0,1,2,3,5,7,14].map(e=>y(`notifLeadDays`,e,t===e,h(e))).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">عدد الساعات الإضافية قبل الحدث:</div>
        <div class="modal-tabs-strip">
          ${[0,1,2,3,6,12].map(e=>y(`notifLeadHours`,e,n===e,g(e))).join(``)}
        </div>
        <div class="settings-counter-pill">
          يبدأ التنبيه قبل الموعد بـ ${h(t)} و ${g(n)} (الموعد المرجعي 9:00 صباحاً من يوم الحدث)
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">عدد مرات التكرار والفاصل بين التنبيهات</div>
        <div style="font-size:12.5px;color:var(--text-secondary);">عدد مرات ظهور الإشعار للحدث نفسه:</div>
        <div class="modal-tabs-strip">
          ${[1,2,3,4,5].map(e=>y(`notifRepeatCount`,e,r===e,_(e))).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">الفاصل الزمني بين كل تكرار:</div>
        <div class="modal-tabs-strip">
          ${[10,15,30,60,120].map(e=>y(`notifRepeatEveryMinutes`,e,i===e,v(e))).join(``)}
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
            class="modal-tab-btn focusable ${o?`is-active`:``}"
            data-modal-action="toggle-notif-flag"
            data-flag="notifQuietEnabled"
          >
            ساعات الهدوء: ${o?`مفعّلة (${m(s)} — ${m(c)})`:`متوقفة`}
          </button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">تبدأ من الساعة:</div>
        <div class="modal-tabs-strip">
          ${[20,21,22,23,0].map(e=>y(`notifQuietStart`,e,s===e,m(e))).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">وتنتهي عند الساعة:</div>
        <div class="modal-tabs-strip">
          ${[5,6,7,8,9].map(e=>y(`notifQuietEnd`,e,c===e,m(e))).join(``)}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">أقرب الإشعارات القادمة حسب إعداداتك</div>
        <div class="settings-reorder-list">
          ${p.length===0?`<div style="font-size:13px;color:var(--text-muted);">لا توجد مناسبات مفعّلة قريبة حالياً — فعّل فئة من الأعلى أو أضف عيد ميلاد من قسم البطاقة.</div>`:p.map(e=>`
                    <div class="settings-reorder-row">
                      <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                        <span style="font-size:14px;font-weight:600;">${j(e.label)}</span>
                        <span style="font-size:12px;color:var(--text-muted);">${j(e.meta)}</span>
                      </div>
                      <span class="settings-counter-pill">${h(e.days)}</span>
                    </div>
                  `).join(``)}
        </div>
      </div>
    `}else if(Z.id===`screensaver`){let e=Number(F.screensaverTimeout??5),t=Number(F.screensaverSleepTimeout??0),n=!!(F.screensaverOledProtection??!0),r=Number(F.screensaverRotateSeconds??10),i=Number(F.screensaverFontSize??1),a=Number(F.screensaverCardAlpha??.8),o=F.screensaverClockStyle||`analog-simple`,s=Number(F.screensaverClockScale??1.1),c=Number(F.screensaverClockAlpha??0),l=F.screensaverTickerMode||`all`,u=F.screensaverShowInfobar!==!1,d=!!F.screensaverSwapLayout,f=[{id:`analog-simple`,label:`عقارب بسيطة (سهم ناعم)`},{id:`analog-classic`,label:`عقارب كلاسيكية (أرقام عربية)`},{id:`ruqaa`,label:`خط الرقعة المزخرف`},{id:`kufi`,label:`كوفي ريم الحديث`},{id:`amiri`,label:`أميري نسخي فاخر`},{id:`diwani`,label:`ثلث / ديواني مزخرف`},{id:`arabic-thin`,label:`عربي رفيع أنيق`},{id:`digital-bold`,label:`رقمي عريض عصري`},{id:`classic-balanced`,label:`كلاسيكي متوازن`},{id:`digital-modern`,label:`رقمية حديثة`},{id:`digital-wide`,label:`رقمية عريضة`},{id:`digital-arabic`,label:`رقمية بأرقام عربية`}],p=[{id:`prayer`,label:`مواقيت الصلاة`},{id:`weather`,label:`الطقس`},{id:`sacred`,label:`آية وحديث`},{id:`standings`,label:`ترتيب الدوري`},{id:`matches`,label:`جدول المباريات`},{id:`worldNews`,label:`الأخبار العالمية`},{id:`localNews`,label:`الأخبار المحلية`},{id:`techNews`,label:`الأخبار التقنية`},{id:`notes`,label:`المذكرة والمهام`},{id:`birthdays`,label:`أعياد الميلاد`}],m=Array.isArray(F.screensaverTabs)?F.screensaverTabs:[...F.enabledTabs];Q=`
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
            class="modal-tab-btn focusable ${n?`is-active`:``}"
            data-modal-action="toggle-screensaver-oled"
          >
            ${n?`مُفعّل (حماية OLED نشطة)`:`متوقف`}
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
              class="modal-tab-btn focusable ${r===e?`is-active`:``}"
              data-modal-action="set-screensaver-rotate-seconds"
              data-sec="${e}"
            >
              ${e} ثوانٍ
            </button>
          `).join(``)}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;margin-bottom:6px;">التبويبات المسموح بتقليبها في شاشة التوقف:</div>
        <div class="modal-tabs-strip">
          ${p.map(e=>{let t=m.includes(e.id);return`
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
          <div class="settings-counter-pill">حجم الخط: ${Math.round(i*100)}% · عتامة: ${Math.round(a*100)}%</div>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:4px;">حجم خط البطاقات:</div>
        <div class="modal-tabs-strip">
          ${[.85,1,1.15,1.3].map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${Math.abs(i-e)<.05?`is-active`:``}"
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
              class="modal-tab-btn focusable ${Math.abs(a-e)<.05?`is-active`:``}"
              data-modal-action="set-screensaver-card-alpha"
              data-alpha="${e}"
            >
              ${Math.round(e*100)}%
            </button>
          `).join(``)}
          <button
            type="button"
            class="modal-tab-btn focusable ${a===0?`is-active`:``}"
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
          <div class="settings-counter-pill">${f.find(e=>e.id===o)?.label||`عقارب`}</div>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:4px;">شكل الساعة:</div>
        <div class="modal-tabs-strip">
          ${f.map(e=>`
            <button
              type="button"
              class="modal-tab-btn focusable ${o===e.id?`is-active`:``}"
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
              class="modal-tab-btn focusable ${Math.abs(s-e)<.05?`is-active`:``}"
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
              class="modal-tab-btn focusable ${Math.abs(c-e)<.05?`is-active`:``}"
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
            class="modal-tab-btn focusable ${d?`is-active`:``}"
            data-modal-action="toggle-screensaver-layout"
          >
            تبديل مكان البطاقة والساعة: ${d?`البطاقة يسار · الساعة يمين`:`الساعة يسار · البطاقة يمين`}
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
              class="modal-tab-btn focusable ${l===e.id?`is-active`:``}"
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
            class="modal-tab-btn focusable ${u?`is-active`:``}"
            data-modal-action="toggle-screensaver-infobar"
          >
            شريط المعلومات في شاشة التوقف: ${u?`مُفعّل`:`مخفي`}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${F.screensaverInfoBarDividers===!1?``:`is-active`}"
            data-modal-action="toggle-screensaver-dividers"
          >
            الخطوط الفاصلة في شريط شاشة التوقف: ${F.screensaverInfoBarDividers===!1?`متوقف`:`مُفعّل`}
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
          <div class="settings-counter-pill">سمك الإطار: ${F.weatherBorderThickness??1.5}px · شفافية: ${Math.round((F.weatherBgAlpha??.62)*100)}%</div>
        </div>
                  <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;margin-bottom:6px;">سمك إطار كبسولة الطقس (0 - 3px):</div>
          <div class="modal-tabs-strip">
            ${[0,.5,1,1.5,2,2.5,3].map(e=>`
              <button
                type="button"
                class="modal-tab-btn focusable ${Math.abs((F.weatherBorderThickness??1.5)-e)<.26?`is-active`:``}"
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
              class="modal-tab-btn focusable ${Math.abs((F.weatherBgAlpha??.62)-e)<.13?`is-active`:``}"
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
          <button type="button" class="modal-tab-btn focusable ${F.screensaverInfoSource===`custom`?``:`is-active`}" data-modal-action="set-screensaver-info-source" data-source="main">
            مثل الرئيسية
          </button>
          <button type="button" class="modal-tab-btn focusable ${F.screensaverInfoSource===`custom`?`is-active`:``}" data-modal-action="set-screensaver-info-source" data-source="custom">
            مخصص
          </button>
        </div>
        ${F.screensaverInfoSource===`custom`?`
          <div style="margin-top:8px;">
            ${(()=>{let e=[{id:`prayer`,label:`الصلاة القادمة`},{id:`islamicEvents`,label:`المناسبات الدينية`},{id:`match`,label:`المباريات`},{id:`notes`,label:`المهام`},{id:`birthdays`,label:`أعياد الميلاد`},{id:`nationalEvents`,label:`الوطنية`},{id:`globalEvents`,label:`العالمية`},{id:`weather`,label:`الطقس`}],t=[`المكان الأول`,`المكان الثاني`,`المكان الثالث`];return(Array.isArray(F.screensaverSlots)?F.screensaverSlots:[]).map((n,r)=>`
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
          <button type="button" class="modal-tab-btn focusable ${F.screensaverShowPrayerLine===!1?``:`is-active`}" data-modal-action="toggle-screensaver-prayer-line">
            ${F.screensaverShowPrayerLine===!1?`مخفي`:`مُفعّل`}
          </button>
        </div>
      </div>
    `}else if(Z.id===`backup`){let e=Array.isArray(F.selfCheckResults)?F.selfCheckResults:[];Q=`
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
          <span>${e.ok?`✅`:`❌`} ${j(e.label)}</span>
          <span style="color:var(--text-secondary);font-size:12px;">${j(e.detail)}</span>
        </div>`).join(``):`<div style="font-size:12.5px;color:var(--text-secondary);">اضغط «تشغيل الفحص» لعرض النتائج.</div>`}</div>
      </div>
    `}else Z.id===`setup`?Q=`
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
    `:Z.id===`device`&&(Q=``);if(F.proListMode===!0){let e=Z.id===`device`?`<button type="button" class="modal-tab-btn focusable is-active" data-modal-action="open-real-device-settings">فتح إعدادات الجهاز</button>`:``;return`
      ${P(`الإعدادات · تخصيص الواجهة الرئيسية`,-1,6,J)}
      <div class="settings-split-layout">
        <aside class="settings-nav-pane" aria-label="أقسام الإعدادات الرئيسية">
          ${ir}
        </aside>
        <section class="settings-detail-pane" aria-live="polite">
          <div class="settings-detail-header">
            <div>
              <div class="settings-detail-title">${Z.label}</div>
              <div class="settings-detail-link-note">مرتبط بـ: ${Z.linkedArea}</div>
            </div>
            <button
              type="button"
              class="settings-link-jump-btn focusable"
              data-modal-action="focus-linked-section"
              data-section-id="${Z.id}"
            >
              ${Z.jumpLabel}
            </button>
          </div>
          ${Q}${e}
        </section>
      </div>
    `}let or=F.settingsView===`detail`&&Z.id!==`device`,sr=or&&Q?ae(Q):[],cr=or&&F.settingsGroupSec===Z.id&&Number.isInteger(F.settingsGroupIdx)?Number(F.settingsGroupIdx):null,lr=cr!==null&&sr[cr]?cr:null,ur=or&&sr.length>1&&lr===null;if(!or){let e=Y.map((e,t)=>`
        <button
          type="button"
          class="settings-nav-item focusable"
          data-modal-action="${e.id===`device`?`open-real-device-settings`:`select-settings-section`}"
          ${e.id===`device`?``:`data-idx="${t}"`}
        >
          <span class="settings-nav-label"><span class="settings-nav-icon">${ar[e.id]||`⚙️`}</span>${e.label}</span>
        </button>
      `).join(``)+`
        <button
          type="button"
          class="settings-nav-item focusable"
          data-modal-action="onboarding-open-wizard"
        >
          <span class="settings-nav-label">✨ معالج الترحيب ${F.onboardingDone===!1?`(لم يكتمل)`:`(إعادة)`}</span>
        </button>
      `;return`
      ${P(`الإعدادات`,-1,6,J)}
      <div class="settings-accordion-list ${F.gridListMode===!0?`is-grid-list`:F.simpleListMode===!0?`is-simple-list`:`is-pro-list`}" aria-label="أقسام الإعدادات">
        ${e}
      </div>
    `}let dr=Z.id===`device`?`<button type="button" class="modal-tab-btn focusable is-active" data-modal-action="open-real-device-settings">فتح إعدادات الجهاز</button>`:``,ei=`<span class="settings-nav-icon">${ar[Z.id]||`⚙️`}</span> ${Z.label}`;if(ur)return`
      ${P(`الإعدادات`,-1,6,J)}
      <div class="settings-detail-view">
        <button type="button" class="settings-back-btn focusable" data-modal-action="settings-back">◀ رجوع</button>
        <div class="settings-detail-title">${ei}</div>
        <div class="settings-group-list ${F.gridListMode===!0?`is-grid`:``}" aria-label="عناوين ${j(Z.label)}">
          ${sr.map((e,t)=>`
            <button
              type="button"
              class="settings-group-item focusable ${t===F.settingsLastGroup?`is-last`:``}"
              data-modal-action="select-settings-group"
              data-group="${t}"
              data-section-id="${Z.id}"
            >
              <span class="settings-group-item-label">${j(e.title)}</span>
              <span class="settings-group-item-count">${e.count>0?`${e.count} خيار`:`معلومات`}</span>
            </button>
          `).join(``)}
        </div>
      </div>
    `;let $=lr===null?null:sr[lr],ti=$?$.html:Q;return`
    ${P(`الإعدادات`,-1,6,J)}
    <div class="settings-detail-view">
      <button type="button" class="settings-back-btn focusable" data-modal-action="settings-back">◀ رجوع</button>
      <div class="settings-detail-title">${ei}</div>
      ${$?`<div class="settings-group-crumb">${j($.title)}</div>`:``}
      <div class="settings-inline-body${$?` is-single-group`:``}${$&&$.dense?` is-dense-grid`:``}">${ti}${dr}</div>
    </div>
  `}function ae(e){if(!e||typeof document>`u`)return[];let t=document.createElement(`div`);t.innerHTML=e;let n=[],r=[],i=(e,t)=>{let r=e.querySelectorAll(`.focusable`).length,i=(e.textContent||``).trim().length>=12;if(r===0&&!i)return;let a=r>=10&&!e.querySelector(`input, select, textarea`)&&!!e.querySelector(`.settings-reorder-list`);n.push({title:t,count:r,html:e.outerHTML,dense:a})},a=()=>{if(r.length===0)return;let e=document.createElement(`div`);e.className=`settings-group-block`,r.forEach(t=>e.appendChild(t)),r=[],i(e,`الخيارات العامة`)};Array.from(t.children).forEach(e=>{let t=e;if(!t.classList.contains(`settings-group-block`)){r.push(t);return}a();let n=t.querySelector(`.settings-group-title`),o=n?(n.textContent||``).trim():``;n&&o&&n.remove(),i(t,o||`الخيارات العامة`)}),a();let o=new Map;return n.forEach(e=>{let t=(o.get(e.title)||0)+1;o.set(e.title,t),t>1&&(e.title=`${e.title} (${t})`)}),n}export{F as renderModalContent};