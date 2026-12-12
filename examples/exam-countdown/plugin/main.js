var KEY = "ru.ratcraft.exam-countdown.";

function t(name) {
  return mesh.i18n.t(KEY + name);
}

function pluralDays(days, locale) {
  if (locale === "en") {
    return days + " " + t(days === 1 ? "days.one" : "days.other");
  }

  var last = days % 10;
  var lastTwo = days % 100;
  var form;

  if (last === 1 && lastTwo !== 11) {
    form = "days.one";
  } else if (last >= 2 && last <= 4 && (lastTwo < 12 || lastTwo > 14)) {
    form = "days.few";
  } else {
    form = "days.many";
  }

  return days + " " + t(form);
}

exports.render = function (widgetId, ctx) {
  var exam = ctx.data.exams.next();

  if (!exam) {
    return {
      type: "card",
      title: t("title"),
      children: [
        { type: "text", value: t("empty"), style: "body", color: "secondary" }
      ]
    };
  }

  var days = ctx.time.daysUntil(exam.date);
  var countdown;

  if (days === 0) {
    countdown = t("today");
  } else if (days === 1) {
    countdown = t("tomorrow");
  } else {
    countdown = pluralDays(days, ctx.locale);
  }

  var children = [
    { type: "text", value: exam.subject, style: "title" },
    { type: "text", value: countdown, style: "body", color: "primary" }
  ];

  if (ctx.settings.get("showDate") !== false) {
    var dateText = ctx.time.formatDate(exam.date, "dd.MM");
    if (exam.startTime) {
      dateText += " · " + exam.startTime;
    }
    children.push({ type: "text", value: dateText, style: "caption" });
  }

  if (ctx.settings.get("showRoom") !== false && exam.room) {
    children.push({
      type: "text",
      value: t("room") + " " + exam.room,
      style: "caption"
    });
  }

  children.push({
    type: "button",
    label: t("open"),
    style: "tonal",
    action: { type: "navigate", tab: "EXAMS" }
  });

  return {
    type: "card",
    title: t("title"),
    children: children
  };
};
