import React, { ReactNode } from 'react';
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, StyleSheet, Text, TextInput, View, useWindowDimensions } from 'react-native';
import { ApiFailure } from '../api';
import { getMessageCatalog, Language } from '../i18n';
import { SafeAreaView } from 'react-native-safe-area-context';

export const accountCopy = getMessageCatalog(Language.PORTUGUESE_BRAZIL).account;
const screenCopy = getMessageCatalog(Language.PORTUGUESE_BRAZIL).screen;
const errors = getMessageCatalog(Language.PORTUGUESE_BRAZIL).domainErrors as Record<string, string>;

export function errorMessage(error: unknown) {
  if (error instanceof ApiFailure) return errors[error.code] || accountCopy.connectionError;
  return accountCopy.connectionError;
}

export function AppFrame({ children, title, subtitle, wide = false, scrollable = true }: {
  children: ReactNode; title?: string; subtitle?: string; wide?: boolean; scrollable?: boolean;
}) {
  const { width } = useWindowDimensions();
  return <SafeAreaView style={styles.page}>
    <View style={[styles.header, width < 600 ? styles.headerSmall : null]}>
      <View style={styles.brand}>
        <View style={styles.brandIcon}><Text style={styles.brandNote}>♫</Text></View>
        <Text style={styles.brandText}>{accountCopy.brand}<Text style={styles.brandDot}>.</Text></Text>
      </View>
      {width >= 600 ? <Text style={styles.headerCaption}>{screenCopy.motto}</Text> : null}
    </View>
    <KeyboardAvoidingView style={styles.keyboard} behavior={Platform.OS === 'ios' ? 'padding' : 'height'}>
      {scrollable ? <ScrollView contentContainerStyle={styles.scroll} keyboardShouldPersistTaps="handled" contentInsetAdjustmentBehavior="automatic">
      <View style={[styles.frame, { maxWidth: wide ? 920 : 480 }]}>
        {title ? <Text style={styles.title}>{title}</Text> : null}
        {subtitle ? <Text style={styles.subtitle}>{subtitle}</Text> : null}
        <View style={[styles.panel, wide ? styles.panelWide : null, wide && width < 600 ? styles.panelCompact : null]}>{children}</View>
      </View>
    </ScrollView> : <View style={[styles.scroll, styles.fill]}>
      <View style={[styles.frame, styles.fill, { maxWidth: wide ? 920 : 480 }]}>
        {title ? <Text style={styles.title}>{title}</Text> : null}
        {subtitle ? <Text style={styles.subtitle}>{subtitle}</Text> : null}
        <View style={[styles.panel, styles.fill, wide ? styles.panelWide : null, wide && width < 600 ? styles.panelCompact : null]}>{children}</View>
      </View>
    </View>}
    </KeyboardAvoidingView>
  </SafeAreaView>;
}

export function AppField({ label, value, onChangeText, secureTextEntry = false, keyboardType, autoCapitalize = 'none' }: {
  label: string; value: string; onChangeText: (value: string) => void; secureTextEntry?: boolean;
  keyboardType?: 'email-address' | 'phone-pad' | 'numeric' | 'default'; autoCapitalize?: 'none' | 'sentences' | 'words' | 'characters';
}) {
  const autoComplete = keyboardType === 'email-address' ? 'email' : secureTextEntry ? 'password' : keyboardType === 'phone-pad' ? 'tel' : 'off';
  return <View style={styles.field}>
    <Text style={styles.label}>{label}</Text>
    <TextInput accessibilityLabel={label} value={value} onChangeText={onChangeText} secureTextEntry={secureTextEntry}
      keyboardType={keyboardType} autoCapitalize={autoCapitalize} autoComplete={autoComplete} style={styles.input} />
  </View>;
}

export function AppButton({ label, onPress, disabled = false, secondary = false }: {
  label: string; onPress: () => void; disabled?: boolean; secondary?: boolean;
}) {
  return <Pressable accessibilityRole="button" accessibilityLabel={label} onPress={onPress} disabled={disabled}
    style={({ pressed }) => [styles.button, secondary ? styles.secondary : null, disabled ? styles.disabled : null, pressed && !disabled ? styles.pressed : null]}>
    <Text style={[styles.buttonText, secondary ? styles.secondaryText : null]}>{label}</Text>
  </Pressable>;
}

export function AppLink({ label, onPress }: { label: string; onPress: () => void }) {
  return <Pressable accessibilityRole="link" accessibilityLabel={label} onPress={onPress} style={styles.link}>
    <Text style={styles.linkText}>{label}</Text>
  </Pressable>;
}

export function InlineMessage({ children, error = false }: { children: string; error?: boolean }) {
  return <Text accessibilityRole={error ? 'alert' : undefined} style={[styles.message, error ? styles.error : styles.success]}>{children}</Text>;
}

export function AppSectionHeading({ number, title, subtitle }: { number: string; title: string; subtitle: string }) {
  return <View style={styles.sectionHeading}>
    <View style={styles.sectionNumber}><Text style={styles.sectionNumberText}>{number}</Text></View>
    <View style={styles.sectionCopy}><Text style={styles.sectionTitle}>{title}</Text><Text style={styles.sectionSubtitle}>{subtitle}</Text></View>
  </View>;
}

const styles = StyleSheet.create({
  page: { flex: 1, backgroundColor: '#F7F9F6' },
  keyboard: { flex: 1 },
  header: { height: 82, paddingHorizontal: 48, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', borderBottomWidth: 1, borderColor: '#E7ECE6', backgroundColor: '#FCFDFB' },
  headerSmall: { height: 72, paddingHorizontal: 20 },
  brand: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  brandIcon: { width: 38, height: 38, borderRadius: 11, backgroundColor: '#E8F1E9', justifyContent: 'center', alignItems: 'center' },
  brandNote: { color: '#23745B', fontSize: 22, fontWeight: '700' },
  brandText: { fontSize: 23, fontWeight: '700', color: '#253A34', letterSpacing: -0.9 },
  brandDot: { color: '#23745B' },
  headerCaption: { color: '#77837E', fontSize: 14 },
  scroll: { flexGrow: 1, justifyContent: 'center', padding: 24 },
  frame: { width: '100%', maxWidth: 480, alignSelf: 'center' },
  fill: { flex: 1 },
  title: { color: '#253A34', fontSize: 30, fontWeight: '700', lineHeight: 36, letterSpacing: -0.6, marginBottom: 8 },
  subtitle: { color: '#65716C', fontSize: 15, lineHeight: 22, marginBottom: 20 },
  panel: { backgroundColor: '#FFFFFF', borderColor: '#E7ECE6', borderWidth: 1, borderRadius: 16, padding: 24, gap: 14 },
  panelWide: { maxWidth: '100%' },
  panelCompact: { padding: 14 },
  field: { gap: 6 },
  label: { color: '#3D4B45', fontSize: 13, fontWeight: '600' },
  input: { backgroundColor: '#FCFDFB', borderColor: '#DCE2DD', borderWidth: 1, borderRadius: 9, color: '#253A34', minHeight: 46, paddingHorizontal: 12, fontSize: 15 },
  button: { alignItems: 'center', justifyContent: 'center', backgroundColor: '#23745B', borderRadius: 9, minHeight: 46, paddingHorizontal: 16 },
  secondary: { backgroundColor: '#F7F9F6', borderWidth: 1, borderColor: '#C9DBD1' },
  buttonText: { color: '#FFFFFF', fontSize: 15, fontWeight: '700' },
  secondaryText: { color: '#23745B' },
  disabled: { opacity: 0.55 },
  pressed: { opacity: 0.82 },
  link: { alignSelf: 'flex-start', paddingVertical: 4 },
  linkText: { color: '#23745B', fontWeight: '600', fontSize: 14 },
  message: { fontSize: 14, lineHeight: 20 },
  sectionHeading: { flexDirection: 'row', alignItems: 'flex-start', gap: 12, marginBottom: 10 },
  sectionNumber: { width: 28, height: 28, borderRadius: 9, backgroundColor: '#E8F1E9', alignItems: 'center', justifyContent: 'center' },
  sectionNumberText: { color: '#23745B', fontSize: 12, fontWeight: '800' },
  sectionCopy: { flex: 1, gap: 3 },
  sectionTitle: { color: '#253A34', fontSize: 18, fontWeight: '700' },
  sectionSubtitle: { color: '#77837E', fontSize: 13, lineHeight: 19 },
  error: { color: '#A33A36' },
  success: { color: '#23745B' },
});
