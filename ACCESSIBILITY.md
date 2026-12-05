# Interface accessibility notes

The launcher icon is original vector artwork drawn for Eco-Eye. It uses two leaves and an app-colored background; no external image is included.

The following ratios were calculated from the sRGB color values in the app theme using the WCAG relative-luminance formula. For normal-sized text, WCAG AA specifies 4.5:1; for large text and non-text interface indicators, it specifies 3:1. Rounded values are shown.

| Foreground | Background | Contrast |
| --- | --- | ---: |
| Forest #236B3A | White #FFFFFF | 6.49:1 |
| Forest #236B3A | Mint #E4F0DF | 5.51:1 |
| Ink #203326 | Pale #F2F7EE | 12.36:1 |
| Ink #203326 | Darkest illustrated hill #A3CBA3 | 7.44:1 |
| Muted #5C6B5E | White #FFFFFF | 5.65:1 |
| Muted #5C6B5E | Pale #F2F7EE | 5.19:1 |
| Warning #A43C35 | Warning background #FFE9E6 | 5.51:1 |
| Amber #805700 | Amber background #FFF1CC | 5.70:1 |
| Info #1F5F73 | Info background #DDF1F7 | 6.12:1 |
| White camera icon #FFFFFF | Lighter camera gradient #2878B4 | 4.73:1 |

These measurements cover the pairs listed, not every color, state, image or device. Screenshots and automated checks cannot establish complete WCAG or TalkBack compliance; assistive-technology and physical-device testing remain necessary.
