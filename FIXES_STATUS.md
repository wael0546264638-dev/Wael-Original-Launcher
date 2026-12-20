# حالة الإصلاحات

آخر تحديث: 2026-12-10

> الحلان مضمونان باللون الأخضر: البطاقة (10–11) والأسهم (12–13). وأضيف خط شاشة التوقف (14).

## تم تنفيذها

<table>
  <thead>
    <tr>
      <th>#</th>
      <th>الإصلاح</th>
      <th>الحالة</th>
      <th>الملاحظة</th>
    </tr>
  </thead>
  <tbody>
    <tr style="background:#e6ffe6">
      <td>1</td>
      <td>تسطيح الطبقة الثالثة مع حواف خفيفة</td>
      <td>✅ مرفوع</td>
      <td>Commit 3c0da60</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>2</td>
      <td>اللون المتكيف: الشريط يعود للونه الأصلي عند الإيقاف</td>
      <td>✅ مطبق محليًا</td>
      <td>غير مرفوع</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>3</td>
      <td>سحب اللون 0% يعمل</td>
      <td>✅ مطبق محليًا</td>
      <td>إصلاح `Number(0) || 1`</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>4</td>
      <td>إزالة تأخير البلور عند فتح/إغلاق الإعدادات</td>
      <td>✅ مطبق محليًا</td>
      <td>إزالة blur الخلفية + تعتيم 0.55</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>5</td>
      <td>الإعداد الكامل لا يتراجع تلقائيًا إذا نجح Home</td>
      <td>✅ مطبق محليًا</td>
      <td>فحص Home في SetupRevertReceiver</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>6</td>
      <td>الإعداد الكامل يعرض فشل الأوامر</td>
      <td>✅ مطبق محليًا</td>
      <td>فحص code والنتيجة</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>7</td>
      <td>زر «تراجع» في الإعداد الكامل يعمل</td>
      <td>✅ مطبق محليًا</td>
      <td>معالجة undo</td>
    </tr>
    <tr style="background:#fff8cc">
      <td>8</td>
      <td>Quick Setup: «تعيين كواجهة أساسية» لا يفعل شيئًا</td>
      <td>🟡 جزئي</td>
      <td>أُزيل الرجوع المبكر</td>
    </tr>
    <tr style="background:#fff8cc">
      <td>9</td>
      <td>Quick Setup: «تعيين شاشة التوقف» يفتح إعدادات الجهاز فقط</td>
      <td>🟡 جزئي</td>
      <td>أُضيف DaydreamActivity</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>10</td>
      <td>تثبيت أعلى البطاقة ومنع التمدد للأعلى</td>
      <td>✅ مطبق للمعاينة</td>
      <td>البطاقة تتمدد للأسفل فقط</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>11</td>
      <td>الخط الفاصل أسفل اسم المنطقة بتدرج</td>
      <td>✅ مطبق للمعاينة</td>
      <td>خط متدرج أوضح</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>12</td>
      <td>تحكم مستقل للطبقة الثالثة في كل الاتجاهات</td>
      <td>✅ مطبق للمعاينة</td>
      <td>تنقل هندسي مفتوح</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>13</td>
      <td>أزرار اختبار الأسهم أسفل الشاشة</td>
      <td>✅ مطبق للمعاينة</td>
      <td>▲ ◄ ► ▼</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>14</td>
      <td>شاشة التوقف: الخط أسفل اسم المنطقة بتدرج مع الخلفية</td>
      <td>✅ مطبق للمعاينة</td>
      <td>الخط بعد اسم المنطقة والبطاقة لا تغطيه</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>15</td>
      <td>معالج الإعداد الكامل: خطوات ظاهرة وحالة لكل خطوة</td>
      <td>✅ مطبق محليًا (يحتاج تجميع)</td>
      <td>`SetupActivity` جديد: اتصال، نسخة احتياطية، شاشة توقف، مفتاح أمان، Home، تحقق</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>16</td>
      <td>التحقق من الرسم بعد تعيين Home</td>
      <td>✅ مطبق محليًا (يحتاج تجميع)</td>
      <td>3 محاولات × 6 ثوانٍ، ثم تراجع تلقائي</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>17</td>
      <td>التراجع يعيد الشاشة الأصلية وشاشة التوقف</td>
      <td>✅ مطبق محليًا (يحتاج تجميع)</td>
      <td>`home-before` + `screensaver-enabled-before` في `restore`</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>18</td>
      <td>الإقران اللاسلكي بالرمز</td>
      <td>✅ مطبق لاسلكيًا (يحتاج تجربة على تلفاز)</td>
      <td>`AdbMdns` + `AdbTls` + `Spake2` + `AdbPair`: يبحث عن `_adb-tls-pairing._tcp`، يقرن بالرمز، ثم يتصل</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>19</td>
      <td>اختبار تشفير الإقران على JVM</td>
      <td>✅ 15 فحصًا ناجحًا</td>
      <td>`tests/PairingCryptoTest.java`: SPAKE2، X25519 (RFC 7748)، الشهادة، PSS، HKDF</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>20</td>
      <td>مراقب صدفة (deadman.sh) على التلفاز</td>
      <td>✅ مطبق محليًا (يحتاج تجربة)</td>
      <td>يكتب `/data/local/tmp/deadman.sh`، ينتظر `home_ok` 300 ثانية، ثم يعيد Home الأصلي</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>21</td>
      <td>فحص WebView (≥ 88) قبل الإعداد</td>
      <td>✅ مطبق محليًا</td>
      <td>خطوة جديدة في المعالج: `dumpsys package com.google.android.webview`</td>
    </tr>
    <tr style="background:#e6ffe6">
      <td>22</td>
      <td>تفعيل ADB TCP (5555) بعد الإعداد</td>
      <td>✅ مطبق محليًا</td>
      <td>`setprop service.adb.tcp.port 5555` + restart adbd (آخر خطوة)</td>
    </tr>
  </tbody>
</table>

## متبقية

<table>
  <thead>
    <tr>
      <th>#</th>
      <th>المشكلة</th>
      <th>الحالة</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td>1</td>
      <td>اختفاء شريط المفضلة</td>
      <td>❌ لم تُصلح</td>
    </tr>
    <tr>
      <td>2</td>
      <td>بطء شبكة التطبيقات وعدم ظهور الكل</td>
      <td>❌ لم تُصلح</td>
    </tr>
    <tr>
      <td>3</td>
      <td>البانر لا يملأ أيقونة التطبيق</td>
      <td>❌ لم تُصلح</td>
    </tr>
    <tr>
      <td>4</td>
      <td>تجربة المعالج والإقران على تلفاز حقيقي</td>
      <td>⚠️ لم تُجرّب بعد</td>
    </tr>
  </tbody>
</table>
