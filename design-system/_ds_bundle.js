/* @ds-bundle: {"format":4,"namespace":"VividSocialLibraryDesignSystem_958712","components":[{"name":"Avatar","sourcePath":"components/core/Avatar.jsx"},{"name":"Badge","sourcePath":"components/core/Badge.jsx"},{"name":"Button","sourcePath":"components/core/Button.jsx"},{"name":"Card","sourcePath":"components/core/Card.jsx"},{"name":"Chip","sourcePath":"components/core/Chip.jsx"},{"name":"Icon","sourcePath":"components/core/Icon.jsx"},{"name":"IconButton","sourcePath":"components/core/IconButton.jsx"},{"name":"Tabs","sourcePath":"components/core/Tabs.jsx"},{"name":"Dialog","sourcePath":"components/feedback/Dialog.jsx"},{"name":"ProgressBar","sourcePath":"components/feedback/ProgressBar.jsx"},{"name":"Toast","sourcePath":"components/feedback/Toast.jsx"},{"name":"Tooltip","sourcePath":"components/feedback/Tooltip.jsx"},{"name":"Checkbox","sourcePath":"components/forms/Checkbox.jsx"},{"name":"Input","sourcePath":"components/forms/Input.jsx"},{"name":"Radio","sourcePath":"components/forms/Radio.jsx"},{"name":"SearchField","sourcePath":"components/forms/SearchField.jsx"},{"name":"Select","sourcePath":"components/forms/Select.jsx"},{"name":"Switch","sourcePath":"components/forms/Switch.jsx"},{"name":"BookCover","sourcePath":"components/social/BookCover.jsx"},{"name":"HypeButton","sourcePath":"components/social/HypeButton.jsx"},{"name":"InteractionCard","sourcePath":"components/social/InteractionCard.jsx"}],"sourceHashes":{"components/core/Avatar.jsx":"9aab892a39cc","components/core/Badge.jsx":"b83a9cf8c423","components/core/Button.jsx":"0f978773e292","components/core/Card.jsx":"2ceb5a5bd55b","components/core/Chip.jsx":"27d0a9c75ac4","components/core/Icon.jsx":"65af4078d037","components/core/IconButton.jsx":"fa5f7b12a23b","components/core/Tabs.jsx":"18c20dbd58c0","components/feedback/Dialog.jsx":"0d372b685632","components/feedback/ProgressBar.jsx":"622980a39731","components/feedback/Toast.jsx":"162b1a416753","components/feedback/Tooltip.jsx":"0f0920094ac8","components/forms/Checkbox.jsx":"7408e935d733","components/forms/Input.jsx":"cb8e667f3906","components/forms/Radio.jsx":"b7974e9f56f5","components/forms/SearchField.jsx":"28954bbe09b5","components/forms/Select.jsx":"adf4cfa40307","components/forms/Switch.jsx":"b428e94697e9","components/social/BookCover.jsx":"b61b7a7f0e46","components/social/HypeButton.jsx":"38b4701fe474","components/social/InteractionCard.jsx":"e0bcfd93ab08","ui_kits/mobile_app/AccountScreen.jsx":"89d47cd9ef54","ui_kits/mobile_app/AppShell.jsx":"3acc4fa377f8","ui_kits/mobile_app/AuthScreens.jsx":"6cfcbbed18be","ui_kits/mobile_app/ClubsScreen.jsx":"81cd6a87a04f","ui_kits/mobile_app/DiscoverScreen.jsx":"7d87227142a8","ui_kits/mobile_app/HomeScreen.jsx":"c09157ca731f","ui_kits/mobile_app/LibraryScreen.jsx":"d9bd01dc49e9","ui_kits/mobile_app/data.js":"9c68d0e2141e","ui_kits/website/FeatureGrid.jsx":"de6d139782b3","ui_kits/website/Hero.jsx":"08d6bea37cc4","ui_kits/website/SiteFooter.jsx":"0a36a653e3fc","ui_kits/website/SiteHeader.jsx":"b74835e7f5db"},"inlinedExternals":[],"unexposedExports":[]} */

(() => {

const __ds_ns = (window.VividSocialLibraryDesignSystem_958712 = window.VividSocialLibraryDesignSystem_958712 || {});

const __ds_scope = {};

(__ds_ns.__errors = __ds_ns.__errors || []);

// components/core/Avatar.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Circular avatar. `live` adds the 2px cobalt-to-orange story ring. */
function Avatar({
  src,
  name = '',
  size = 44,
  live,
  style,
  ...rest
}) {
  const initials = name.split(' ').filter(Boolean).slice(0, 2).map(n => n[0].toUpperCase()).join('');
  const inner = /*#__PURE__*/React.createElement("div", {
    style: {
      width: live ? size - 6 : size,
      height: live ? size - 6 : size,
      borderRadius: 'var(--radius-full)',
      background: src ? `center/cover no-repeat url(${src})` : 'var(--primary-fixed)',
      color: 'var(--on-primary-fixed)',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center',
      fontFamily: 'var(--font-display)',
      fontWeight: 800,
      fontSize: Math.round(size * 0.36),
      boxShadow: live ? '0 0 0 2px var(--surface-container-lowest)' : undefined,
      overflow: 'hidden',
      flex: '0 0 auto'
    }
  }, !src && initials);
  if (!live) return /*#__PURE__*/React.createElement("div", _extends({
    style: {
      display: 'inline-flex',
      ...style
    }
  }, rest), inner);
  return /*#__PURE__*/React.createElement("div", _extends({
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      justifyContent: 'center',
      width: size,
      height: size,
      borderRadius: 'var(--radius-full)',
      background: 'var(--gradient-story-ring)',
      flex: '0 0 auto',
      ...style
    }
  }, rest), inner);
}
Object.assign(__ds_scope, { Avatar });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/core/Avatar.jsx", error: String((e && e.message) || e) }); }

// components/core/Card.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Level-1 surface: white, ultra-rounded, cobalt-tinted ambient shadow. */
function Card({
  level = 1,
  padding = 'var(--card-padding-lg)',
  interactive,
  radius = 'var(--radius-card)',
  children,
  style,
  ...rest
}) {
  const [pressed, setPressed] = React.useState(false);
  const shadow = ['var(--elevation-0)', 'var(--elevation-1)', 'var(--elevation-2)', 'var(--elevation-3)'][level] || 'var(--elevation-1)';
  return /*#__PURE__*/React.createElement("div", _extends({
    onPointerDown: interactive ? () => setPressed(true) : undefined,
    onPointerUp: interactive ? () => setPressed(false) : undefined,
    onPointerLeave: interactive ? () => setPressed(false) : undefined,
    style: {
      background: 'var(--surface-container-lowest)',
      borderRadius: radius,
      padding,
      boxShadow: pressed ? 'var(--elevation-press)' : shadow,
      transform: pressed ? 'scale(var(--press-scale))' : 'scale(1)',
      transition: 'transform var(--duration-fast) var(--ease-standard), box-shadow var(--duration-base) var(--ease-standard)',
      cursor: interactive ? 'pointer' : undefined,
      ...style
    }
  }, rest), children);
}
Object.assign(__ds_scope, { Card });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/core/Card.jsx", error: String((e && e.message) || e) }); }

// components/core/Icon.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/* Lucide glyphs, loaded from CDN by the host page (see readme ICONOGRAPHY).
   Renders a placeholder <i data-lucide> node that lucide.createIcons() hydrates into an <svg>. */
function Icon({
  name,
  size = 20,
  color = 'currentColor',
  strokeWidth = 2,
  style,
  ...rest
}) {
  const ref = React.useRef(null);
  React.useEffect(() => {
    const el = ref.current;
    if (!el || !window.lucide) return;
    el.innerHTML = '';
    const i = document.createElement('i');
    i.setAttribute('data-lucide', name);
    el.appendChild(i);
    window.lucide.createIcons({
      nameAttr: 'data-lucide',
      attrs: {
        width: size,
        height: size,
        'stroke-width': strokeWidth
      },
      root: el
    });
  }, [name, size, strokeWidth]);
  return /*#__PURE__*/React.createElement("span", _extends({
    ref: ref,
    "aria-hidden": "true",
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      justifyContent: 'center',
      width: size,
      height: size,
      color,
      flex: '0 0 auto',
      ...style
    }
  }, rest));
}
Object.assign(__ds_scope, { Icon });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/core/Icon.jsx", error: String((e && e.message) || e) }); }

// components/core/Badge.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Small status pill: trending, live, count. */
function Badge({
  tone = 'secondary',
  icon,
  children,
  style,
  ...rest
}) {
  const skin = {
    primary: {
      background: 'var(--primary)',
      color: 'var(--on-primary)'
    },
    secondary: {
      background: 'var(--secondary-container)',
      color: 'var(--on-secondary-container)'
    },
    tertiary: {
      background: 'var(--tertiary-fixed)',
      color: 'var(--on-tertiary-fixed)'
    },
    error: {
      background: 'var(--error)',
      color: 'var(--on-error)'
    },
    neutral: {
      background: 'var(--surface-container-high)',
      color: 'var(--on-surface-variant)'
    },
    gradient: {
      background: 'var(--gradient-hype)',
      color: 'var(--on-primary)'
    }
  }[tone] || {};
  return /*#__PURE__*/React.createElement("span", _extends({
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      gap: 4,
      height: 24,
      padding: '0 10px',
      borderRadius: 'var(--radius-pill)',
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--label-sm-size)',
      fontWeight: 700,
      letterSpacing: '.02em',
      ...skin,
      ...style
    }
  }, rest), icon && /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: icon,
    size: 12
  }), children);
}
Object.assign(__ds_scope, { Badge });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/core/Badge.jsx", error: String((e && e.message) || e) }); }

// components/core/Button.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
const SIZES = {
  lg: {
    height: 56,
    padding: '0 28px',
    font: 'var(--body-md-size)',
    icon: 20
  },
  md: {
    height: 48,
    padding: '0 24px',
    font: 'var(--label-bold-size)',
    icon: 18
  },
  sm: {
    height: 40,
    padding: '0 18px',
    font: 'var(--label-bold-size)',
    icon: 16
  }
};

/** Pill button. `primary` carries the brand gradient; `ghost` is a 2px cobalt outline. */
function Button({
  variant = 'primary',
  size = 'md',
  iconLeft,
  iconRight,
  fullWidth,
  disabled,
  children,
  style,
  ...rest
}) {
  const [pressed, setPressed] = React.useState(false);
  const s = SIZES[size] || SIZES.md;
  const skin = {
    primary: {
      background: 'var(--gradient-hype)',
      color: 'var(--on-primary)',
      border: '2px solid transparent',
      boxShadow: 'var(--elevation-cta)'
    },
    solid: {
      background: 'var(--primary)',
      color: 'var(--on-primary)',
      border: '2px solid transparent',
      boxShadow: 'var(--elevation-1)'
    },
    ghost: {
      background: 'transparent',
      color: 'var(--primary)',
      border: '2px solid var(--primary)',
      boxShadow: 'none'
    },
    tonal: {
      background: 'var(--primary-fixed)',
      color: 'var(--on-primary-fixed-variant)',
      border: '2px solid transparent',
      boxShadow: 'none'
    },
    text: {
      background: 'transparent',
      color: 'var(--primary)',
      border: '2px solid transparent',
      boxShadow: 'none'
    }
  }[variant] || {};
  return /*#__PURE__*/React.createElement("button", _extends({
    disabled: disabled,
    onPointerDown: () => setPressed(true),
    onPointerUp: () => setPressed(false),
    onPointerLeave: () => setPressed(false),
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      justifyContent: 'center',
      gap: 8,
      height: s.height,
      padding: s.padding,
      width: fullWidth ? '100%' : undefined,
      fontFamily: 'var(--font-body)',
      fontSize: s.font,
      fontWeight: 700,
      lineHeight: 1,
      borderRadius: 'var(--radius-pill)',
      cursor: disabled ? 'not-allowed' : 'pointer',
      transition: 'transform var(--duration-fast) var(--ease-standard), box-shadow var(--duration-base) var(--ease-standard), opacity var(--duration-fast) linear',
      transform: pressed && !disabled ? 'scale(var(--press-scale))' : 'scale(1)',
      opacity: disabled ? 0.38 : 1,
      ...skin,
      boxShadow: pressed && !disabled ? 'var(--elevation-press)' : skin.boxShadow,
      ...style
    }
  }, rest), iconLeft && /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: iconLeft,
    size: s.icon
  }), children, iconRight && /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: iconRight,
    size: s.icon
  }));
}
Object.assign(__ds_scope, { Button });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/core/Button.jsx", error: String((e && e.message) || e) }); }

// components/core/Chip.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Selectable pill for genres and filters. Labels read as hashtags: #Fantasy. */
function Chip({
  selected,
  icon,
  size = 'md',
  onDismiss,
  children,
  style,
  ...rest
}) {
  const h = size === 'sm' ? 28 : 36;
  return /*#__PURE__*/React.createElement("span", _extends({
    role: "button",
    tabIndex: 0,
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      gap: 6,
      height: h,
      padding: onDismiss ? '0 8px 0 14px' : '0 14px',
      borderRadius: 'var(--radius-pill)',
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--label-bold-size)',
      fontWeight: 700,
      cursor: 'pointer',
      whiteSpace: 'nowrap',
      background: selected ? 'var(--primary)' : 'var(--surface-container-lowest)',
      color: selected ? 'var(--on-primary)' : 'var(--on-surface-variant)',
      border: selected ? '1px solid transparent' : '1px solid var(--outline-variant)',
      transition: 'background var(--duration-base) linear, color var(--duration-base) linear',
      ...style
    }
  }, rest), icon && /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: icon,
    size: 14
  }), children, onDismiss && /*#__PURE__*/React.createElement("button", {
    onClick: e => {
      e.stopPropagation();
      onDismiss();
    },
    "aria-label": "Remove",
    style: {
      display: 'inline-flex',
      border: 'none',
      background: 'transparent',
      color: 'inherit',
      cursor: 'pointer',
      padding: 2
    }
  }, /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: "x",
    size: 14
  })));
}
Object.assign(__ds_scope, { Chip });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/core/Chip.jsx", error: String((e && e.message) || e) }); }

// components/core/IconButton.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Circular icon-only control. */
function IconButton({
  icon,
  variant = 'tonal',
  size = 44,
  label,
  disabled,
  style,
  ...rest
}) {
  const [pressed, setPressed] = React.useState(false);
  const skin = {
    tonal: {
      background: 'var(--surface-container-high)',
      color: 'var(--on-surface-variant)'
    },
    primary: {
      background: 'var(--gradient-hype)',
      color: 'var(--on-primary)',
      boxShadow: 'var(--elevation-cta)'
    },
    ghost: {
      background: 'transparent',
      color: 'var(--primary)',
      border: '2px solid var(--primary)'
    },
    plain: {
      background: 'transparent',
      color: 'var(--on-surface-variant)'
    }
  }[variant] || {};
  return /*#__PURE__*/React.createElement("button", _extends({
    "aria-label": label,
    disabled: disabled,
    onPointerDown: () => setPressed(true),
    onPointerUp: () => setPressed(false),
    onPointerLeave: () => setPressed(false),
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      justifyContent: 'center',
      width: size,
      height: size,
      borderRadius: 'var(--radius-full)',
      border: 'none',
      cursor: disabled ? 'not-allowed' : 'pointer',
      opacity: disabled ? 0.38 : 1,
      transition: 'transform var(--duration-fast) var(--ease-standard), background var(--duration-base) linear',
      transform: pressed && !disabled ? 'scale(var(--press-scale))' : 'scale(1)',
      ...skin,
      ...style
    }
  }, rest), /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: icon,
    size: Math.round(size * 0.45)
  }));
}
Object.assign(__ds_scope, { IconButton });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/core/IconButton.jsx", error: String((e && e.message) || e) }); }

// components/core/Tabs.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Pill-track segmented tabs. */
function Tabs({
  items = [],
  value,
  onChange,
  fullWidth,
  style,
  ...rest
}) {
  const active = value ?? items[0]?.id;
  return /*#__PURE__*/React.createElement("div", _extends({
    style: {
      display: 'inline-flex',
      gap: 4,
      padding: 4,
      background: 'var(--surface-container)',
      borderRadius: 'var(--radius-pill)',
      width: fullWidth ? '100%' : undefined,
      ...style
    }
  }, rest), items.map(it => {
    const on = it.id === active;
    return /*#__PURE__*/React.createElement("button", {
      key: it.id,
      onClick: () => onChange && onChange(it.id),
      style: {
        flex: fullWidth ? 1 : undefined,
        height: 40,
        padding: '0 14px',
        border: 'none',
        cursor: 'pointer',
        whiteSpace: 'nowrap',
        borderRadius: 'var(--radius-pill)',
        fontFamily: 'var(--font-body)',
        fontSize: 'var(--label-bold-size)',
        fontWeight: 700,
        background: on ? 'var(--surface-container-lowest)' : 'transparent',
        color: on ? 'var(--primary)' : 'var(--on-surface-variant)',
        boxShadow: on ? 'var(--elevation-1)' : 'none',
        transition: 'background var(--duration-base) linear, color var(--duration-base) linear'
      }
    }, it.label);
  }));
}
Object.assign(__ds_scope, { Tabs });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/core/Tabs.jsx", error: String((e && e.message) || e) }); }

// components/feedback/Dialog.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Glassmorphic modal: blurred white scrim over the feed. */
function Dialog({
  open,
  onClose,
  title,
  children,
  footer,
  width = 440,
  style,
  ...rest
}) {
  if (!open) return null;
  return /*#__PURE__*/React.createElement("div", {
    onClick: onClose,
    style: {
      position: 'absolute',
      inset: 0,
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center',
      padding: 'var(--container-margin)',
      background: 'var(--glass-white)',
      backdropFilter: 'blur(var(--blur-modal))',
      WebkitBackdropFilter: 'blur(var(--blur-modal))',
      zIndex: 40
    }
  }, /*#__PURE__*/React.createElement("div", _extends({
    onClick: e => e.stopPropagation(),
    role: "dialog",
    "aria-modal": "true",
    style: {
      width: '100%',
      maxWidth: width,
      background: 'var(--surface-container-lowest)',
      borderRadius: 'var(--radius-md)',
      boxShadow: 'var(--elevation-3)',
      padding: 'var(--card-padding-lg)',
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-sm)',
      ...style
    }
  }, rest), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'flex-start',
      justifyContent: 'space-between',
      gap: 12
    }
  }, /*#__PURE__*/React.createElement("h2", {
    style: {
      margin: 0,
      fontFamily: 'var(--font-display)',
      fontSize: 'var(--headline-md-size)',
      fontWeight: 700,
      lineHeight: 'var(--headline-md-lh)',
      color: 'var(--on-surface)'
    }
  }, title), onClose && /*#__PURE__*/React.createElement(__ds_scope.IconButton, {
    icon: "x",
    label: "Close",
    variant: "plain",
    size: 36,
    onClick: onClose
  })), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-md-size)',
      lineHeight: 'var(--body-md-lh)',
      color: 'var(--on-surface-variant)'
    }
  }, children), footer && /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 12,
      justifyContent: 'flex-end',
      marginTop: 8
    }
  }, footer)));
}
Object.assign(__ds_scope, { Dialog });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/feedback/Dialog.jsx", error: String((e && e.message) || e) }); }

// components/feedback/ProgressBar.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** 12px reading progress bar: cobalt-tint track, Neon Mint fill. */
function ProgressBar({
  value = 0,
  label,
  showValue,
  tone = 'mint',
  style,
  ...rest
}) {
  const pct = Math.max(0, Math.min(100, value));
  const fill = tone === 'mint' ? 'var(--tertiary-container)' : 'var(--gradient-hype)';
  return /*#__PURE__*/React.createElement("div", _extends({
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 6,
      fontFamily: 'var(--font-body)',
      ...style
    }
  }, rest), (label || showValue) && /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      justifyContent: 'space-between',
      fontSize: 'var(--label-sm-size)',
      fontWeight: 700,
      color: 'var(--on-surface-variant)'
    }
  }, /*#__PURE__*/React.createElement("span", null, label), showValue && /*#__PURE__*/React.createElement("span", null, Math.round(pct), "%")), /*#__PURE__*/React.createElement("div", {
    role: "progressbar",
    "aria-valuenow": pct,
    style: {
      height: 'var(--progress-height)',
      borderRadius: 'var(--radius-pill)',
      background: 'var(--primary-tint-10)',
      overflow: 'hidden'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      width: pct + '%',
      height: '100%',
      borderRadius: 'var(--radius-pill)',
      background: fill,
      transition: 'width var(--duration-slow) var(--ease-out-expressive)'
    }
  })));
}
Object.assign(__ds_scope, { ProgressBar });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/feedback/ProgressBar.jsx", error: String((e && e.message) || e) }); }

// components/feedback/Toast.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Inverse-surface snackbar. */
function Toast({
  message,
  icon = 'sparkles',
  action,
  onAction,
  tone = 'inverse',
  style,
  ...rest
}) {
  const skin = {
    inverse: {
      background: 'var(--inverse-surface)',
      color: 'var(--inverse-on-surface)',
      accent: 'var(--inverse-primary)'
    },
    success: {
      background: 'var(--tertiary)',
      color: 'var(--on-tertiary)',
      accent: 'var(--tertiary-fixed)'
    },
    error: {
      background: 'var(--error)',
      color: 'var(--on-error)',
      accent: 'var(--error-container)'
    }
  }[tone];
  return /*#__PURE__*/React.createElement("div", _extends({
    role: "status",
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      gap: 12,
      minHeight: 52,
      padding: '0 8px 0 20px',
      borderRadius: 'var(--radius-pill)',
      background: skin.background,
      color: skin.color,
      boxShadow: 'var(--elevation-2)',
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-md-size)',
      ...style
    }
  }, rest), icon && /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: icon,
    size: 18,
    color: skin.accent
  }), /*#__PURE__*/React.createElement("span", {
    style: {
      paddingRight: action ? 0 : 12
    }
  }, message), action && /*#__PURE__*/React.createElement("button", {
    onClick: onAction,
    style: {
      border: 'none',
      background: 'transparent',
      color: skin.accent,
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--label-bold-size)',
      fontWeight: 700,
      padding: '0 16px',
      height: 40,
      cursor: 'pointer',
      borderRadius: 'var(--radius-pill)'
    }
  }, action));
}
Object.assign(__ds_scope, { Toast });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/feedback/Toast.jsx", error: String((e && e.message) || e) }); }

// components/feedback/Tooltip.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Hover/focus tooltip on the inverse surface. */
function Tooltip({
  content,
  placement = 'top',
  children,
  style,
  ...rest
}) {
  const [show, setShow] = React.useState(false);
  const pos = {
    top: {
      bottom: '100%',
      left: '50%',
      transform: 'translate(-50%,-8px)'
    },
    bottom: {
      top: '100%',
      left: '50%',
      transform: 'translate(-50%,8px)'
    },
    left: {
      right: '100%',
      top: '50%',
      transform: 'translate(-8px,-50%)'
    },
    right: {
      left: '100%',
      top: '50%',
      transform: 'translate(8px,-50%)'
    }
  }[placement];
  return /*#__PURE__*/React.createElement("span", _extends({
    style: {
      position: 'relative',
      display: 'inline-flex',
      ...style
    },
    onMouseEnter: () => setShow(true),
    onMouseLeave: () => setShow(false),
    onFocus: () => setShow(true),
    onBlur: () => setShow(false)
  }, rest), children, /*#__PURE__*/React.createElement("span", {
    role: "tooltip",
    style: {
      position: 'absolute',
      ...pos,
      whiteSpace: 'nowrap',
      pointerEvents: 'none',
      zIndex: 30,
      background: 'var(--inverse-surface)',
      color: 'var(--inverse-on-surface)',
      padding: '6px 12px',
      borderRadius: 'var(--radius-sm)',
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--label-sm-size)',
      fontWeight: 500,
      opacity: show ? 1 : 0,
      transition: 'opacity var(--duration-fast) linear'
    }
  }, content));
}
Object.assign(__ds_scope, { Tooltip });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/feedback/Tooltip.jsx", error: String((e && e.message) || e) }); }

// components/forms/Checkbox.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
function Checkbox({
  checked,
  onChange,
  label,
  disabled,
  style,
  ...rest
}) {
  return /*#__PURE__*/React.createElement("label", _extends({
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      gap: 12,
      cursor: disabled ? 'not-allowed' : 'pointer',
      opacity: disabled ? 0.38 : 1,
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-md-size)',
      color: 'var(--on-surface)',
      ...style
    }
  }, rest), /*#__PURE__*/React.createElement("input", {
    type: "checkbox",
    checked: !!checked,
    disabled: disabled,
    onChange: e => onChange && onChange(e.target.checked),
    style: {
      position: 'absolute',
      opacity: 0,
      width: 0,
      height: 0
    }
  }), /*#__PURE__*/React.createElement("span", {
    style: {
      width: 24,
      height: 24,
      borderRadius: 'var(--radius-sm)',
      display: 'inline-flex',
      alignItems: 'center',
      justifyContent: 'center',
      background: checked ? 'var(--primary)' : 'var(--surface-container-lowest)',
      border: checked ? '2px solid var(--primary)' : '2px solid var(--outline)',
      transition: 'background var(--duration-fast) linear, border-color var(--duration-fast) linear',
      flex: '0 0 auto'
    }
  }, checked && /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: "check",
    size: 16,
    color: "var(--on-primary)",
    strokeWidth: 3
  })), label);
}
Object.assign(__ds_scope, { Checkbox });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/forms/Checkbox.jsx", error: String((e && e.message) || e) }); }

// components/forms/Input.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** 56px rounded field with a cobalt focus glow. */
function Input({
  label,
  value,
  onChange,
  placeholder,
  iconLeft,
  iconRight,
  error,
  helper,
  disabled,
  type = 'text',
  style,
  ...rest
}) {
  const [focus, setFocus] = React.useState(false);
  const line = error ? 'var(--error)' : focus ? 'var(--primary)' : 'var(--outline-variant)';
  return /*#__PURE__*/React.createElement("label", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 6,
      fontFamily: 'var(--font-body)',
      ...style
    }
  }, label && /*#__PURE__*/React.createElement("span", {
    style: {
      fontSize: 'var(--label-bold-size)',
      fontWeight: 700,
      color: 'var(--on-surface-variant)'
    }
  }, label), /*#__PURE__*/React.createElement("span", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 10,
      height: 'var(--control-height)',
      padding: '0 20px',
      background: disabled ? 'var(--surface-container)' : 'var(--surface-container-lowest)',
      border: `1px solid ${line}`,
      borderRadius: 'var(--radius-input)',
      boxShadow: focus ? '0 0 0 4px var(--primary-tint-16)' : 'var(--elevation-0)',
      transition: 'box-shadow var(--duration-base) var(--ease-standard), border-color var(--duration-base) linear',
      opacity: disabled ? 0.6 : 1
    }
  }, iconLeft && /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: iconLeft,
    size: 20,
    color: "var(--on-surface-variant)"
  }), /*#__PURE__*/React.createElement("input", _extends({
    type: type,
    value: value,
    placeholder: placeholder,
    disabled: disabled,
    onChange: e => onChange && onChange(e.target.value),
    onFocus: () => setFocus(true),
    onBlur: () => setFocus(false),
    style: {
      flex: 1,
      minWidth: 0,
      border: 'none',
      outline: 'none',
      background: 'transparent',
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-md-size)',
      color: 'var(--on-surface)'
    }
  }, rest)), iconRight && /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: iconRight,
    size: 20,
    color: "var(--on-surface-variant)"
  })), (error || helper) && /*#__PURE__*/React.createElement("span", {
    style: {
      fontSize: 'var(--label-sm-size)',
      fontWeight: 500,
      color: error ? 'var(--error)' : 'var(--on-surface-variant)'
    }
  }, error || helper));
}
Object.assign(__ds_scope, { Input });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/forms/Input.jsx", error: String((e && e.message) || e) }); }

// components/forms/Radio.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
function Radio({
  checked,
  onChange,
  label,
  name,
  value,
  disabled,
  style,
  ...rest
}) {
  return /*#__PURE__*/React.createElement("label", _extends({
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      gap: 12,
      cursor: disabled ? 'not-allowed' : 'pointer',
      opacity: disabled ? 0.38 : 1,
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-md-size)',
      color: 'var(--on-surface)',
      ...style
    }
  }, rest), /*#__PURE__*/React.createElement("input", {
    type: "radio",
    name: name,
    value: value,
    checked: !!checked,
    disabled: disabled,
    onChange: () => onChange && onChange(value),
    style: {
      position: 'absolute',
      opacity: 0,
      width: 0,
      height: 0
    }
  }), /*#__PURE__*/React.createElement("span", {
    style: {
      width: 24,
      height: 24,
      borderRadius: 'var(--radius-full)',
      display: 'inline-flex',
      alignItems: 'center',
      justifyContent: 'center',
      border: checked ? '2px solid var(--primary)' : '2px solid var(--outline)',
      background: 'var(--surface-container-lowest)',
      flex: '0 0 auto',
      transition: 'border-color var(--duration-fast) linear'
    }
  }, checked && /*#__PURE__*/React.createElement("span", {
    style: {
      width: 12,
      height: 12,
      borderRadius: 'var(--radius-full)',
      background: 'var(--gradient-hype)'
    }
  })), label);
}
Object.assign(__ds_scope, { Radio });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/forms/Radio.jsx", error: String((e && e.message) || e) }); }

// components/forms/SearchField.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Pill search bar used in discovery headers. */
function SearchField({
  value,
  onChange,
  placeholder = 'Search books, people, clubs',
  style,
  ...rest
}) {
  const [focus, setFocus] = React.useState(false);
  return /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 10,
      height: 'var(--control-height)',
      padding: '0 20px',
      background: 'var(--surface-container-lowest)',
      borderRadius: 'var(--radius-pill)',
      border: `1px solid ${focus ? 'var(--primary)' : 'transparent'}`,
      boxShadow: focus ? '0 0 0 4px var(--primary-tint-16)' : 'var(--elevation-1)',
      transition: 'box-shadow var(--duration-base) var(--ease-standard)',
      ...style
    }
  }, /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: "search",
    size: 20,
    color: "var(--primary)"
  }), /*#__PURE__*/React.createElement("input", _extends({
    value: value,
    placeholder: placeholder,
    onChange: e => onChange && onChange(e.target.value),
    onFocus: () => setFocus(true),
    onBlur: () => setFocus(false),
    style: {
      flex: 1,
      minWidth: 0,
      border: 'none',
      outline: 'none',
      background: 'transparent',
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-md-size)',
      color: 'var(--on-surface)'
    }
  }, rest)), value ? /*#__PURE__*/React.createElement("button", {
    onClick: () => onChange && onChange(''),
    "aria-label": "Clear",
    style: {
      border: 'none',
      background: 'transparent',
      cursor: 'pointer',
      display: 'inline-flex'
    }
  }, /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: "x",
    size: 18,
    color: "var(--on-surface-variant)"
  })) : null);
}
Object.assign(__ds_scope, { SearchField });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/forms/SearchField.jsx", error: String((e && e.message) || e) }); }

// components/forms/Select.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Native select styled as a 56px pill field. */
function Select({
  label,
  value,
  onChange,
  options = [],
  disabled,
  style,
  ...rest
}) {
  const [focus, setFocus] = React.useState(false);
  return /*#__PURE__*/React.createElement("label", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 6,
      fontFamily: 'var(--font-body)',
      ...style
    }
  }, label && /*#__PURE__*/React.createElement("span", {
    style: {
      fontSize: 'var(--label-bold-size)',
      fontWeight: 700,
      color: 'var(--on-surface-variant)'
    }
  }, label), /*#__PURE__*/React.createElement("span", {
    style: {
      position: 'relative',
      display: 'flex',
      alignItems: 'center'
    }
  }, /*#__PURE__*/React.createElement("select", _extends({
    value: value,
    disabled: disabled,
    onChange: e => onChange && onChange(e.target.value),
    onFocus: () => setFocus(true),
    onBlur: () => setFocus(false),
    style: {
      appearance: 'none',
      width: '100%',
      height: 'var(--control-height)',
      padding: '0 52px 0 20px',
      background: 'var(--surface-container-lowest)',
      color: 'var(--on-surface)',
      border: `1px solid ${focus ? 'var(--primary)' : 'var(--outline-variant)'}`,
      borderRadius: 'var(--radius-input)',
      boxShadow: focus ? '0 0 0 4px var(--primary-tint-16)' : 'none',
      outline: 'none',
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-md-size)',
      cursor: disabled ? 'not-allowed' : 'pointer',
      opacity: disabled ? 0.6 : 1
    }
  }, rest), options.map(o => /*#__PURE__*/React.createElement("option", {
    key: o.value,
    value: o.value
  }, o.label))), /*#__PURE__*/React.createElement("span", {
    style: {
      position: 'absolute',
      right: 20,
      pointerEvents: 'none',
      display: 'inline-flex'
    }
  }, /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: "chevron-down",
    size: 20,
    color: "var(--primary)"
  }))));
}
Object.assign(__ds_scope, { Select });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/forms/Select.jsx", error: String((e && e.message) || e) }); }

// components/forms/Switch.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
function Switch({
  checked,
  onChange,
  label,
  disabled,
  style,
  ...rest
}) {
  return /*#__PURE__*/React.createElement("label", _extends({
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      gap: 12,
      cursor: disabled ? 'not-allowed' : 'pointer',
      opacity: disabled ? 0.38 : 1,
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-md-size)',
      color: 'var(--on-surface)',
      ...style
    }
  }, rest), /*#__PURE__*/React.createElement("button", {
    type: "button",
    role: "switch",
    "aria-checked": !!checked,
    disabled: disabled,
    onClick: () => onChange && onChange(!checked),
    style: {
      width: 52,
      height: 32,
      borderRadius: 'var(--radius-pill)',
      border: 'none',
      padding: 4,
      cursor: 'inherit',
      display: 'inline-flex',
      justifyContent: checked ? 'flex-end' : 'flex-start',
      alignItems: 'center',
      background: checked ? 'var(--gradient-hype)' : 'var(--surface-container-highest)',
      transition: 'background var(--duration-base) linear',
      flex: '0 0 auto'
    }
  }, /*#__PURE__*/React.createElement("span", {
    style: {
      width: 24,
      height: 24,
      borderRadius: 'var(--radius-full)',
      background: 'var(--surface-container-lowest)',
      boxShadow: 'var(--elevation-press)',
      transition: 'transform var(--duration-base) var(--ease-spring)'
    }
  })), label);
}
Object.assign(__ds_scope, { Switch });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/forms/Switch.jsx", error: String((e && e.message) || e) }); }

// components/social/BookCover.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Book cover tile — the one sharp-cornered surface in the system (4px). */
function BookCover({
  src,
  title = '',
  author = '',
  width = 104,
  ratio = 1.5,
  badge,
  style,
  ...rest
}) {
  const height = Math.round(width * ratio);
  return /*#__PURE__*/React.createElement("div", _extends({
    style: {
      position: 'relative',
      width,
      flex: '0 0 auto',
      ...style
    }
  }, rest), /*#__PURE__*/React.createElement("div", {
    style: {
      width,
      height,
      borderRadius: 'var(--radius-cover)',
      overflow: 'hidden',
      boxShadow: 'var(--elevation-1)',
      background: src ? `center/cover no-repeat url(${src})` : 'var(--gradient-hype)',
      display: 'flex',
      alignItems: 'flex-end',
      padding: src ? 0 : 10,
      boxSizing: 'border-box'
    }
  }, !src && width >= 64 && /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-display)',
      fontWeight: 900,
      fontSize: Math.max(11, Math.round(width * 0.12)),
      lineHeight: 1.15,
      letterSpacing: '-0.01em',
      color: 'var(--on-primary)',
      textTransform: 'uppercase',
      overflowWrap: 'break-word',
      wordBreak: 'normal',
      hyphens: 'none',
      display: '-webkit-box',
      WebkitBoxOrient: 'vertical',
      WebkitLineClamp: 3,
      overflow: 'hidden'
    }
  }, title)), badge && /*#__PURE__*/React.createElement("span", {
    style: {
      position: 'absolute',
      top: -8,
      left: -6
    }
  }, /*#__PURE__*/React.createElement(__ds_scope.Badge, {
    tone: "secondary",
    icon: "flame"
  }, badge)), author && /*#__PURE__*/React.createElement("div", {
    style: {
      marginTop: 8,
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--label-sm-size)',
      fontWeight: 500,
      color: 'var(--on-surface-variant)'
    }
  }, author));
}
Object.assign(__ds_scope, { BookCover });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/social/BookCover.jsx", error: String((e && e.message) || e) }); }

// components/social/HypeButton.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
const SPARKS = [-70, -35, 0, 35, 70];

/** The "Hype" like button — bursts Sunset Orange sparkles on tap. */
function HypeButton({
  count = 0,
  hyped,
  onToggle,
  style,
  ...rest
}) {
  const [burst, setBurst] = React.useState(0);
  const on = !!hyped;
  const fire = () => {
    setBurst(b => b + 1);
    onToggle && onToggle(!on);
  };
  return /*#__PURE__*/React.createElement("button", _extends({
    onClick: fire,
    "aria-pressed": on,
    style: {
      position: 'relative',
      display: 'inline-flex',
      alignItems: 'center',
      gap: 8,
      height: 40,
      padding: '0 16px',
      border: 'none',
      borderRadius: 'var(--radius-pill)',
      cursor: 'pointer',
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--label-bold-size)',
      fontWeight: 700,
      background: on ? 'var(--secondary-fixed)' : 'transparent',
      color: on ? 'var(--on-secondary-fixed-variant)' : 'var(--on-surface-variant)',
      transition: 'background var(--duration-base) linear, color var(--duration-base) linear',
      ...style
    }
  }, rest), /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: "flame",
    size: 18,
    color: on ? 'var(--secondary)' : 'currentColor'
  }), count > 0 ? count.toLocaleString() : 'Hype', burst > 0 && /*#__PURE__*/React.createElement("span", {
    key: burst,
    "aria-hidden": "true",
    style: {
      position: 'absolute',
      inset: 0,
      pointerEvents: 'none'
    }
  }, SPARKS.map((deg, i) => /*#__PURE__*/React.createElement("span", {
    key: i,
    style: {
      position: 'absolute',
      left: 20,
      top: 18,
      width: 6,
      height: 6,
      borderRadius: 'var(--radius-full)',
      background: i % 2 ? 'var(--secondary-container)' : 'var(--primary-container)',
      animation: `vslHypeSpark var(--duration-burst) var(--ease-out-expressive) forwards`,
      transform: `rotate(${deg}deg)`
    }
  }))), /*#__PURE__*/React.createElement("style", null, '@keyframes vslHypeSpark{0%{opacity:1;translate:0 0;scale:1}100%{opacity:0;translate:0 -26px;scale:.4}}'));
}
Object.assign(__ds_scope, { HypeButton });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/social/HypeButton.jsx", error: String((e && e.message) || e) }); }

// components/social/InteractionCard.jsx
try { (() => {
function _extends() { return _extends = Object.assign ? Object.assign.bind() : function (n) { for (var e = 1; e < arguments.length; e++) { var t = arguments[e]; for (var r in t) ({}).hasOwnProperty.call(t, r) && (n[r] = t[r]); } return n; }, _extends.apply(null, arguments); }
/** Social feed card: avatar header, content body, Hype / Discuss / Share footer. */
function InteractionCard({
  user = {},
  timestamp,
  body,
  book,
  tags = [],
  hypeCount = 0,
  hyped,
  onToggleHype,
  commentCount = 0,
  onDiscuss,
  onShare,
  style,
  ...rest
}) {
  return /*#__PURE__*/React.createElement(__ds_scope.Card, _extends({
    padding: "var(--card-padding-lg)",
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-sm)',
      ...style
    }
  }, rest), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 12
    }
  }, /*#__PURE__*/React.createElement(__ds_scope.Avatar, {
    name: user.name,
    src: user.avatar,
    size: 44,
    live: user.live
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      flex: 1,
      minWidth: 0
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--label-bold-size)',
      fontWeight: 700,
      color: 'var(--on-surface)'
    }
  }, user.name), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--label-sm-size)',
      fontWeight: 500,
      color: 'var(--on-surface-variant)'
    }
  }, user.handle ? user.handle + ' · ' : '', timestamp)), /*#__PURE__*/React.createElement(__ds_scope.IconButton, {
    icon: "more-horizontal",
    label: "More",
    variant: "plain",
    size: 36
  })), body && /*#__PURE__*/React.createElement("p", {
    style: {
      margin: 0,
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-md-size)',
      lineHeight: 'var(--body-md-lh)',
      color: 'var(--on-surface)',
      textWrap: 'pretty'
    }
  }, body), book && /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 16,
      alignItems: 'center',
      padding: 12,
      borderRadius: 'var(--radius-default)',
      background: 'var(--surface-container-low)'
    }
  }, /*#__PURE__*/React.createElement(__ds_scope.BookCover, {
    src: book.cover,
    title: book.title,
    width: 64
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      minWidth: 0
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-display)',
      fontSize: 'var(--body-md-size)',
      fontWeight: 700,
      color: 'var(--on-surface)'
    }
  }, book.title), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--label-sm-size)',
      color: 'var(--on-surface-variant)'
    }
  }, book.author), book.rating != null && /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 2,
      marginTop: 6
    }
  }, [0, 1, 2, 3, 4].map(i => /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    key: i,
    name: "star",
    size: 14,
    color: i < book.rating ? 'var(--secondary-container)' : 'var(--outline-variant)'
  }))))), tags.length > 0 && /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexWrap: 'wrap',
      gap: 8
    }
  }, tags.map(t => /*#__PURE__*/React.createElement(__ds_scope.Chip, {
    key: t,
    size: "sm"
  }, t))), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 4,
      borderTop: '1px solid var(--surface-container-high)',
      paddingTop: 8,
      marginTop: 4
    }
  }, /*#__PURE__*/React.createElement(__ds_scope.HypeButton, {
    count: hypeCount,
    hyped: hyped,
    onToggle: onToggleHype
  }), /*#__PURE__*/React.createElement("button", {
    onClick: onDiscuss,
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      gap: 8,
      height: 40,
      padding: '0 16px',
      border: 'none',
      background: 'transparent',
      borderRadius: 'var(--radius-pill)',
      cursor: 'pointer',
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--label-bold-size)',
      fontWeight: 700,
      color: 'var(--on-surface-variant)'
    }
  }, /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: "message-circle",
    size: 18
  }), commentCount > 0 ? commentCount : 'Discuss'), /*#__PURE__*/React.createElement("button", {
    onClick: onShare,
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      gap: 8,
      height: 40,
      padding: '0 16px',
      border: 'none',
      background: 'transparent',
      borderRadius: 'var(--radius-pill)',
      cursor: 'pointer',
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--label-bold-size)',
      fontWeight: 700,
      color: 'var(--on-surface-variant)',
      marginLeft: 'auto'
    }
  }, /*#__PURE__*/React.createElement(__ds_scope.Icon, {
    name: "share-2",
    size: 18
  }), "Share")));
}
Object.assign(__ds_scope, { InteractionCard });
})(); } catch (e) { __ds_ns.__errors.push({ path: "components/social/InteractionCard.jsx", error: String((e && e.message) || e) }); }

// ui_kits/mobile_app/AccountScreen.jsx
try { (() => {
const {
  Card,
  Avatar,
  Badge,
  Chip,
  Switch,
  Button,
  Icon,
  ProgressBar,
  BookCover
} = window.VividSocialLibraryDesignSystem_958712;
function Stat({
  n,
  l
}) {
  return /*#__PURE__*/React.createElement("div", {
    style: {
      flex: 1,
      textAlign: 'center'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-display)',
      fontWeight: 900,
      fontSize: 22,
      letterSpacing: '-0.01em',
      color: 'var(--on-surface)'
    }
  }, n), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 11,
      fontWeight: 500,
      color: 'var(--on-surface-variant)'
    }
  }, l));
}
function AccountScreen() {
  const D = window.VSL_DATA;
  const [pub, setPub] = React.useState(true);
  const [notify, setNotify] = React.useState(true);
  return /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-md)',
      padding: 'var(--stack-md) var(--container-margin) var(--stack-md)'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 16
    }
  }, /*#__PURE__*/React.createElement(Avatar, {
    name: D.me.name,
    size: 76,
    live: true
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      flex: 1,
      minWidth: 0
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-display)',
      fontWeight: 800,
      fontSize: 22,
      letterSpacing: '-0.01em'
    }
  }, D.me.name), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 13,
      color: 'var(--on-surface-variant)',
      marginBottom: 8
    }
  }, D.me.handle, " \xB7 3-book streak"), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 6
    }
  }, /*#__PURE__*/React.createElement(Badge, {
    tone: "tertiary",
    icon: "trending-up"
  }, "Level 7"), /*#__PURE__*/React.createElement(Badge, {
    tone: "secondary",
    icon: "flame"
  }, "Sprinter")))), /*#__PURE__*/React.createElement(Card, {
    padding: "var(--card-padding)",
    style: {
      display: 'flex'
    }
  }, /*#__PURE__*/React.createElement(Stat, {
    n: "128",
    l: "Books"
  }), /*#__PURE__*/React.createElement(Stat, {
    n: "41",
    l: "Clubs"
  }), /*#__PURE__*/React.createElement(Stat, {
    n: "12.4k",
    l: "Hypes"
  }), /*#__PURE__*/React.createElement(Stat, {
    n: "892",
    l: "Friends"
  })), /*#__PURE__*/React.createElement("div", null, /*#__PURE__*/React.createElement(SectionHeader, {
    title: "Reading Goal"
  }), /*#__PURE__*/React.createElement(Card, {
    padding: "var(--card-padding)",
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 10
    }
  }, /*#__PURE__*/React.createElement(ProgressBar, {
    value: 72,
    label: "36 of 50 books this year",
    showValue: true
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 10,
      fontFamily: 'var(--font-body)',
      fontSize: 13,
      color: 'var(--on-surface-variant)'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "zap",
    size: 16,
    color: "var(--tertiary)"
  }), "7-day streak. 22 pages to beat yesterday."))), /*#__PURE__*/React.createElement("div", null, /*#__PURE__*/React.createElement(SectionHeader, {
    title: "Your Genres"
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexWrap: 'wrap',
      gap: 8
    }
  }, D.genres.map(g => /*#__PURE__*/React.createElement(Chip, {
    key: g.label,
    selected: true
  }, g.emoji + ' ' + g.label)), /*#__PURE__*/React.createElement(Chip, {
    icon: "plus"
  }, "Add"))), /*#__PURE__*/React.createElement(Card, {
    padding: "var(--card-padding)",
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 16
    }
  }, /*#__PURE__*/React.createElement(Switch, {
    checked: pub,
    onChange: setPub,
    label: "Public reading activity"
  }), /*#__PURE__*/React.createElement(Switch, {
    checked: notify,
    onChange: setNotify,
    label: "Squad notifications"
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 10,
      fontFamily: 'var(--font-body)',
      fontSize: 15,
      color: 'var(--on-surface-variant)'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "settings",
    size: 18
  }), "Settings and privacy"), /*#__PURE__*/React.createElement(Button, {
    variant: "ghost",
    fullWidth: true
  }, "Share profile")));
}
Object.assign(window, {
  AccountScreen,
  Stat
});
})(); } catch (e) { __ds_ns.__errors.push({ path: "ui_kits/mobile_app/AccountScreen.jsx", error: String((e && e.message) || e) }); }

// ui_kits/mobile_app/AppShell.jsx
try { (() => {
const {
  Icon,
  Avatar,
  Badge
} = window.VividSocialLibraryDesignSystem_958712;
function StatusBar() {
  return /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      justifyContent: 'space-between',
      alignItems: 'center',
      padding: '10px 24px 0',
      fontFamily: 'var(--font-body)',
      fontSize: 13,
      fontWeight: 700,
      color: 'var(--on-surface)'
    }
  }, /*#__PURE__*/React.createElement("span", null, "9:41"), /*#__PURE__*/React.createElement("span", {
    style: {
      display: 'flex',
      gap: 6,
      alignItems: 'center'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "signal",
    size: 14
  }), /*#__PURE__*/React.createElement(Icon, {
    name: "wifi",
    size: 14
  }), /*#__PURE__*/React.createElement(Icon, {
    name: "battery-full",
    size: 16
  })));
}
function TopBar({
  title,
  wordmark,
  onCompose
}) {
  return /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 12,
      padding: '10px var(--container-margin) 14px',
      background: 'var(--surface-container-lowest)',
      borderBottom: '1px solid var(--surface-container-high)'
    }
  }, wordmark ? /*#__PURE__*/React.createElement("div", {
    style: {
      flex: 1,
      fontFamily: 'var(--font-display)',
      fontWeight: 900,
      fontSize: 22,
      letterSpacing: '-0.02em',
      color: 'var(--on-surface)'
    }
  }, "Bookclub") : /*#__PURE__*/React.createElement("div", {
    style: {
      flex: 1,
      textAlign: 'center',
      fontFamily: 'var(--font-display)',
      fontWeight: 800,
      fontSize: 18,
      color: 'var(--on-surface)'
    }
  }, title), /*#__PURE__*/React.createElement("span", {
    style: {
      position: 'relative',
      display: 'inline-flex'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "bell",
    size: 22,
    color: "var(--primary)"
  }), /*#__PURE__*/React.createElement("span", {
    style: {
      position: 'absolute',
      top: -2,
      right: -2,
      width: 8,
      height: 8,
      borderRadius: 'var(--radius-full)',
      background: 'var(--secondary-container)'
    }
  })), onCompose && /*#__PURE__*/React.createElement("button", {
    onClick: onCompose,
    "aria-label": "New post",
    style: {
      border: 'none',
      background: 'transparent',
      cursor: 'pointer',
      display: 'inline-flex'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "plus",
    size: 22,
    color: "var(--primary)"
  })), /*#__PURE__*/React.createElement(Avatar, {
    name: window.VSL_DATA.me.name,
    size: 32
  }));
}
const NAV = [{
  id: 'home',
  icon: 'house',
  label: 'Home'
}, {
  id: 'discover',
  icon: 'compass',
  label: 'Discover'
}, {
  id: 'library',
  icon: 'book-open',
  label: 'Library'
}, {
  id: 'clubs',
  icon: 'users',
  label: 'Clubs'
}, {
  id: 'account',
  icon: 'settings',
  label: 'Account'
}];
function BottomNav({
  tab,
  onTab
}) {
  return /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 2,
      padding: '10px 8px 22px',
      background: 'var(--surface-container-lowest)',
      borderTop: '1px solid var(--surface-container-high)'
    }
  }, NAV.map(n => {
    const on = n.id === tab;
    return /*#__PURE__*/React.createElement("button", {
      key: n.id,
      onClick: () => onTab(n.id),
      style: {
        flex: 1,
        minHeight: 'var(--tap-target)',
        border: 'none',
        background: 'transparent',
        cursor: 'pointer',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        gap: 4,
        fontFamily: 'var(--font-body)',
        fontSize: 11,
        fontWeight: on ? 700 : 500,
        color: on ? 'var(--primary)' : 'var(--on-surface-variant)'
      }
    }, /*#__PURE__*/React.createElement(Icon, {
      name: n.icon,
      size: 22
    }), n.label);
  }));
}
function Phone({
  children
}) {
  return /*#__PURE__*/React.createElement("div", {
    style: {
      width: 390,
      height: 844,
      background: 'var(--surface)',
      borderRadius: 44,
      boxShadow: 'var(--elevation-3)',
      overflow: 'hidden',
      position: 'relative',
      display: 'flex',
      flexDirection: 'column'
    }
  }, children);
}
function SectionHeader({
  title,
  action,
  onAction
}) {
  return /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'baseline',
      justifyContent: 'space-between',
      marginBottom: 'var(--stack-sm)'
    }
  }, /*#__PURE__*/React.createElement("h2", {
    style: {
      margin: 0,
      fontFamily: 'var(--font-display)',
      fontSize: 22,
      fontWeight: 800,
      letterSpacing: '-0.02em',
      color: 'var(--on-surface)'
    }
  }, title), action && /*#__PURE__*/React.createElement("span", {
    onClick: onAction,
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      fontWeight: 700,
      color: 'var(--primary)',
      cursor: 'pointer'
    }
  }, action));
}
Object.assign(window, {
  StatusBar,
  TopBar,
  BottomNav,
  Phone,
  SectionHeader,
  NAV
});
})(); } catch (e) { __ds_ns.__errors.push({ path: "ui_kits/mobile_app/AppShell.jsx", error: String((e && e.message) || e) }); }

// ui_kits/mobile_app/AuthScreens.jsx
try { (() => {
const {
  Button,
  Input,
  Icon,
  Card
} = window.VividSocialLibraryDesignSystem_958712;
function BrandTile() {
  return /*#__PURE__*/React.createElement("div", {
    style: {
      width: 96,
      height: 96,
      borderRadius: 'var(--radius-md)',
      background: 'var(--surface-container-lowest)',
      boxShadow: 'var(--elevation-1)',
      display: 'flex',
      flexDirection: 'column',
      alignItems: 'center',
      justifyContent: 'center',
      gap: 4,
      margin: '0 auto'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "book-heart",
    size: 34,
    color: "var(--primary)"
  }), /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 11,
      fontWeight: 700,
      color: 'var(--primary)'
    }
  }, "Bookclub"));
}
function LoginScreen({
  onLogin,
  onSignup
}) {
  return /*#__PURE__*/React.createElement("div", {
    style: {
      padding: '48px var(--container-margin) var(--stack-md)',
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-md)'
    }
  }, /*#__PURE__*/React.createElement(BrandTile, null), /*#__PURE__*/React.createElement("div", {
    style: {
      textAlign: 'center'
    }
  }, /*#__PURE__*/React.createElement("h1", {
    style: {
      margin: '0 0 6px',
      fontFamily: 'var(--font-display)',
      fontWeight: 900,
      fontSize: 34,
      letterSpacing: '-0.02em',
      color: 'var(--on-surface)'
    }
  }, "Welcome Back"), /*#__PURE__*/React.createElement("p", {
    style: {
      margin: 0,
      fontFamily: 'var(--font-body)',
      fontSize: 15,
      color: 'var(--on-surface-variant)'
    }
  }, "Ready to spill the tea on your latest read?")), /*#__PURE__*/React.createElement(Card, {
    padding: "0",
    style: {
      overflow: 'hidden'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 12,
      padding: '0 18px',
      height: 58,
      borderBottom: '1px solid var(--surface-container-high)'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "mail",
    size: 20,
    color: "var(--on-surface-variant)"
  }), /*#__PURE__*/React.createElement("input", {
    placeholder: "Email Address",
    style: {
      flex: 1,
      border: 'none',
      outline: 'none',
      background: 'transparent',
      fontFamily: 'var(--font-body)',
      fontSize: 16,
      color: 'var(--on-surface)'
    }
  })), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 12,
      padding: '0 18px',
      height: 58
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "lock",
    size: 20,
    color: "var(--on-surface-variant)"
  }), /*#__PURE__*/React.createElement("input", {
    type: "password",
    placeholder: "Password",
    style: {
      flex: 1,
      border: 'none',
      outline: 'none',
      background: 'transparent',
      fontFamily: 'var(--font-body)',
      fontSize: 16,
      color: 'var(--on-surface)'
    }
  }), /*#__PURE__*/React.createElement(Icon, {
    name: "eye",
    size: 20,
    color: "var(--on-surface-variant)"
  }))), /*#__PURE__*/React.createElement("div", {
    style: {
      textAlign: 'right',
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      fontWeight: 700,
      color: 'var(--primary)'
    }
  }, "Forgot Password?"), /*#__PURE__*/React.createElement(Button, {
    variant: "primary",
    size: "lg",
    fullWidth: true,
    onClick: onLogin
  }, "Login to the Squad"), /*#__PURE__*/React.createElement("div", {
    style: {
      textAlign: 'center',
      fontFamily: 'var(--font-body)',
      fontSize: 12,
      fontWeight: 700,
      letterSpacing: '.1em',
      color: 'var(--on-surface-variant)'
    }
  }, "OR CONTINUE WITH"), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 16,
      justifyContent: 'center'
    }
  }, ['chrome', 'facebook'].map(i => /*#__PURE__*/React.createElement("span", {
    key: i,
    style: {
      width: 56,
      height: 56,
      borderRadius: 'var(--radius-full)',
      background: 'var(--surface-container-lowest)',
      boxShadow: 'var(--elevation-1)',
      display: 'inline-flex',
      alignItems: 'center',
      justifyContent: 'center'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: i,
    size: 24,
    color: "var(--on-surface)"
  })))), /*#__PURE__*/React.createElement("div", {
    style: {
      textAlign: 'center',
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      color: 'var(--on-surface-variant)'
    }
  }, "New here? ", /*#__PURE__*/React.createElement("span", {
    onClick: onSignup,
    style: {
      color: 'var(--primary)',
      fontWeight: 700,
      cursor: 'pointer'
    }
  }, "Join the Club")));
}
function SignupScreen({
  onDone,
  onLogin
}) {
  const rows = [{
    label: 'Full Name',
    placeholder: 'e.g. Alex Readsalot'
  }, {
    label: 'Email Address',
    placeholder: 'you@vibes.com'
  }, {
    label: 'Create Secret Cipher',
    placeholder: '••••••••',
    eye: true
  }];
  return /*#__PURE__*/React.createElement("div", {
    style: {
      padding: '40px var(--container-margin) var(--stack-md)',
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-md)'
    }
  }, /*#__PURE__*/React.createElement("div", null, /*#__PURE__*/React.createElement("h1", {
    style: {
      margin: '0 0 8px',
      fontFamily: 'var(--font-display)',
      fontWeight: 900,
      fontSize: 38,
      lineHeight: '42px',
      letterSpacing: '-0.02em',
      color: 'var(--on-surface)'
    }
  }, "Join the Squad \uD83D\uDD25"), /*#__PURE__*/React.createElement("p", {
    style: {
      margin: 0,
      fontFamily: 'var(--font-body)',
      fontSize: 16,
      color: 'var(--on-surface-variant)'
    }
  }, "Start sharing your reading journey with friends.")), /*#__PURE__*/React.createElement(Card, {
    padding: "0",
    style: {
      overflow: 'hidden'
    }
  }, rows.map((r, i) => /*#__PURE__*/React.createElement("div", {
    key: r.label,
    style: {
      padding: '14px 18px',
      borderBottom: i < rows.length - 1 ? '1px solid var(--surface-container-high)' : 'none',
      display: 'flex',
      flexDirection: 'column',
      gap: 6
    }
  }, /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      fontWeight: 700,
      color: 'var(--on-surface)'
    }
  }, r.label), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 10
    }
  }, /*#__PURE__*/React.createElement("input", {
    placeholder: r.placeholder,
    style: {
      flex: 1,
      border: 'none',
      outline: 'none',
      background: 'transparent',
      fontFamily: 'var(--font-body)',
      fontSize: 16,
      color: 'var(--on-surface)'
    }
  }), r.eye && /*#__PURE__*/React.createElement(Icon, {
    name: "eye-off",
    size: 20,
    color: "var(--on-surface-variant)"
  }))))), /*#__PURE__*/React.createElement(Button, {
    variant: "primary",
    size: "lg",
    fullWidth: true,
    iconRight: "rocket",
    onClick: onDone
  }, "Sign Up & Start Hyping"), /*#__PURE__*/React.createElement("div", {
    style: {
      textAlign: 'center',
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      color: 'var(--on-surface-variant)'
    }
  }, "Already a member? ", /*#__PURE__*/React.createElement("span", {
    onClick: onLogin,
    style: {
      color: 'var(--primary)',
      fontWeight: 700,
      cursor: 'pointer'
    }
  }, "Sign in")));
}
Object.assign(window, {
  LoginScreen,
  SignupScreen,
  BrandTile
});
})(); } catch (e) { __ds_ns.__errors.push({ path: "ui_kits/mobile_app/AuthScreens.jsx", error: String((e && e.message) || e) }); }

// ui_kits/mobile_app/ClubsScreen.jsx
try { (() => {
const {
  Card,
  BookCover,
  Chip,
  Button,
  Icon,
  Avatar,
  IconButton
} = window.VividSocialLibraryDesignSystem_958712;
function SquadCard({
  s,
  onOpen
}) {
  return /*#__PURE__*/React.createElement(Card, {
    padding: "var(--card-padding)",
    interactive: true,
    onClick: onOpen,
    style: {
      width: 268,
      flex: '0 0 auto',
      display: 'flex',
      flexDirection: 'column',
      gap: 12
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      position: 'relative',
      height: 112,
      borderRadius: 'var(--radius-default)',
      background: 'var(--gradient-hype)',
      overflow: 'hidden'
    }
  }, /*#__PURE__*/React.createElement("span", {
    style: {
      position: 'absolute',
      top: 10,
      left: 10,
      display: 'inline-flex',
      alignItems: 'center',
      gap: 6,
      height: 26,
      padding: '0 10px',
      borderRadius: 'var(--radius-pill)',
      background: 'var(--surface-container-lowest)',
      fontFamily: 'var(--font-body)',
      fontSize: 12,
      fontWeight: 700,
      color: 'var(--on-surface)'
    }
  }, s.status === 'Active now' && /*#__PURE__*/React.createElement("span", {
    style: {
      width: 8,
      height: 8,
      borderRadius: 'var(--radius-full)',
      background: 'var(--tertiary-fixed-dim)'
    }
  }), s.status)), /*#__PURE__*/React.createElement("div", null, /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-display)',
      fontSize: 18,
      fontWeight: 800,
      letterSpacing: '-0.01em',
      color: 'var(--on-surface)'
    }
  }, s.name), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      color: 'var(--on-surface-variant)'
    }
  }, s.body)), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between'
    }
  }, /*#__PURE__*/React.createElement("span", {
    style: {
      display: 'flex',
      alignItems: 'center'
    }
  }, ['Mira O', 'Jae L', 'Priya S'].slice(0, s.members).map((n, i) => /*#__PURE__*/React.createElement("span", {
    key: n,
    style: {
      marginLeft: i ? -10 : 0
    }
  }, /*#__PURE__*/React.createElement(Avatar, {
    name: n,
    size: 30
  }))), s.extra > 0 && /*#__PURE__*/React.createElement("span", {
    style: {
      marginLeft: -10,
      width: 30,
      height: 30,
      borderRadius: 'var(--radius-full)',
      background: 'var(--secondary-fixed)',
      color: 'var(--on-secondary-fixed-variant)',
      fontFamily: 'var(--font-body)',
      fontSize: 12,
      fontWeight: 700,
      display: 'inline-flex',
      alignItems: 'center',
      justifyContent: 'center'
    }
  }, "+", s.extra)), /*#__PURE__*/React.createElement("span", {
    style: {
      position: 'relative',
      display: 'inline-flex'
    }
  }, /*#__PURE__*/React.createElement(IconButton, {
    icon: "message-circle",
    label: "Open thread",
    variant: "tonal",
    size: 38
  }), s.unread && /*#__PURE__*/React.createElement("span", {
    style: {
      position: 'absolute',
      top: 0,
      right: 0,
      width: 10,
      height: 10,
      borderRadius: 'var(--radius-full)',
      background: 'var(--secondary-container)',
      boxShadow: '0 0 0 2px var(--surface-container-lowest)'
    }
  }))));
}
function ClubsScreen({
  onOpen
}) {
  const D = window.VSL_DATA;
  const [joined, setJoined] = React.useState({});
  return /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-lg)',
      padding: 'var(--stack-md) 0 var(--stack-md)'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      padding: '0 var(--container-margin)'
    }
  }, /*#__PURE__*/React.createElement(SectionHeader, {
    title: "Your Squads",
    action: "View All"
  })), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 'var(--gutter)',
      overflowX: 'auto',
      padding: '0 var(--container-margin)',
      marginTop: 'calc(-1 * var(--stack-lg) + var(--stack-sm))'
    }
  }, D.squads.map(s => /*#__PURE__*/React.createElement(SquadCard, {
    key: s.name,
    s: s,
    onOpen: onOpen
  }))), /*#__PURE__*/React.createElement("div", {
    style: {
      padding: '0 var(--container-margin)'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      marginBottom: 'var(--stack-sm)'
    }
  }, /*#__PURE__*/React.createElement("h2", {
    style: {
      margin: 0,
      fontFamily: 'var(--font-display)',
      fontSize: 22,
      fontWeight: 800,
      letterSpacing: '-0.02em',
      color: 'var(--on-surface)'
    }
  }, "Trending Nooks"), /*#__PURE__*/React.createElement(IconButton, {
    icon: "sliders-horizontal",
    label: "Filter",
    variant: "tonal",
    size: 38
  })), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-sm)'
    }
  }, D.nooks.map(n => /*#__PURE__*/React.createElement(Card, {
    key: n.title,
    padding: "var(--card-padding)",
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 14
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 14
    }
  }, /*#__PURE__*/React.createElement(BookCover, {
    title: n.title,
    width: 72
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      flex: 1,
      minWidth: 0,
      display: 'flex',
      flexDirection: 'column',
      gap: 8
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 8
    }
  }, n.tags.map((t, i) => /*#__PURE__*/React.createElement("span", {
    key: t,
    style: {
      height: 26,
      padding: '0 10px',
      borderRadius: 'var(--radius-pill)',
      display: 'inline-flex',
      alignItems: 'center',
      fontFamily: 'var(--font-body)',
      fontSize: 13,
      fontWeight: 700,
      background: i === 0 ? 'var(--tertiary-fixed)' : 'var(--secondary-fixed)',
      color: i === 0 ? 'var(--on-tertiary-fixed-variant)' : 'var(--on-secondary-fixed-variant)'
    }
  }, t))), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-display)',
      fontSize: 18,
      fontWeight: 800,
      letterSpacing: '-0.01em',
      color: 'var(--on-surface)'
    }
  }, n.title), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 6,
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      color: 'var(--on-surface-variant)'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "users",
    size: 16
  }), n.members))), /*#__PURE__*/React.createElement(Button, {
    variant: n.cta === 'Join Nook' ? 'primary' : 'tonal',
    size: "md",
    fullWidth: true,
    onClick: () => setJoined(j => ({
      ...j,
      [n.title]: true
    }))
  }, joined[n.title] ? 'Joined' : n.cta))))));
}
Object.assign(window, {
  ClubsScreen,
  SquadCard
});
})(); } catch (e) { __ds_ns.__errors.push({ path: "ui_kits/mobile_app/ClubsScreen.jsx", error: String((e && e.message) || e) }); }

// ui_kits/mobile_app/DiscoverScreen.jsx
try { (() => {
const {
  SearchField,
  Chip,
  BookCover,
  Card,
  Icon,
  Button
} = window.VividSocialLibraryDesignSystem_958712;
function RatingPill({
  value
}) {
  return /*#__PURE__*/React.createElement("span", {
    style: {
      position: 'absolute',
      top: 8,
      right: 8,
      display: 'inline-flex',
      alignItems: 'center',
      gap: 4,
      height: 26,
      padding: '0 10px',
      borderRadius: 'var(--radius-pill)',
      background: 'rgba(25,28,29,.55)',
      backdropFilter: 'blur(6px)',
      color: '#fff',
      fontFamily: 'var(--font-body)',
      fontSize: 12,
      fontWeight: 700
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "star",
    size: 12,
    color: "var(--secondary-container)"
  }), value);
}
function DiscoverScreen({
  onOpenBook
}) {
  const D = window.VSL_DATA;
  const [q, setQ] = React.useState('');
  const [genre, setGenre] = React.useState('All Time Hype');
  const [hyped, setHyped] = React.useState({});
  return /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-lg)',
      padding: 'var(--stack-md) var(--container-margin) var(--stack-md)'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-sm)'
    }
  }, /*#__PURE__*/React.createElement(SearchField, {
    value: q,
    onChange: setQ,
    placeholder: "Search books, genres\u2026"
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 8,
      overflowX: 'auto',
      paddingBottom: 4
    }
  }, D.genres.map(g => /*#__PURE__*/React.createElement(Chip, {
    key: g.label,
    selected: g.label === genre,
    onClick: () => setGenre(g.label),
    style: {
      flex: '0 0 auto'
    }
  }, g.emoji + ' ' + g.label)))), /*#__PURE__*/React.createElement("div", null, /*#__PURE__*/React.createElement(SectionHeader, {
    title: "New & Noteworthy",
    action: "See All"
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 'var(--gutter)',
      overflowX: 'auto',
      paddingBottom: 4
    }
  }, D.noteworthy.map(b => /*#__PURE__*/React.createElement("div", {
    key: b.title,
    onClick: onOpenBook,
    style: {
      width: 148,
      flex: '0 0 auto',
      cursor: 'pointer'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      position: 'relative'
    }
  }, /*#__PURE__*/React.createElement(BookCover, {
    title: b.title,
    width: 148,
    ratio: 1.42
  }), /*#__PURE__*/React.createElement(RatingPill, {
    value: b.rating
  })), /*#__PURE__*/React.createElement("div", {
    style: {
      marginTop: 8,
      fontFamily: 'var(--font-body)',
      fontSize: 15,
      fontWeight: 700,
      color: 'var(--on-surface)',
      whiteSpace: 'nowrap',
      overflow: 'hidden',
      textOverflow: 'ellipsis'
    }
  }, b.title), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 13,
      color: 'var(--on-surface-variant)'
    }
  }, b.author))))), /*#__PURE__*/React.createElement("div", null, /*#__PURE__*/React.createElement(SectionHeader, {
    title: "The Hype List"
  }), /*#__PURE__*/React.createElement(Card, {
    padding: "0",
    style: {
      overflow: 'hidden'
    }
  }, D.hypeList.map((b, i) => /*#__PURE__*/React.createElement("div", {
    key: b.title,
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 14,
      padding: '12px 14px',
      borderBottom: i < 2 ? '1px solid var(--surface-container-high)' : 'none'
    }
  }, /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-display)',
      fontSize: 20,
      fontWeight: 800,
      color: 'var(--outline)',
      width: 18
    }
  }, i + 1), /*#__PURE__*/React.createElement(BookCover, {
    title: b.title,
    width: 44
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      flex: 1,
      minWidth: 0
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 15,
      fontWeight: 500,
      color: 'var(--on-surface)',
      whiteSpace: 'nowrap',
      overflow: 'hidden',
      textOverflow: 'ellipsis'
    }
  }, b.title), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 13,
      color: 'var(--on-surface-variant)'
    }
  }, b.author)), /*#__PURE__*/React.createElement("button", {
    onClick: () => setHyped(h => ({
      ...h,
      [b.title]: !h[b.title]
    })),
    style: {
      display: 'inline-flex',
      alignItems: 'center',
      gap: 6,
      height: 36,
      padding: '0 14px',
      border: 'none',
      borderRadius: 'var(--radius-pill)',
      cursor: 'pointer',
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      fontWeight: 700,
      background: hyped[b.title] ? 'var(--secondary-fixed)' : 'var(--surface-container)',
      color: hyped[b.title] ? 'var(--on-secondary-fixed-variant)' : 'var(--primary)'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "flame",
    size: 14
  }), "Hype"))))));
}
Object.assign(window, {
  DiscoverScreen,
  RatingPill
});
})(); } catch (e) { __ds_ns.__errors.push({ path: "ui_kits/mobile_app/DiscoverScreen.jsx", error: String((e && e.message) || e) }); }

// ui_kits/mobile_app/HomeScreen.jsx
try { (() => {
const {
  Card,
  BookCover,
  ProgressBar,
  Avatar,
  Icon,
  HypeButton
} = window.VividSocialLibraryDesignSystem_958712;
function CurrentReadCard({
  onOpen
}) {
  const b = window.VSL_DATA.currentRead;
  return /*#__PURE__*/React.createElement(Card, {
    padding: "var(--card-padding)",
    interactive: true,
    onClick: onOpen,
    style: {
      display: 'flex',
      gap: 14
    }
  }, /*#__PURE__*/React.createElement(BookCover, {
    title: b.title,
    width: 78
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      flex: 1,
      minWidth: 0,
      display: 'flex',
      flexDirection: 'column',
      gap: 4
    }
  }, /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 12,
      fontWeight: 700,
      letterSpacing: '.08em',
      color: 'var(--primary)'
    }
  }, b.genre), /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-display)',
      fontSize: 18,
      fontWeight: 800,
      letterSpacing: '-0.01em',
      color: 'var(--on-surface)'
    }
  }, b.title), /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      color: 'var(--on-surface-variant)'
    }
  }, b.author), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      justifyContent: 'space-between',
      alignItems: 'baseline',
      marginTop: 6
    }
  }, /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      fontWeight: 700,
      color: 'var(--primary)',
      whiteSpace: 'nowrap'
    }
  }, b.pct, "% Read"), /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 13,
      color: 'var(--on-surface-variant)',
      whiteSpace: 'nowrap'
    }
  }, b.page, " / ", b.pages, " pages")), /*#__PURE__*/React.createElement(ProgressBar, {
    value: b.pct,
    tone: "gradient"
  })));
}
function TrendingRail({
  onOpen
}) {
  return /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 'var(--gutter)',
      overflowX: 'auto',
      paddingBottom: 4
    }
  }, window.VSL_DATA.trending.map(b => /*#__PURE__*/React.createElement("div", {
    key: b.title,
    onClick: onOpen,
    style: {
      width: 116,
      flex: '0 0 auto',
      cursor: 'pointer'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      position: 'relative'
    }
  }, /*#__PURE__*/React.createElement(BookCover, {
    title: b.title,
    width: 116,
    ratio: 1.35
  }), /*#__PURE__*/React.createElement("span", {
    style: {
      position: 'absolute',
      left: 8,
      bottom: 8,
      display: 'inline-flex',
      alignItems: 'center',
      gap: 4,
      height: 24,
      padding: '0 8px',
      borderRadius: 'var(--radius-pill)',
      background: 'rgba(25,28,29,.55)',
      backdropFilter: 'blur(6px)',
      color: '#fff',
      fontFamily: 'var(--font-body)',
      fontSize: 12,
      fontWeight: 700
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "flame",
    size: 12,
    color: "var(--secondary-container)"
  }), b.hype)), /*#__PURE__*/React.createElement("div", {
    style: {
      marginTop: 8,
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      fontWeight: 700,
      color: 'var(--on-surface)',
      whiteSpace: 'nowrap',
      overflow: 'hidden',
      textOverflow: 'ellipsis'
    }
  }, b.title), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 12,
      color: 'var(--on-surface-variant)'
    }
  }, b.author))));
}
function ActivityCard({
  a
}) {
  const [hyped, setHyped] = React.useState(false);
  return /*#__PURE__*/React.createElement(Card, {
    padding: "var(--card-padding)",
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 12
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 12
    }
  }, /*#__PURE__*/React.createElement(Avatar, {
    name: a.name,
    size: 40,
    live: !a.rating
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      flex: 1,
      minWidth: 0
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 15,
      color: 'var(--on-surface)'
    }
  }, /*#__PURE__*/React.createElement("strong", {
    style: {
      fontWeight: 700
    }
  }, a.name), " ", a.action), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 12,
      color: 'var(--on-surface-variant)'
    }
  }, a.time)), a.rating != null ? /*#__PURE__*/React.createElement("span", {
    style: {
      display: 'flex',
      gap: 2
    }
  }, [0, 1, 2, 3, 4].map(i => /*#__PURE__*/React.createElement(Icon, {
    key: i,
    name: "star",
    size: 14,
    color: i < a.rating ? 'var(--secondary-container)' : 'var(--outline-variant)'
  }))) : /*#__PURE__*/React.createElement("button", {
    onClick: () => setHyped(!hyped),
    "aria-label": "Hype",
    style: {
      border: 'none',
      background: 'transparent',
      cursor: 'pointer',
      display: 'inline-flex'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "heart",
    size: 20,
    color: hyped ? 'var(--secondary)' : 'var(--outline)'
  }))), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 12,
      padding: 12,
      borderRadius: 'var(--radius-default)',
      background: 'var(--surface-container-low)'
    }
  }, /*#__PURE__*/React.createElement(BookCover, {
    title: a.book,
    width: 52
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      minWidth: 0
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-display)',
      fontSize: 15,
      fontWeight: 700,
      color: 'var(--on-surface)'
    }
  }, a.book), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 13,
      lineHeight: '20px',
      color: 'var(--on-surface-variant)',
      textWrap: 'pretty'
    }
  }, a.quote ? '"' + a.quote + '"' : a.note))));
}
function HomeScreen({
  onOpenBook,
  onSeeAll
}) {
  const D = window.VSL_DATA;
  return /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-lg)',
      padding: 'var(--stack-md) var(--container-margin) var(--stack-md)'
    }
  }, /*#__PURE__*/React.createElement("div", null, /*#__PURE__*/React.createElement(SectionHeader, {
    title: "Your Current Read"
  }), /*#__PURE__*/React.createElement(CurrentReadCard, {
    onOpen: onOpenBook
  })), /*#__PURE__*/React.createElement("div", null, /*#__PURE__*/React.createElement(SectionHeader, {
    title: "What's Trending",
    action: "See All",
    onAction: onSeeAll
  }), /*#__PURE__*/React.createElement(TrendingRail, {
    onOpen: onOpenBook
  })), /*#__PURE__*/React.createElement("div", null, /*#__PURE__*/React.createElement(SectionHeader, {
    title: "Friend Activity"
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-sm)'
    }
  }, D.friendActivity.map(a => /*#__PURE__*/React.createElement(ActivityCard, {
    key: a.name,
    a: a
  })))));
}
Object.assign(window, {
  HomeScreen,
  CurrentReadCard,
  TrendingRail,
  ActivityCard
});
})(); } catch (e) { __ds_ns.__errors.push({ path: "ui_kits/mobile_app/HomeScreen.jsx", error: String((e && e.message) || e) }); }

// ui_kits/mobile_app/LibraryScreen.jsx
try { (() => {
const {
  Card,
  BookCover,
  Tabs,
  Button,
  Icon,
  ProgressBar
} = window.VividSocialLibraryDesignSystem_958712;
function LibraryScreen({
  onOpenBook
}) {
  const D = window.VSL_DATA;
  const [shelf, setShelf] = React.useState('Read');
  const books = D.shelf[shelf] || [];
  const b = D.currentRead;
  return /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-md)',
      padding: 'var(--stack-md) var(--container-margin) var(--stack-md)'
    }
  }, /*#__PURE__*/React.createElement("h1", {
    style: {
      margin: 0,
      fontFamily: 'var(--font-display)',
      fontWeight: 900,
      fontSize: 32,
      letterSpacing: '-0.02em',
      color: 'var(--on-surface)'
    }
  }, "My Shelf"), /*#__PURE__*/React.createElement(Card, {
    padding: "var(--card-padding)",
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 14
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 14
    }
  }, /*#__PURE__*/React.createElement(BookCover, {
    title: b.title,
    width: 70
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      flex: 1,
      minWidth: 0
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      justifyContent: 'space-between',
      alignItems: 'flex-start'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-display)',
      fontSize: 17,
      fontWeight: 800,
      color: 'var(--on-surface)'
    }
  }, b.title), /*#__PURE__*/React.createElement(Icon, {
    name: "more-horizontal",
    size: 20,
    color: "var(--on-surface-variant)"
  })), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      color: 'var(--on-surface-variant)',
      marginBottom: 12
    }
  }, b.author), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 12,
      fontWeight: 700,
      letterSpacing: '.06em',
      color: 'var(--on-surface-variant)',
      marginBottom: 6
    }
  }, b.pct, "% COMPLETED"), /*#__PURE__*/React.createElement(ProgressBar, {
    value: b.pct,
    tone: "gradient"
  }))), /*#__PURE__*/React.createElement(Button, {
    variant: "tonal",
    size: "md",
    fullWidth: true,
    onClick: onOpenBook
  }, "Continue Reading")), /*#__PURE__*/React.createElement(Tabs, {
    fullWidth: true,
    items: [{
      id: 'Read',
      label: 'Read'
    }, {
      id: 'Want to Read',
      label: 'Want to Read'
    }, {
      id: 'DNF',
      label: 'DNF'
    }],
    value: shelf,
    onChange: setShelf
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'grid',
      gridTemplateColumns: '1fr 1fr',
      gap: 'var(--gutter)'
    }
  }, books.map(bk => /*#__PURE__*/React.createElement("div", {
    key: bk.title,
    onClick: onOpenBook,
    style: {
      cursor: 'pointer'
    }
  }, /*#__PURE__*/React.createElement(BookCover, {
    title: bk.title,
    width: 163,
    ratio: 1.5
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      marginTop: 8,
      fontFamily: 'var(--font-body)',
      fontSize: 15,
      fontWeight: 700,
      color: 'var(--on-surface)'
    }
  }, bk.title), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 13,
      color: 'var(--on-surface-variant)'
    }
  }, bk.author))), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 10,
      alignItems: 'center'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      width: 163,
      height: 245,
      borderRadius: 'var(--radius-md)',
      border: '2px dashed var(--outline-variant)',
      background: 'var(--surface-container-lowest)',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: "plus",
    size: 28,
    color: "var(--outline)"
  })), /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 15,
      fontWeight: 700,
      color: 'var(--primary)'
    }
  }, "Add Book"))));
}
Object.assign(window, {
  LibraryScreen
});
})(); } catch (e) { __ds_ns.__errors.push({ path: "ui_kits/mobile_app/LibraryScreen.jsx", error: String((e && e.message) || e) }); }

// ui_kits/mobile_app/data.js
try { (() => {
window.VSL_DATA = {
  me: {
    name: 'Ava Reyes',
    handle: '@avareads',
    live: true
  },
  currentRead: {
    genre: 'FANTASY',
    title: 'The Obsidian Crown',
    author: 'E. R. Vane',
    pct: 64,
    page: 215,
    pages: 340
  },
  trending: [{
    title: "Summer of '24",
    author: 'Maya Patel',
    hype: '8.2k'
  }, {
    title: 'Neon Gods',
    author: 'Eliza Kane',
    hype: '5.1k'
  }, {
    title: 'The Left Door',
    author: 'R. Adeyemi',
    hype: '4.3k'
  }],
  friendActivity: [{
    name: 'Maya',
    action: 'is obsessed with',
    time: '2h ago',
    book: 'Fourth Wing',
    quote: 'I literally cannot put this down! The dragons 🔥'
  }, {
    name: 'Leo',
    action: 'finished reading',
    time: '5h ago',
    book: 'The Perks of Being a Wallflower',
    note: 'Marked as Read',
    rating: 4
  }],
  noteworthy: [{
    title: 'The Quantum Thief',
    author: 'Hannu Rajaniemi',
    rating: '4.8'
  }, {
    title: 'Crown of Thorns',
    author: 'Sarah J. Maas',
    rating: '4.5'
  }, {
    title: 'The Last Guest',
    author: 'Megan Goldin',
    rating: '4.2'
  }],
  hypeList: [{
    title: 'Tomorrow, and Tomorrow',
    author: 'Gabrielle Zevin'
  }, {
    title: 'Fourth Wing',
    author: 'Rebecca Yarros'
  }, {
    title: 'I\'m Glad My Mom Died',
    author: 'Jennette McCurdy'
  }],
  genres: [{
    label: 'All Time Hype',
    emoji: '🔥'
  }, {
    label: 'Romantasy',
    emoji: '✨'
  }, {
    label: 'Sci-Fi',
    emoji: '🚀'
  }, {
    label: 'Horror',
    emoji: '🌙'
  }],
  shelf: {
    Read: [{
      title: 'Dune',
      author: 'Frank Herbert'
    }, {
      title: 'Foundation',
      author: 'Isaac Asimov'
    }, {
      title: 'The Woods',
      author: 'Tana French'
    }, {
      title: 'Legends & Lattes',
      author: 'Travis Baldree'
    }],
    'Want to Read': [{
      title: 'Babel',
      author: 'R. F. Kuang'
    }, {
      title: 'Piranesi',
      author: 'Susanna Clarke'
    }],
    DNF: [{
      title: 'The Silent Door',
      author: 'Eliza Reid'
    }]
  },
  squads: [{
    name: 'Midnight Readers',
    status: 'Active now',
    body: 'Currently dissecting chapter 14…',
    members: 3,
    extra: 2,
    unread: true
  }, {
    name: 'Fantasy Faithful',
    status: '2h ago',
    body: 'Debating the ending, politely',
    members: 2,
    extra: 0,
    unread: false
  }],
  nooks: [{
    title: 'The Aether Court',
    tags: ['#Romantasy', '#Spicy'],
    members: '1.2k members',
    cta: 'Join Nook'
  }, {
    title: 'Neon Rebellion',
    tags: ['#Dystopian', '#SciFi'],
    members: '845 members',
    cta: 'Preview'
  }]
};
})(); } catch (e) { __ds_ns.__errors.push({ path: "ui_kits/mobile_app/data.js", error: String((e && e.message) || e) }); }

// ui_kits/website/FeatureGrid.jsx
try { (() => {
const {
  Card,
  Icon,
  ProgressBar,
  BookCover,
  Badge,
  Button,
  Avatar
} = window.VividSocialLibraryDesignSystem_958712;
function SectionTitle({
  eyebrow,
  title,
  sub
}) {
  return /*#__PURE__*/React.createElement("div", {
    style: {
      maxWidth: 620,
      marginBottom: 'var(--stack-lg)'
    }
  }, eyebrow && /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 12,
      fontWeight: 700,
      letterSpacing: '.1em',
      textTransform: 'uppercase',
      color: 'var(--primary)',
      marginBottom: 10
    }
  }, eyebrow), /*#__PURE__*/React.createElement("h2", {
    style: {
      margin: 0,
      fontFamily: 'var(--font-display)',
      fontWeight: 800,
      fontSize: 'var(--headline-lg-size)',
      lineHeight: 'var(--headline-lg-lh)',
      letterSpacing: '-0.01em',
      color: 'var(--on-surface)'
    }
  }, title), sub && /*#__PURE__*/React.createElement("p", {
    style: {
      margin: '12px 0 0',
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-md-size)',
      lineHeight: 'var(--body-md-lh)',
      color: 'var(--on-surface-variant)',
      textWrap: 'pretty'
    }
  }, sub));
}
function FeatureGrid() {
  const items = [{
    icon: 'flame',
    title: 'Hype, not likes',
    body: 'One tap that actually means something — and a sparkle burst to prove it.',
    tone: 'var(--secondary-fixed)',
    fg: 'var(--on-secondary-fixed-variant)'
  }, {
    icon: 'timer',
    title: 'Reading sprints',
    body: 'Timed sessions with your friends. Pages counted, streaks kept.',
    tone: 'var(--primary-fixed)',
    fg: 'var(--on-primary-fixed-variant)'
  }, {
    icon: 'users',
    title: 'Clubs that move',
    body: 'Threads per chapter, so nobody spoils and everybody talks.',
    tone: 'var(--tertiary-fixed)',
    fg: 'var(--on-tertiary-fixed-variant)'
  }];
  return /*#__PURE__*/React.createElement("section", {
    style: {
      maxWidth: 'var(--max-width-desktop)',
      margin: '0 auto',
      padding: '40px 32px'
    }
  }, /*#__PURE__*/React.createElement(SectionTitle, {
    eyebrow: "Why it's different",
    title: "Built for readers who post",
    sub: "Everything a book club wishes it had, at the pace of a short-form feed."
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'grid',
      gridTemplateColumns: 'repeat(3, 1fr)',
      gap: 'var(--gutter)'
    }
  }, items.map(it => /*#__PURE__*/React.createElement(Card, {
    key: it.title,
    interactive: true,
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 12
    }
  }, /*#__PURE__*/React.createElement("span", {
    style: {
      width: 52,
      height: 52,
      borderRadius: 'var(--radius-default)',
      background: it.tone,
      display: 'inline-flex',
      alignItems: 'center',
      justifyContent: 'center'
    }
  }, /*#__PURE__*/React.createElement(Icon, {
    name: it.icon,
    size: 24,
    color: it.fg
  })), /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-display)',
      fontWeight: 700,
      fontSize: 'var(--headline-md-size)',
      lineHeight: '30px',
      letterSpacing: '-0.01em'
    }
  }, it.title), /*#__PURE__*/React.createElement("p", {
    style: {
      margin: 0,
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-md-size)',
      lineHeight: 'var(--body-md-lh)',
      color: 'var(--on-surface-variant)'
    }
  }, it.body)))));
}
function TrendingStrip() {
  const books = [{
    title: 'Night Static',
    author: 'K. Mbeki',
    badge: 'TRENDING'
  }, {
    title: 'Ledger of Small Gods',
    author: 'H. Idris'
  }, {
    title: 'Paper Cathedral',
    author: 'S. Nazari'
  }, {
    title: 'Ten Wild Summers',
    author: 'C. Oyelaran'
  }, {
    title: 'Salt & Signal',
    author: 'A. Duarte'
  }, {
    title: 'The Ash Alphabet',
    author: 'R. Vance'
  }];
  return /*#__PURE__*/React.createElement("section", {
    style: {
      maxWidth: 'var(--max-width-desktop)',
      margin: '0 auto',
      padding: '40px 32px'
    }
  }, /*#__PURE__*/React.createElement(SectionTitle, {
    eyebrow: "Trending this week",
    title: "What the feed can't put down"
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'grid',
      gridTemplateColumns: 'repeat(6, 1fr)',
      gap: 'var(--gutter)'
    }
  }, books.map(b => /*#__PURE__*/React.createElement(BookCover, {
    key: b.title,
    title: b.title,
    author: b.author,
    badge: b.badge,
    width: 168
  }))));
}
function SprintBand() {
  return /*#__PURE__*/React.createElement("section", {
    style: {
      maxWidth: 'var(--max-width-desktop)',
      margin: '0 auto',
      padding: '40px 32px'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      background: 'var(--gradient-hype)',
      borderRadius: 'var(--radius-lg)',
      padding: 40,
      display: 'grid',
      gridTemplateColumns: '1fr 1fr',
      gap: 40,
      alignItems: 'center',
      boxShadow: 'var(--elevation-3)'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      color: '#fff'
    }
  }, /*#__PURE__*/React.createElement("h2", {
    style: {
      margin: '0 0 12px',
      fontFamily: 'var(--font-display)',
      fontWeight: 900,
      fontSize: 40,
      lineHeight: '44px',
      letterSpacing: '-0.02em'
    }
  }, "Sprint tonight at 9."), /*#__PURE__*/React.createElement("p", {
    style: {
      margin: '0 0 20px',
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-lg-size)',
      lineHeight: 'var(--body-lg-lh)',
      opacity: .92,
      maxWidth: 420
    }
  }, "Sixty minutes, your friends, one shared page count. Bail anytime \u2014 the streak forgives once."), /*#__PURE__*/React.createElement("button", {
    style: {
      height: 56,
      padding: '0 28px',
      borderRadius: 'var(--radius-pill)',
      border: 'none',
      background: '#fff',
      color: 'var(--primary)',
      fontFamily: 'var(--font-body)',
      fontWeight: 700,
      fontSize: 16,
      cursor: 'pointer',
      boxShadow: 'var(--elevation-2)'
    }
  }, "Join the sprint")), /*#__PURE__*/React.createElement(Card, {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 16
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      justifyContent: 'space-between',
      alignItems: 'center'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-display)',
      fontWeight: 800,
      fontSize: 18
    }
  }, "Friday night sprint"), /*#__PURE__*/React.createElement(Badge, {
    tone: "gradient",
    icon: "radio"
  }, "LIVE")), /*#__PURE__*/React.createElement(ProgressBar, {
    value: 74,
    label: "Group page goal",
    showValue: true
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 10
    }
  }, /*#__PURE__*/React.createElement("span", {
    style: {
      display: 'flex'
    }
  }, ['Mira Okafor', 'Jae Lin', 'Priya Shah'].map((n, i) => /*#__PURE__*/React.createElement("span", {
    key: n,
    style: {
      marginLeft: i ? -10 : 0
    }
  }, /*#__PURE__*/React.createElement(Avatar, {
    name: n,
    size: 32,
    live: true
  })))), /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 13,
      color: 'var(--on-surface-variant)'
    }
  }, "+9 readers \xB7 22 min left")))));
}
Object.assign(window, {
  FeatureGrid,
  TrendingStrip,
  SprintBand,
  SectionTitle
});
})(); } catch (e) { __ds_ns.__errors.push({ path: "ui_kits/website/FeatureGrid.jsx", error: String((e && e.message) || e) }); }

// ui_kits/website/Hero.jsx
try { (() => {
const {
  Button,
  Badge,
  Avatar,
  InteractionCard,
  Chip
} = window.VividSocialLibraryDesignSystem_958712;
function Hero({
  onSignup
}) {
  const [hyped, setHyped] = React.useState(true);
  return /*#__PURE__*/React.createElement("section", {
    style: {
      maxWidth: 'var(--max-width-desktop)',
      margin: '0 auto',
      padding: '72px 32px 40px',
      display: 'grid',
      gridTemplateColumns: '1.05fr .95fr',
      gap: 56,
      alignItems: 'center'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 'var(--stack-md)'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 8
    }
  }, /*#__PURE__*/React.createElement(Badge, {
    tone: "secondary",
    icon: "flame"
  }, "2.1M readers hyping")), /*#__PURE__*/React.createElement("h1", {
    style: {
      margin: 0,
      fontFamily: 'var(--font-display)',
      fontWeight: 900,
      fontSize: 64,
      lineHeight: '66px',
      letterSpacing: '-0.02em',
      color: 'var(--on-surface)',
      textWrap: 'balance'
    }
  }, "Reading, but at ", /*#__PURE__*/React.createElement("span", {
    style: {
      backgroundImage: 'var(--gradient-hype)',
      WebkitBackgroundClip: 'text',
      backgroundClip: 'text',
      color: 'transparent'
    }
  }, "feed speed"), "."), /*#__PURE__*/React.createElement("p", {
    style: {
      margin: 0,
      maxWidth: 460,
      fontFamily: 'var(--font-body)',
      fontSize: 'var(--body-lg-size)',
      lineHeight: 'var(--body-lg-lh)',
      color: 'var(--on-surface-variant)',
      textWrap: 'pretty'
    }
  }, "Hype what you love, sprint with your friends, and turn every finished chapter into something worth sharing."), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 12,
      alignItems: 'center'
    }
  }, /*#__PURE__*/React.createElement(Button, {
    variant: "primary",
    size: "lg",
    iconLeft: "sparkles",
    onClick: onSignup
  }, "Start your shelf"), /*#__PURE__*/React.createElement(Button, {
    variant: "ghost",
    size: "lg",
    iconLeft: "play"
  }, "See a sprint")), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      alignItems: 'center',
      gap: 12
    }
  }, /*#__PURE__*/React.createElement("span", {
    style: {
      display: 'flex'
    }
  }, ['Mira Okafor', 'Jae Lin', 'Priya Shah', 'Ava Reyes'].map((n, i) => /*#__PURE__*/React.createElement("span", {
    key: n,
    style: {
      marginLeft: i ? -12 : 0
    }
  }, /*#__PURE__*/React.createElement(Avatar, {
    name: n,
    size: 36,
    live: i < 2
  })))), /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 13,
      fontWeight: 500,
      color: 'var(--on-surface-variant)'
    }
  }, "412 readers are in a sprint right now")), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 8,
      flexWrap: 'wrap'
    }
  }, ['Romantasy', 'YALit', 'Horror', 'SciFi'].map(g => /*#__PURE__*/React.createElement(Chip, {
    key: g,
    size: "sm",
    icon: "hash"
  }, g)))), /*#__PURE__*/React.createElement("div", {
    style: {
      position: 'relative'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      position: 'absolute',
      inset: '-8% -6% 12% 8%',
      background: 'var(--gradient-hype)',
      filter: 'blur(60px)',
      opacity: .22,
      borderRadius: 'var(--radius-xl)'
    }
  }), /*#__PURE__*/React.createElement("div", {
    style: {
      position: 'relative',
      display: 'flex',
      flexDirection: 'column',
      gap: 16
    }
  }, /*#__PURE__*/React.createElement(InteractionCard, {
    user: {
      name: 'Mira Okafor',
      handle: '@mirareads',
      live: true
    },
    timestamp: "2h",
    body: "Finished at 3am. No regrets.",
    book: {
      title: 'The Ash Alphabet',
      author: 'R. Vance',
      rating: 5
    },
    tags: ['#Romantasy'],
    hypeCount: 1284,
    commentCount: 92,
    hyped: hyped,
    onToggleHype: setHyped
  }))));
}
Object.assign(window, {
  Hero
});
})(); } catch (e) { __ds_ns.__errors.push({ path: "ui_kits/website/Hero.jsx", error: String((e && e.message) || e) }); }

// ui_kits/website/SiteFooter.jsx
try { (() => {
const {
  Input,
  Button,
  Icon
} = window.VividSocialLibraryDesignSystem_958712;
function SiteFooter() {
  const [email, setEmail] = React.useState('');
  const cols = [{
    h: 'Product',
    l: ['Discover', 'Clubs', 'Sprints', 'Shelves']
  }, {
    h: 'Community',
    l: ['Creators', 'Guidelines', 'Safety', 'Status']
  }, {
    h: 'Company',
    l: ['About', 'Careers', 'Press', 'Contact']
  }];
  return /*#__PURE__*/React.createElement("footer", {
    style: {
      background: 'var(--inverse-surface)',
      color: 'var(--inverse-on-surface)',
      marginTop: 40
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      maxWidth: 'var(--max-width-desktop)',
      margin: '0 auto',
      padding: '56px 32px 32px',
      display: 'grid',
      gridTemplateColumns: '1.4fr 1fr 1fr 1fr',
      gap: 40
    }
  }, /*#__PURE__*/React.createElement("div", null, /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-display)',
      fontWeight: 900,
      fontSize: 22,
      letterSpacing: '-0.02em',
      marginBottom: 12
    }
  }, "Vivid Social Library"), /*#__PURE__*/React.createElement("p", {
    style: {
      margin: '0 0 16px',
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      lineHeight: '22px',
      opacity: .78,
      maxWidth: 300
    }
  }, "Weekly: three books the feed is losing its mind over."), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      gap: 10,
      alignItems: 'flex-start'
    }
  }, /*#__PURE__*/React.createElement(Input, {
    value: email,
    onChange: setEmail,
    placeholder: "you@readmail.com",
    iconLeft: "mail",
    style: {
      flex: 1
    }
  }), /*#__PURE__*/React.createElement(Button, {
    variant: "primary",
    size: "lg"
  }, "Join"))), cols.map(c => /*#__PURE__*/React.createElement("div", {
    key: c.h
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 12,
      fontWeight: 700,
      letterSpacing: '.1em',
      textTransform: 'uppercase',
      opacity: .6,
      marginBottom: 14
    }
  }, c.h), /*#__PURE__*/React.createElement("div", {
    style: {
      display: 'flex',
      flexDirection: 'column',
      gap: 10
    }
  }, c.l.map(l => /*#__PURE__*/React.createElement("a", {
    key: l,
    href: "#",
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 14,
      color: 'var(--inverse-on-surface)',
      textDecoration: 'none',
      opacity: .82
    }
  }, l)))))), /*#__PURE__*/React.createElement("div", {
    style: {
      maxWidth: 'var(--max-width-desktop)',
      margin: '0 auto',
      padding: '20px 32px 40px',
      borderTop: '1px solid rgba(255,255,255,.14)',
      display: 'flex',
      justifyContent: 'space-between',
      alignItems: 'center'
    }
  }, /*#__PURE__*/React.createElement("span", {
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 12,
      opacity: .6
    }
  }, "\xA9 2026 Vivid Social Library"), /*#__PURE__*/React.createElement("span", {
    style: {
      display: 'flex',
      gap: 16,
      opacity: .8
    }
  }, ['instagram', 'youtube', 'twitch'].map(i => /*#__PURE__*/React.createElement(Icon, {
    key: i,
    name: i,
    size: 18
  })))));
}
Object.assign(window, {
  SiteFooter
});
})(); } catch (e) { __ds_ns.__errors.push({ path: "ui_kits/website/SiteFooter.jsx", error: String((e && e.message) || e) }); }

// ui_kits/website/SiteHeader.jsx
try { (() => {
const {
  Button,
  Icon
} = window.VividSocialLibraryDesignSystem_958712;
function SiteHeader({
  onSignup
}) {
  const [open, setOpen] = React.useState(false);
  const links = ['Discover', 'Clubs', 'Sprints', 'Creators'];
  return /*#__PURE__*/React.createElement("header", {
    style: {
      position: 'sticky',
      top: 0,
      zIndex: 20,
      background: 'var(--glass-white)',
      backdropFilter: 'blur(var(--blur-modal))',
      borderBottom: '1px solid var(--surface-container-high)'
    }
  }, /*#__PURE__*/React.createElement("div", {
    style: {
      maxWidth: 'var(--max-width-desktop)',
      margin: '0 auto',
      padding: '14px 32px',
      display: 'flex',
      alignItems: 'center',
      gap: 32
    }
  }, /*#__PURE__*/React.createElement("a", {
    href: "#",
    style: {
      fontFamily: 'var(--font-display)',
      fontWeight: 900,
      fontSize: 22,
      letterSpacing: '-0.02em',
      textDecoration: 'none',
      backgroundImage: 'var(--gradient-hype)',
      WebkitBackgroundClip: 'text',
      backgroundClip: 'text',
      color: 'transparent'
    }
  }, "Vivid Social Library"), /*#__PURE__*/React.createElement("nav", {
    style: {
      display: 'flex',
      gap: 24,
      flex: 1
    }
  }, links.map(l => /*#__PURE__*/React.createElement("a", {
    key: l,
    href: "#",
    onMouseEnter: () => setOpen(l),
    onMouseLeave: () => setOpen(false),
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 15,
      fontWeight: 700,
      textDecoration: 'none',
      color: open === l ? 'var(--primary)' : 'var(--on-surface-variant)',
      transition: 'color var(--duration-base) linear'
    }
  }, l))), /*#__PURE__*/React.createElement("a", {
    href: "#",
    style: {
      fontFamily: 'var(--font-body)',
      fontSize: 15,
      fontWeight: 700,
      textDecoration: 'none',
      color: 'var(--on-surface)'
    }
  }, "Log in"), /*#__PURE__*/React.createElement(Button, {
    variant: "primary",
    size: "sm",
    iconRight: "arrow-right",
    onClick: onSignup
  }, "Get the app")));
}
Object.assign(window, {
  SiteHeader
});
})(); } catch (e) { __ds_ns.__errors.push({ path: "ui_kits/website/SiteHeader.jsx", error: String((e && e.message) || e) }); }

__ds_ns.Avatar = __ds_scope.Avatar;

__ds_ns.Badge = __ds_scope.Badge;

__ds_ns.Button = __ds_scope.Button;

__ds_ns.Card = __ds_scope.Card;

__ds_ns.Chip = __ds_scope.Chip;

__ds_ns.Icon = __ds_scope.Icon;

__ds_ns.IconButton = __ds_scope.IconButton;

__ds_ns.Tabs = __ds_scope.Tabs;

__ds_ns.Dialog = __ds_scope.Dialog;

__ds_ns.ProgressBar = __ds_scope.ProgressBar;

__ds_ns.Toast = __ds_scope.Toast;

__ds_ns.Tooltip = __ds_scope.Tooltip;

__ds_ns.Checkbox = __ds_scope.Checkbox;

__ds_ns.Input = __ds_scope.Input;

__ds_ns.Radio = __ds_scope.Radio;

__ds_ns.SearchField = __ds_scope.SearchField;

__ds_ns.Select = __ds_scope.Select;

__ds_ns.Switch = __ds_scope.Switch;

__ds_ns.BookCover = __ds_scope.BookCover;

__ds_ns.HypeButton = __ds_scope.HypeButton;

__ds_ns.InteractionCard = __ds_scope.InteractionCard;

})();
