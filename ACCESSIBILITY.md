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

## Dark theme representative pairs (TASK-013)

The same relative-luminance calculation gives these ratios for shared colors. These are measurements of the listed pairs, not a full accessibility audit.

| Foreground | Background | Contrast |
| --- | --- | ---: |
| Text #E0EFE1 | Background #101D15 | 14.56:1 |
| Text #E0EFE1 | Surface #1C2C21 | 12.30:1 |
| Muted text #BACCC0 | Surface #1C2C21 | 8.72:1 |
| Green #A8DBAE | Surface #1C2C21 | 9.37:1 |
| Warning #FFB4AB | Warning background #5B251F | 7.15:1 |
| Caution #FFD78D | Caution background #523D18 | 7.53:1 |
| Text #E0EFE1 | Selected background #2C4432 | 8.89:1 |

Theme palettes follow the [Android Compose Material 3 guidance](https://developer.android.com/develop/ui/compose/designsystems/material3#color-schemes). Photographs retain their original colors. Physical-device and spoken TalkBack review remain outstanding.

## Localized accessibility text (TASK-016)

Content descriptions, headings and the spoken Profile statistics are translated in every app language. Statistics use plural resources, so a count is announced in the correct grammatical form. Latin names inside right-to-left text are isolated with directional marks. Screens were checked at 200% font size in Arabic, Hindi, Filipino, French and Vietnamese, and in dark theme in Arabic, Hindi and Simplified Chinese (see [LOCALIZATION.md](LOCALIZATION.md)). This evidence comes from UI text dumps and screenshots. TalkBack speech output, voice selection and pronunciation in each language were not tested.
