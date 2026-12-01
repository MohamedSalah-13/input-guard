<div dir="rtl">

# Input Guard

يمنع كتابة الحروف فى خانات الأرقام والتاريخ فى تطبيقات JavaFX، ويكشف الخانات التى نسى المشروع حمايتها.

![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-21%2B-2E7DAF)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white)
![JUnit 5](https://img.shields.io/badge/Tests-JUnit_5-25A162?logo=junit5&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-yellow)
[![JitPack](https://jitpack.io/v/MohamedSalah-13/input-guard.svg)](https://jitpack.io/#MohamedSalah-13/input-guard)

[English](README.md) | **العربية**

<p align="center">
  <img src="docs/screenshots/ar/01-refused-letter.png" alt="فاتورة تومض فيها خانة الكمية بالأحمر بعد كتابة حرف فيها" width="367">
</p>
<p align="center"><em>الحرف المكتوب فى خانة الكمية يُرفض، وتومض الخانة بالأحمر.</em></p>

## نبذة

مكتبة صغيرة لتطبيقات JavaFX تؤدى وظيفتين:

1. **حارس وقت التشغيل**: يمنع كتابة الحروف فى خانات الأرقام وخانات التاريخ فى كل نوافذ التطبيق، بسطر واحد.
2. **فاحص للمشروع**: يقرأ ملفات FXML و Java ويخرج قائمة بالخانات الرقمية التى نسيت تعليمها، ويمكنه إصلاح ملفات FXML بنفسه.

صُممت لشاشات إدخال البيانات (الكميات والأسعار والمبالغ والتواريخ)، حيث يظهر الحرف الشارد لاحقاً كخطأ تحويل أو قيمة خاطئة. وتفهم الأرقام والفواصل العربية.

## المزايا

- استدعاء واحد، `InputGuard.install()`، يحمى كل نوافذ التطبيق، بما فيها النوافذ والخانات التى تُنشأ لاحقاً.
- الخانات الرقمية تُعلَّم بـ `styleClass`: أرقام صحيحة، أو عشرية بعدد محدد من الخانات بعد الفاصلة، أو سالبة، مع حد لعدد الأرقام.
- كل `DatePicker` محمى بدون أى علامة، ويومض بالأحمر إذا ترك فيه المستخدم تاريخاً مستحيلاً.
- تحويل الأرقام العربية وفاصلتها العشرية، وتنظيف المنسوخ مثل `1,250.50` إلى `1250.50`.
- حماية خلايا الجداول القابلة للتعديل عبر cell factories جاهزة، أو بعلامة على العمود.
- `Inputs` يقرأ الأرقام والتواريخ من الخانات بدون الفخاخ المعتادة: الخانة الفارغة لا ترمى خطأ أبداً.
- الفاحص يعمل من سطر الأوامر أو كاختبار، فيفشل البناء إذا ظهرت خانة رقمية جديدة بلا علامة. وهو artifact مستقل، `input-guard-scanner`، فلا يُشحن أبداً داخل التطبيق.
- لا تعتمد على أى مكتبة غير JavaFX، وهى يجلبها كل تطبيق بنفسه.

## ما الجديد

### 2.0.1

الحارس نفسه لم يتغير، والترقية لا تحتاج أى تعديل فى الكود.

**جديد**

- الإصدارات تُنشر على GitHub Packages، فيستخدم المشروع المكتبة دون بنائها أولاً (انظر التركيب).

**إصلاحات**

- رسالة الاستخدام فى الفاحص تذكر الـ jar الذى يعمل فعلاً، `input-guard-scanner-<version>-cli.jar`، بدل `input-guard.jar`.

### 2.0.0

**قبل التحديث:** الفاحص أصبح artifact مستقلاً. إذا كانت اختباراتك تستدعى `ProjectScanner` فأضف `input-guard-scanner` بنطاق `<scope>test</scope>` (انظر التركيب). أسماء الـ package والكلاسات كما هى. وسطر الأوامر أصبح `java -jar input-guard-scanner-2.0.0-cli.jar`.

**جديد**

- ‏`Inputs` يرمى `InputException` يحمل الخانة والسبب (`NOT_A_NUMBER` و `NOT_A_WHOLE_NUMBER` و `TOO_LARGE`) والنص، فتعرض الشاشة رسالتها بالعربية وتعيد المؤشر إلى الخانة. وما زال `IllegalArgumentException` بنفس الرسالة.
- الفاحص يُفشل البناء إذا كانت علامة الخانة `decimal` أو `decimal-2` والكود يقرؤها كعدد صحيح، لأن كتابة `12.5` فيها تُسقط القراءة.

**تحسينات**

- jar التطبيق صغر من 72 KB إلى 34 KB: الفاحص، وهو أداة تطوير، لم يعد يُشحن داخله.
- ملف `-cli` الخاص بالفاحص يعمل وحده دون JavaFX.

**إصلاحات**

- الخانة المعرَّفة والمقروءة فى كلاس أب (`BaseController`) لم تعد تُبلَّغ كغير معلَّمة إذا كانت معلَّمة فى الـ FXML.
- سطر أوامر الفاحص يخرج بـ `2` وسطر واحد بدل stack trace إذا كان مجلد المشروع غير موجود، و `--fix` لم يعد يعدّل مشروعًا ثم يفشل عند التالى.

### 1.1.1

**جديد**

- علامة `max-digits-N` تحدد عدد الأرقام قبل الفاصلة العشرية، مثل `styleClass="integer, max-digits-4"` لخانة السنة، أو `InputGuard.maxDigits(field, 4)` من الكود.

**تحسينات**

- كل خانة رقمية تقف افتراضياً عند 18 رقماً قبل الفاصلة، فتتسع قيمتها دائماً لـ `long`. وخلايا `GuardedCells.integer()` تقف عند 9 أرقام، فتتسع قيمتها دائماً لـ `Integer`.
- يُرفض حذف الفاصلة العشرية إذا كان سيجمع أرقاماً أكثر من المسموح فى الخانة.

**إصلاحات**

- النص الذى يضعه البرنامج فى الخانة بـ `setText` لم يعد يُرفض أو يتغير إذا كان المؤشر داخل الخانة.
- الرقم الطويل فى عمود جدول من نوع `Integer` لم يعد يضيع بصمت عند الحفظ.
- قراءة رقم صحيح أكبر مما يتسع له `long` تفشل الآن برسالة "number too large" بدل "not a whole number".

**قبل التحديث:** إذا كانت خانة رقمية تحتاج فعلاً أكثر من 18 رقماً، فأضف لها `max-digits-N` بعدد أكبر (حتى 99).

التغييرات الأقدم فى [CHANGELOG.md](CHANGELOG.md).

## صور

<p align="center">
  <img src="docs/screenshots/ar/02-impossible-date.png" alt="خانة تاريخ الفاتورة تومض بالأحمر بعد كتابة التاريخ المستحيل 45/13/2026 والانتقال إلى زر الحفظ" width="367">
</p>

عند مغادرة خانة تاريخ فيها تاريخ مستحيل مثل `45/13/2026` تومض الخانة بالأحمر، بدل أن يتجاهله JavaFX بصمت.

الصور من نموذج مثال مرسوم بالمكتبة نفسها، وبياناته غير حقيقية.

## التقنيات

- **Java 17** أو أحدث.
- **JavaFX 21** أو أحدث، كاعتمادية `provided`: كل تطبيق يجلب JavaFX الخاص به. ‏GitHub Actions يشغّل الاختبارات على JavaFX 21.0.1 و 23.0.2 و 25.0.5 و 27.0.1 مع كل push إلى `main` وكل pull request، وأيضًا على Java 17 مع JavaFX 21.0.1 ([الـ workflow](.github/workflows/tests.yml)).
- **Maven** للبناء والتثبيت.
- **JUnit 5.11** للاختبارات.

## البدء

### المتطلبات

- Java 17 و JavaFX 21 أو أحدث.
- Maven لبناء المكتبة وتثبيتها.

### التركيب

هناك ثلاث طرق للحصول على الـ artifact-ين، الحارس والفاحص. أسهلها JitPack: لا بناء ولا token. واترك `input-guard-scanner` إذا كان المشروع لا يشغّل الفاحص كاختبار.

استخدم طريقة واحدة فى كل مشروع. JitPack يعطى الـ artifacts اسم group مختلفاً، فلن ينتبه Maven إلى أن المكتبة نفسها موجودة مرتين.

#### من JitPack

أضف المستودع إلى `pom.xml` المشروع:

<div dir="ltr">

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>
```

</div>

ثم الاعتماديات. الحارس يُشحن مع التطبيق، والفاحص لاختباراته فقط. رقم النسخة هو اسم الـ tag، ‏`v2.0.1` (و `2.0.1` يعمل أيضاً):

<div dir="ltr">

```xml
<dependency>
    <groupId>com.github.MohamedSalah-13.input-guard</groupId>
    <artifactId>input-guard</artifactId>
    <version>v2.0.1</version>
</dependency>
<dependency>
    <groupId>com.github.MohamedSalah-13.input-guard</groupId>
    <artifactId>input-guard-scanner</artifactId>
    <version>v2.0.1</version>
    <scope>test</scope>
</dependency>
```

</div>

JitPack يبنى النسخة أول مرة يطلبها أى شخص، فيستغرق أول تحميل دقيقة أو دقيقتين.

#### من GitHub Packages

لا يحتاج بناء، لكن GitHub Packages يطلب تسجيل الدخول من كل عميل Maven حتى للقراءة فقط. مرة واحدة على كل جهاز، أنشئ personal access token (classic) بصلاحية `read:packages` وحدها، وضعه فى `~/.m2/settings.xml`:

<div dir="ltr">

```xml
<settings>
    <servers>
        <server>
            <id>github</id>
            <username>YOUR_GITHUB_USERNAME</username>
            <password>YOUR_TOKEN</password>
        </server>
    </servers>
</settings>
```

</div>

ثم أضف المستودع إلى `pom.xml` لكل مشروع. قيمة `<id>` يجب أن تطابق الـ server أعلاه:

<div dir="ltr">

```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/MohamedSalah-13/input-guard</url>
    </repository>
</repositories>
```

</div>

المستودع عام، فيصلح token من أى حساب GitHub. والاعتماديات [بالأسفل](#الاعتماديات-لـ-github-packages-والمصدر).

#### من المصدر

مرة واحدة على كل جهاز، من داخل مجلد المكتبة. هذا يثبّت الاثنين فى مستودع Maven المحلى:

<div dir="ltr">

```powershell
mvn install
```

</div>

لتثبيت إصدار بعينه، انتقل إلى الـ tag الخاص به أولاً، مثل `git checkout v2.0.1`.

#### الاعتماديات لـ GitHub Packages والمصدر

فى `pom.xml` لكل مشروع:

<div dir="ltr">

```xml
<dependency>
    <groupId>com.hamzatech</groupId>
    <artifactId>input-guard</artifactId>
    <version>2.0.1</version>
</dependency>
<dependency>
    <groupId>com.hamzatech</groupId>
    <artifactId>input-guard-scanner</artifactId>
    <version>2.0.1</version>
    <scope>test</scope>
</dependency>
```

</div>

**الترقية من 1.x:** الفاحص خرج من `input-guard` إلى `input-guard-scanner`. المشروع الذى تستدعى اختباراته `ProjectScanner` يحتاج الاعتمادية الثانية أعلاه، ولا شىء آخر يتغير فى الكود، والـ package كما هى `com.hamzatech.inputguard.scan`.

وإذا كان المشروع يستخدم `module-info.java`:

<div dir="ltr">

```java
requires com.hamzatech.inputguard;
```

</div>

## الاستخدام

### 1. تشغيل الحارس

سطر واحد فى `Application.start()`:

<div dir="ltr">

```java
InputGuard.install();
```

</div>

من هذه اللحظة:

- كل `DatePicker` محمى تلقائياً، بدون أى علامة.
- كل `TextField` عليه علامة رقمية محمى.
- كل خلية جدول عمودها عليه علامة رقمية محمية.

### 2. تعليم الخانات الرقمية

العلامة هى `styleClass` على الخانة:

| العلامة | ما تقبله الخانة |
|---|---|
| `integer` أو `numeric` | أرقام صحيحة فقط |
| `decimal` | أرقام بفاصلة عشرية |
| `decimal-2` | فاصلة عشرية بخانتين كحد أقصى (أى رقم بدل 2) |
| `signed` | تضاف مع ما سبق للسماح بإشارة السالب |
| `max-digits-6` | تضاف مع ما سبق: ستة أرقام كحد أقصى قبل الفاصلة العشرية (أى رقم من 1 إلى 99 بدل 6). بدونها الحد 18 رقماً |
| `free-text` | استثناء: الخانة تقبل أى نص والفاحص يتوقف عن السؤال عنها |

فى FXML (الفاصل بين أكثر من علامة هو الفاصلة):

<div dir="ltr">

```xml
<TextField fx:id="qtyField" styleClass="integer"/>
<TextField fx:id="priceField" styleClass="amount-box, decimal-2"/>
<TextField fx:id="offsetField" styleClass="decimal-2, signed"/>
<TextField fx:id="yearField" styleClass="integer, max-digits-4"/>
```

</div>

وفى الكود:

<div dir="ltr">

```java
InputGuard.integer(qtyField);
InputGuard.decimal(priceField, 2);
InputGuard.signed(InputGuard.decimal(offsetField, 2));
InputGuard.maxDigits(InputGuard.integer(yearField), 4);
InputGuard.freeText(vatNumberField);
```

</div>

إذا كانت خاناتك تُبنى عبر دالة واحدة، فعلّم داخلها مرة واحدة والفاحص يفهم أن كل خانة خرجت منها معلَّمة:

<div dir="ltr">

```java
private static TextField numberField() {
    TextField field = new TextField();
    InputGuard.decimal(field, 2);
    return field;
}
```

</div>

### 3. خلايا الجداول

<div dir="ltr">

```java
qtyColumn.setCellFactory(GuardedCells.integer());             // عمود Integer
priceColumn.setCellFactory(GuardedCells.decimal(2));          // عمود BigDecimal
weightColumn.setCellFactory(GuardedCells.decimalAsDouble(3)); // عمود Double
```

</div>

أو أبقِ الـ cell factory الحالى وضع العلامة على العمود نفسه: `<TableColumn styleClass="decimal-2"/>`.

`GuardedCells.integer()` لا يقبل أكثر من 9 أرقام، حتى تتسع القيمة دائماً فى `Integer`. وإذا وضعت العلامة على عمود قيمه `Integer`، أضف معها `max-digits-9`.

### 4. قراءة القيم

<div dir="ltr">

```java
BigDecimal price = Inputs.decimal(priceField);             // الخانة الفارغة = صفر
BigDecimal discount = Inputs.decimalOrNull(discountField); // الخانة الفارغة = null
int qty = Inputs.integer(qtyField);
LocalDate date = Inputs.date(datePicker);                  // يشمل تاريخاً كُتب ولم يُضغط بعده Enter
```

</div>

الخانة الفارغة لا ترمى خطأ أبداً. النص الذى ليس رقماً أصلاً (مثل `12abc`) يرمى `InputException` فيه اسم الخانة، لأن تحويله إلى صفر بصمت يخفى خطأ حقيقياً. ويحمل الخانة نفسها والسبب والنص، فتعرض الشاشة رسالتها بالعربية وتعيد المؤشر إلى الخانة:

<div dir="ltr">

```java
try {
    invoice.setQuantity(Inputs.integer(qtyField));
} catch (InputException e) {
    showError(switch (e.reason()) {
        case NOT_A_NUMBER -> "اكتب رقمًا";
        case NOT_A_WHOLE_NUMBER -> "اكتب رقمًا صحيحًا بلا كسور";
        case TOO_LARGE -> "الرقم أكبر من المسموح";
    });
    e.field().requestFocus();
}
```

</div>

‏`InputException` يرث `IllegalArgumentException`، فالكود الذى يلتقط هذا الأخير يظل يعمل.

## ماذا يفعل الحارس بالضبط

- يرفض الحرف غير المسموح لحظة كتابته، ويغطى اللصق أيضاً.
- يحوّل الأرقام العربية `٠-٩` إلى `0-9`، والفاصلة `,` و `٫` إلى `.` فى الخانات العشرية.
- عند لصق `1,250.50` يصبح `1250.50`. ولصق نص فيه حروف يُرفض كله.
- لا يقبل قبل الفاصلة العشرية أكثر من 18 رقماً، أو العدد الذى تحدده `max-digits-N`، فلا يكتب المستخدم رقماً لا يتسع له `long`. الرقم الزائد يُرفض بالوميض كأى حرف مرفوض، وكذلك حذف الفاصلة العشرية إذا كان سيجمع أرقاماً أكثر من الحد.
- عند مغادرة الخانة يكمل الرقم الناقص: `12.` تصبح `12` و `.5` تصبح `0.5`.
- عند مغادرة خانة تاريخ فيها تاريخ مستحيل مثل `99/99/9999` تومض الخانة بالأحمر، لأن JavaFX يتجاهل النص بصمت.
- يومض وميضاً قصيراً عند رفض حرف، حتى لا يظن المستخدم أن لوحة المفاتيح معطلة.

وما **لا** يفعله، عن قصد:

- لا يفحص النص الذى يضعه البرنامج نفسه بـ `setText`، حتى لو كان المؤشر داخل الخانة لحظتها (مثل شاشة تحمّل سجلاً والمستخدم واقف فى إحدى خاناتها). المقيَّد هو ما يكتبه المستخدم أو يلصقه فقط.
- لا يلمس خانة لها `TextFormatter` خاص بها.
- لا يقيّد `DatePicker` صيغته فيها أسماء شهور مثل `15 Mar 2026`.
- لا يسمح بإشارة السالب إلا مع `signed`.

## الإعدادات

<div dir="ltr">

```java
InputGuard.install(new GuardConfig()
        .feedback(false)      // بدون الوميض الأحمر
        .guardDates(false)    // لا تلمس خانات التاريخ
        .devWarnings(true));  // تحذير فى الـ log عن خانة اسمها يوحى برقم وليست معلَّمة
```

</div>

تحذيرات التطوير تعمل أيضاً بتشغيل التطبيق مع `-Dinputguard.dev=true`.

## الفاحص

### من سطر الأوامر

<div dir="ltr">

```powershell
java -jar input-guard-scanner\target\input-guard-scanner-2.0.1-cli.jar J:\java\git\my-project
```

</div>

ملف `-cli` يحمل كل ما يحتاجه، ويعمل على Java 17 أو أحدث دون JavaFX. الخيارات:

| الخيار | وظيفته |
|---|---|
| `--fix` | يضيف `styleClass` الناقص لخانات FXML التى يقرؤها الكود كأرقام |
| `--strict` | يعتبر الخانات المشتبه بها بالاسم فقط فشلاً أيضاً |
| `--no-install-check` | لا يشترط وجود `InputGuard.install()` |

رمز الخروج `0` إذا كان المشروع نظيفاً، و `1` إذا وُجد شىء، و `2` إذا لم يمكن الفحص: خطأ فى طريقة الاستخدام، أو مجلد مشروع غير موجود أو لا يمكن قراءته. كل المجلدات تُفحص قبل البدء، فلا يعدّل `--fix` مشروعًا ثم يتوقف عند التالى.

بعد `--fix` راجع التعديل بـ `git diff` قبل الـ commit. التعديل يمس خاصية `styleClass` فقط ولا يغيّر أى شىء آخر فى الملف.

### كاختبار يُفشل البناء

بعد إضافة `input-guard-scanner` كاعتمادية اختبار (انظر التثبيت أعلاه)، أضف هذا الاختبار لكل مشروع، وبعدها لن تمر خانة رقمية جديدة بلا علامة:

<div dir="ltr">

```java
class InputGuardCheckTest {
    @Test
    void numericFieldsAreGuarded() {
        ProjectScanner.scan(Path.of(".")).assertClean();
    }
}
```

</div>

فى مشروع متعدد الـ modules، إذا كان `InputGuard.install()` فى module آخر:

<div dir="ltr">

```java
ProjectScanner.scan(Path.of("."), new ProjectScanner.Options(false)).assertClean();
```

</div>

### كيف يعرف أن الخانة رقمية

من استخدامها فى الكود لا من اسمها:

- نصها يذهب إلى `Integer.parseInt` أو `new BigDecimal` وأمثالهما، مباشرة أو عبر متغير.
- نصها يذهب إلى دالة من دوال المشروع نفسه تنتهى بتحويل رقمى، مثل `Ui.parseNumber(...)`. الفاحص يتعرف على هذه الدوال من محتواها ويتتبع استدعاء بعضها لبعض.
- نوع الناتج يحدد العلامة المقترحة: `int` و `Integer` تعنى `integer`، و `BigDecimal` و `double` تعنى `decimal`.
- قد تكون الخانة معرَّفة ومقروءة فى كلاس أب يرثه الـ controller، مثل `BaseController` مشترك بين عدة شاشات. الفاحص يتتبع `extends` عبر كلاسات المشروع نفسه.

الخانات التى يوحى اسمها فقط برقم (مثل `totalAmountField`) تظهر فى قائمة ثانية للمراجعة ولا تُفشل البناء إلا مع `--strict`.

ويقارن أيضًا العلامة بطريقة القراءة: خانة علامتها `decimal` أو `decimal-2` ويقرؤها الكود كعدد صحيح (`Integer.parseInt` أو `Inputs.integer` أو دالة تُرجع `int`) تُفشل البناء، لأن كتابة `12.5` فيها تُسقط القراءة. الحل باليد: علامة `integer`، أو قراءتها كرقم عشرى. العكس، علامة `integer` تُقرأ كـ `BigDecimal`، سليم ولا يُبلَّغ عنه.

### حدود الفاحص

الفاحص يقرأ النص ولا يترجم الكود، لذلك:

- قد يفوته ما يُقرأ بطريقة لا يعرفها: ربط `bindBidirectional` بمحوّل، أو قيمة تُحفظ من خلية جدول، أو محرر `ComboBox`.
- الإصلاح التلقائى لملفات FXML فقط. الخانات المبنية بالكود يذكر مكانها والسطر المطلوب وتُعدَّل باليد.
- لا يعرف هل الخانة تحتاج قيماً سالبة. أضف `signed` بنفسك حيث يلزم.
- عند إنذار خاطئ ضع `free-text` على الخانة.

## نشر إصدار

نشر GitHub Release لأى tag يشغّل [الـ workflow الخاص بالنشر](.github/workflows/publish.yml)، فيرفع الـ parent pom و `input-guard` و `input-guard-scanner` (مع ملف `-cli`) إلى GitHub Packages. يتأكد أولاً أن رقم الإصدار فى الـ poms يطابق الـ tag، ويتوقف إن لم يطابقه. ولنشر tag موجود من قبل، شغّل الـ workflow يدوياً من تبويب Actions وأعطه اسم الـ tag.

وللنشر من جهازك بدلاً من ذلك، أضف `<server>` بالـ id ‏`github` إلى `~/.m2/settings.xml` كما فى الأعلى، لكن بـ token له صلاحية `write:packages`، ثم انتقل إلى الـ tag وشغّل الأمر أدناه. هو يحدد المستودع بنفسه، فيعمل أيضاً مع الـ tags الأقدم من إضافته إلى الـ poms، مثل `v2.0.0`:

<div dir="ltr">

```powershell
mvn deploy "-DaltDeploymentRepository=github::https://maven.pkg.github.com/MohamedSalah-13/input-guard"
```

</div>

‏GitHub Packages ينشر كل إصدار مرة واحدة فقط، ويرفض نشر نفس الرقم مرة ثانية.

‏JitPack لا يحتاج خطوة نشر: يبنى الـ tag المدفوع بنفسه، بنسخة Java المذكورة فى [jitpack.yml](jitpack.yml).

## الترخيص

المكتبة منشورة بترخيص MIT. راجع [LICENSE](LICENSE).

</div>
