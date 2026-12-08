package de.evoal.languages.ddl.dsl.ide.contentassist.antlr.internal;

import java.io.InputStream;
import org.eclipse.xtext.*;
import org.eclipse.xtext.parser.*;
import org.eclipse.xtext.parser.impl.*;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.parser.antlr.XtextTokenStream;
import org.eclipse.xtext.parser.antlr.XtextTokenStream.HiddenTokens;
import org.eclipse.xtext.ide.editor.contentassist.antlr.internal.AbstractInternalContentAssistParser;
import org.eclipse.xtext.ide.editor.contentassist.antlr.internal.DFA;
import de.evoal.languages.ddl.dsl.services.DataDescriptionLanguageGrammarAccess;



import org.antlr.runtime.*;
import java.util.Stack;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
@SuppressWarnings("all")
public class InternalDataDescriptionLanguageParser extends AbstractInternalContentAssistParser {
    public static final String[] tokenNames = new String[] {
        "<invalid>", "<EOR>", "<DOWN>", "<UP>", "RULE_ID", "RULE_QUOTED_ID", "RULE_STRING", "RULE_DOUBLE", "RULE_INT", "RULE_DIGIT", "RULE_EXPONENT", "RULE_ML_COMMENT", "RULE_SL_COMMENT", "RULE_WS", "RULE_ANY_OTHER", "'\\u00B5'", "'\\u03BC'", "'false'", "'real'", "'integer'", "'boolean'", "'string'", "'nominal'", "'ordinal'", "'cardinal'", "'quotient'", "'>'", "'>='", "'='", "'!='", "'<='", "'<'", "'+'", "'-'", "'*'", "'/'", "'%'", "'module'", "'{'", "'}'", "'types'", "':'", "'data'", "'constraints'", "';'", "'type'", "'of'", "'enum'", "'instance'", "'OR'", "'XOR'", "'AND'", "'!'", "'^'", "'('", "')'", "'['", "']'", "','", "'path'", "'self'", "'.'", "':='", "'@'", "'import'", "'from'", "'true'"
    };
    public static final int T__50=50;
    public static final int T__19=19;
    public static final int T__15=15;
    public static final int T__59=59;
    public static final int T__16=16;
    public static final int T__17=17;
    public static final int T__18=18;
    public static final int T__55=55;
    public static final int T__56=56;
    public static final int T__57=57;
    public static final int T__58=58;
    public static final int T__51=51;
    public static final int T__52=52;
    public static final int T__53=53;
    public static final int T__54=54;
    public static final int T__60=60;
    public static final int T__61=61;
    public static final int RULE_ID=4;
    public static final int RULE_QUOTED_ID=5;
    public static final int RULE_DIGIT=9;
    public static final int T__26=26;
    public static final int T__27=27;
    public static final int T__28=28;
    public static final int RULE_INT=8;
    public static final int T__29=29;
    public static final int T__22=22;
    public static final int T__66=66;
    public static final int RULE_ML_COMMENT=11;
    public static final int T__23=23;
    public static final int T__24=24;
    public static final int T__25=25;
    public static final int T__62=62;
    public static final int T__63=63;
    public static final int T__20=20;
    public static final int T__64=64;
    public static final int T__21=21;
    public static final int T__65=65;
    public static final int RULE_STRING=6;
    public static final int RULE_SL_COMMENT=12;
    public static final int T__37=37;
    public static final int RULE_DOUBLE=7;
    public static final int T__38=38;
    public static final int T__39=39;
    public static final int T__33=33;
    public static final int T__34=34;
    public static final int T__35=35;
    public static final int T__36=36;
    public static final int EOF=-1;
    public static final int T__30=30;
    public static final int T__31=31;
    public static final int T__32=32;
    public static final int RULE_WS=13;
    public static final int RULE_ANY_OTHER=14;
    public static final int RULE_EXPONENT=10;
    public static final int T__48=48;
    public static final int T__49=49;
    public static final int T__44=44;
    public static final int T__45=45;
    public static final int T__46=46;
    public static final int T__47=47;
    public static final int T__40=40;
    public static final int T__41=41;
    public static final int T__42=42;
    public static final int T__43=43;

    // delegates
    // delegators


        public InternalDataDescriptionLanguageParser(TokenStream input) {
            this(input, new RecognizerSharedState());
        }
        public InternalDataDescriptionLanguageParser(TokenStream input, RecognizerSharedState state) {
            super(input, state);
             
        }
        

    public String[] getTokenNames() { return InternalDataDescriptionLanguageParser.tokenNames; }
    public String getGrammarFileName() { return "InternalDataDescriptionLanguage.g"; }


    	private DataDescriptionLanguageGrammarAccess grammarAccess;

    	public void setGrammarAccess(DataDescriptionLanguageGrammarAccess grammarAccess) {
    		this.grammarAccess = grammarAccess;
    	}

    	@Override
    	protected Grammar getGrammar() {
    		return grammarAccess.getGrammar();
    	}

    	@Override
    	protected String getValueForTokenName(String tokenName) {
    		return tokenName;
    	}



    // $ANTLR start "entryRuleDataDescriptionModelRule"
    // InternalDataDescriptionLanguage.g:55:1: entryRuleDataDescriptionModelRule : ruleDataDescriptionModelRule EOF ;
    public final void entryRuleDataDescriptionModelRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:56:1: ( ruleDataDescriptionModelRule EOF )
            // InternalDataDescriptionLanguage.g:57:1: ruleDataDescriptionModelRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleDataDescriptionModelRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleDataDescriptionModelRule"


    // $ANTLR start "ruleDataDescriptionModelRule"
    // InternalDataDescriptionLanguage.g:64:1: ruleDataDescriptionModelRule : ( ( rule__DataDescriptionModelRule__Group__0 ) ) ;
    public final void ruleDataDescriptionModelRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:68:2: ( ( ( rule__DataDescriptionModelRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:69:2: ( ( rule__DataDescriptionModelRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:69:2: ( ( rule__DataDescriptionModelRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:70:3: ( rule__DataDescriptionModelRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:71:3: ( rule__DataDescriptionModelRule__Group__0 )
            // InternalDataDescriptionLanguage.g:71:4: rule__DataDescriptionModelRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleDataDescriptionModelRule"


    // $ANTLR start "entryRuleDataTypeDefinitionRule"
    // InternalDataDescriptionLanguage.g:80:1: entryRuleDataTypeDefinitionRule : ruleDataTypeDefinitionRule EOF ;
    public final void entryRuleDataTypeDefinitionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:81:1: ( ruleDataTypeDefinitionRule EOF )
            // InternalDataDescriptionLanguage.g:82:1: ruleDataTypeDefinitionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataTypeDefinitionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleDataTypeDefinitionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataTypeDefinitionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleDataTypeDefinitionRule"


    // $ANTLR start "ruleDataTypeDefinitionRule"
    // InternalDataDescriptionLanguage.g:89:1: ruleDataTypeDefinitionRule : ( ( rule__DataTypeDefinitionRule__Alternatives ) ) ;
    public final void ruleDataTypeDefinitionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:93:2: ( ( ( rule__DataTypeDefinitionRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:94:2: ( ( rule__DataTypeDefinitionRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:94:2: ( ( rule__DataTypeDefinitionRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:95:3: ( rule__DataTypeDefinitionRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataTypeDefinitionRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:96:3: ( rule__DataTypeDefinitionRule__Alternatives )
            // InternalDataDescriptionLanguage.g:96:4: rule__DataTypeDefinitionRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__DataTypeDefinitionRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataTypeDefinitionRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleDataTypeDefinitionRule"


    // $ANTLR start "entryRuleBaseDataTypeTypeDefinitionRule"
    // InternalDataDescriptionLanguage.g:105:1: entryRuleBaseDataTypeTypeDefinitionRule : ruleBaseDataTypeTypeDefinitionRule EOF ;
    public final void entryRuleBaseDataTypeTypeDefinitionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:106:1: ( ruleBaseDataTypeTypeDefinitionRule EOF )
            // InternalDataDescriptionLanguage.g:107:1: ruleBaseDataTypeTypeDefinitionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataTypeTypeDefinitionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleBaseDataTypeTypeDefinitionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataTypeTypeDefinitionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleBaseDataTypeTypeDefinitionRule"


    // $ANTLR start "ruleBaseDataTypeTypeDefinitionRule"
    // InternalDataDescriptionLanguage.g:114:1: ruleBaseDataTypeTypeDefinitionRule : ( ( rule__BaseDataTypeTypeDefinitionRule__Group__0 ) ) ;
    public final void ruleBaseDataTypeTypeDefinitionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:118:2: ( ( ( rule__BaseDataTypeTypeDefinitionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:119:2: ( ( rule__BaseDataTypeTypeDefinitionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:119:2: ( ( rule__BaseDataTypeTypeDefinitionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:120:3: ( rule__BaseDataTypeTypeDefinitionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:121:3: ( rule__BaseDataTypeTypeDefinitionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:121:4: rule__BaseDataTypeTypeDefinitionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__BaseDataTypeTypeDefinitionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleBaseDataTypeTypeDefinitionRule"


    // $ANTLR start "entryRuleDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:130:1: entryRuleDataDescriptionRule : ruleDataDescriptionRule EOF ;
    public final void entryRuleDataDescriptionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:131:1: ( ruleDataDescriptionRule EOF )
            // InternalDataDescriptionLanguage.g:132:1: ruleDataDescriptionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleDataDescriptionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleDataDescriptionRule"


    // $ANTLR start "ruleDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:139:1: ruleDataDescriptionRule : ( ( rule__DataDescriptionRule__Alternatives ) ) ;
    public final void ruleDataDescriptionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:143:2: ( ( ( rule__DataDescriptionRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:144:2: ( ( rule__DataDescriptionRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:144:2: ( ( rule__DataDescriptionRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:145:3: ( rule__DataDescriptionRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:146:3: ( rule__DataDescriptionRule__Alternatives )
            // InternalDataDescriptionLanguage.g:146:4: rule__DataDescriptionRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__DataDescriptionRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleDataDescriptionRule"


    // $ANTLR start "entryRuleTypedBaseDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:155:1: entryRuleTypedBaseDataDescriptionRule : ruleTypedBaseDataDescriptionRule EOF ;
    public final void entryRuleTypedBaseDataDescriptionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:156:1: ( ruleTypedBaseDataDescriptionRule EOF )
            // InternalDataDescriptionLanguage.g:157:1: ruleTypedBaseDataDescriptionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleTypedBaseDataDescriptionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleTypedBaseDataDescriptionRule"


    // $ANTLR start "ruleTypedBaseDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:164:1: ruleTypedBaseDataDescriptionRule : ( ( rule__TypedBaseDataDescriptionRule__Group__0 ) ) ;
    public final void ruleTypedBaseDataDescriptionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:168:2: ( ( ( rule__TypedBaseDataDescriptionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:169:2: ( ( rule__TypedBaseDataDescriptionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:169:2: ( ( rule__TypedBaseDataDescriptionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:170:3: ( rule__TypedBaseDataDescriptionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:171:3: ( rule__TypedBaseDataDescriptionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:171:4: rule__TypedBaseDataDescriptionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleTypedBaseDataDescriptionRule"


    // $ANTLR start "entryRuleUntypedBaseDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:180:1: entryRuleUntypedBaseDataDescriptionRule : ruleUntypedBaseDataDescriptionRule EOF ;
    public final void entryRuleUntypedBaseDataDescriptionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:181:1: ( ruleUntypedBaseDataDescriptionRule EOF )
            // InternalDataDescriptionLanguage.g:182:1: ruleUntypedBaseDataDescriptionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUntypedBaseDataDescriptionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleUntypedBaseDataDescriptionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getUntypedBaseDataDescriptionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleUntypedBaseDataDescriptionRule"


    // $ANTLR start "ruleUntypedBaseDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:189:1: ruleUntypedBaseDataDescriptionRule : ( ( rule__UntypedBaseDataDescriptionRule__Group__0 ) ) ;
    public final void ruleUntypedBaseDataDescriptionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:193:2: ( ( ( rule__UntypedBaseDataDescriptionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:194:2: ( ( rule__UntypedBaseDataDescriptionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:194:2: ( ( rule__UntypedBaseDataDescriptionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:195:3: ( rule__UntypedBaseDataDescriptionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:196:3: ( rule__UntypedBaseDataDescriptionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:196:4: rule__UntypedBaseDataDescriptionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__UntypedBaseDataDescriptionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleUntypedBaseDataDescriptionRule"


    // $ANTLR start "entryRuleStructuredDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:205:1: entryRuleStructuredDataDescriptionRule : ruleStructuredDataDescriptionRule EOF ;
    public final void entryRuleStructuredDataDescriptionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:206:1: ( ruleStructuredDataDescriptionRule EOF )
            // InternalDataDescriptionLanguage.g:207:1: ruleStructuredDataDescriptionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleStructuredDataDescriptionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleStructuredDataDescriptionRule"


    // $ANTLR start "ruleStructuredDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:214:1: ruleStructuredDataDescriptionRule : ( ( rule__StructuredDataDescriptionRule__Group__0 ) ) ;
    public final void ruleStructuredDataDescriptionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:218:2: ( ( ( rule__StructuredDataDescriptionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:219:2: ( ( rule__StructuredDataDescriptionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:219:2: ( ( rule__StructuredDataDescriptionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:220:3: ( rule__StructuredDataDescriptionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:221:3: ( rule__StructuredDataDescriptionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:221:4: rule__StructuredDataDescriptionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleStructuredDataDescriptionRule"


    // $ANTLR start "entryRuleExpressionRule"
    // InternalDataDescriptionLanguage.g:230:1: entryRuleExpressionRule : ruleExpressionRule EOF ;
    public final void entryRuleExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:231:1: ( ruleExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:232:1: ruleExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleExpressionRule"


    // $ANTLR start "ruleExpressionRule"
    // InternalDataDescriptionLanguage.g:239:1: ruleExpressionRule : ( ruleOrExpressionRule ) ;
    public final void ruleExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:243:2: ( ( ruleOrExpressionRule ) )
            // InternalDataDescriptionLanguage.g:244:2: ( ruleOrExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:244:2: ( ruleOrExpressionRule )
            // InternalDataDescriptionLanguage.g:245:3: ruleOrExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getExpressionRuleAccess().getOrExpressionRuleParserRuleCall()); 
            }
            pushFollow(FOLLOW_2);
            ruleOrExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getExpressionRuleAccess().getOrExpressionRuleParserRuleCall()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleExpressionRule"


    // $ANTLR start "entryRuleOrExpressionRule"
    // InternalDataDescriptionLanguage.g:255:1: entryRuleOrExpressionRule : ruleOrExpressionRule EOF ;
    public final void entryRuleOrExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:256:1: ( ruleOrExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:257:1: ruleOrExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getOrExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleOrExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getOrExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleOrExpressionRule"


    // $ANTLR start "ruleOrExpressionRule"
    // InternalDataDescriptionLanguage.g:264:1: ruleOrExpressionRule : ( ( rule__OrExpressionRule__Group__0 ) ) ;
    public final void ruleOrExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:268:2: ( ( ( rule__OrExpressionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:269:2: ( ( rule__OrExpressionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:269:2: ( ( rule__OrExpressionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:270:3: ( rule__OrExpressionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getOrExpressionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:271:3: ( rule__OrExpressionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:271:4: rule__OrExpressionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__OrExpressionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getOrExpressionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleOrExpressionRule"


    // $ANTLR start "entryRuleXorExpressionRule"
    // InternalDataDescriptionLanguage.g:280:1: entryRuleXorExpressionRule : ruleXorExpressionRule EOF ;
    public final void entryRuleXorExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:281:1: ( ruleXorExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:282:1: ruleXorExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getXorExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleXorExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getXorExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleXorExpressionRule"


    // $ANTLR start "ruleXorExpressionRule"
    // InternalDataDescriptionLanguage.g:289:1: ruleXorExpressionRule : ( ( rule__XorExpressionRule__Group__0 ) ) ;
    public final void ruleXorExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:293:2: ( ( ( rule__XorExpressionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:294:2: ( ( rule__XorExpressionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:294:2: ( ( rule__XorExpressionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:295:3: ( rule__XorExpressionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getXorExpressionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:296:3: ( rule__XorExpressionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:296:4: rule__XorExpressionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__XorExpressionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getXorExpressionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleXorExpressionRule"


    // $ANTLR start "entryRuleAndExpressionRule"
    // InternalDataDescriptionLanguage.g:305:1: entryRuleAndExpressionRule : ruleAndExpressionRule EOF ;
    public final void entryRuleAndExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:306:1: ( ruleAndExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:307:1: ruleAndExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAndExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleAndExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAndExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleAndExpressionRule"


    // $ANTLR start "ruleAndExpressionRule"
    // InternalDataDescriptionLanguage.g:314:1: ruleAndExpressionRule : ( ( rule__AndExpressionRule__Group__0 ) ) ;
    public final void ruleAndExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:318:2: ( ( ( rule__AndExpressionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:319:2: ( ( rule__AndExpressionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:319:2: ( ( rule__AndExpressionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:320:3: ( rule__AndExpressionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAndExpressionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:321:3: ( rule__AndExpressionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:321:4: rule__AndExpressionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__AndExpressionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAndExpressionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleAndExpressionRule"


    // $ANTLR start "entryRuleNotExpressionRule"
    // InternalDataDescriptionLanguage.g:330:1: entryRuleNotExpressionRule : ruleNotExpressionRule EOF ;
    public final void entryRuleNotExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:331:1: ( ruleNotExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:332:1: ruleNotExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getNotExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleNotExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getNotExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleNotExpressionRule"


    // $ANTLR start "ruleNotExpressionRule"
    // InternalDataDescriptionLanguage.g:339:1: ruleNotExpressionRule : ( ( rule__NotExpressionRule__Alternatives ) ) ;
    public final void ruleNotExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:343:2: ( ( ( rule__NotExpressionRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:344:2: ( ( rule__NotExpressionRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:344:2: ( ( rule__NotExpressionRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:345:3: ( rule__NotExpressionRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getNotExpressionRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:346:3: ( rule__NotExpressionRule__Alternatives )
            // InternalDataDescriptionLanguage.g:346:4: rule__NotExpressionRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__NotExpressionRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getNotExpressionRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleNotExpressionRule"


    // $ANTLR start "entryRuleComparisonExpressionRule"
    // InternalDataDescriptionLanguage.g:355:1: entryRuleComparisonExpressionRule : ruleComparisonExpressionRule EOF ;
    public final void entryRuleComparisonExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:356:1: ( ruleComparisonExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:357:1: ruleComparisonExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getComparisonExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleComparisonExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getComparisonExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleComparisonExpressionRule"


    // $ANTLR start "ruleComparisonExpressionRule"
    // InternalDataDescriptionLanguage.g:364:1: ruleComparisonExpressionRule : ( ( rule__ComparisonExpressionRule__Group__0 ) ) ;
    public final void ruleComparisonExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:368:2: ( ( ( rule__ComparisonExpressionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:369:2: ( ( rule__ComparisonExpressionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:369:2: ( ( rule__ComparisonExpressionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:370:3: ( rule__ComparisonExpressionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getComparisonExpressionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:371:3: ( rule__ComparisonExpressionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:371:4: rule__ComparisonExpressionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__ComparisonExpressionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getComparisonExpressionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleComparisonExpressionRule"


    // $ANTLR start "entryRulePartialComparisonExpressionRule"
    // InternalDataDescriptionLanguage.g:380:1: entryRulePartialComparisonExpressionRule : rulePartialComparisonExpressionRule EOF ;
    public final void entryRulePartialComparisonExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:381:1: ( rulePartialComparisonExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:382:1: rulePartialComparisonExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPartialComparisonExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            rulePartialComparisonExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPartialComparisonExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRulePartialComparisonExpressionRule"


    // $ANTLR start "rulePartialComparisonExpressionRule"
    // InternalDataDescriptionLanguage.g:389:1: rulePartialComparisonExpressionRule : ( ( rule__PartialComparisonExpressionRule__Group__0 ) ) ;
    public final void rulePartialComparisonExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:393:2: ( ( ( rule__PartialComparisonExpressionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:394:2: ( ( rule__PartialComparisonExpressionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:394:2: ( ( rule__PartialComparisonExpressionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:395:3: ( rule__PartialComparisonExpressionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPartialComparisonExpressionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:396:3: ( rule__PartialComparisonExpressionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:396:4: rule__PartialComparisonExpressionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__PartialComparisonExpressionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getPartialComparisonExpressionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rulePartialComparisonExpressionRule"


    // $ANTLR start "entryRuleAddOrSubtractExpressionRule"
    // InternalDataDescriptionLanguage.g:405:1: entryRuleAddOrSubtractExpressionRule : ruleAddOrSubtractExpressionRule EOF ;
    public final void entryRuleAddOrSubtractExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:406:1: ( ruleAddOrSubtractExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:407:1: ruleAddOrSubtractExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAddOrSubtractExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAddOrSubtractExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleAddOrSubtractExpressionRule"


    // $ANTLR start "ruleAddOrSubtractExpressionRule"
    // InternalDataDescriptionLanguage.g:414:1: ruleAddOrSubtractExpressionRule : ( ( rule__AddOrSubtractExpressionRule__Group__0 ) ) ;
    public final void ruleAddOrSubtractExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:418:2: ( ( ( rule__AddOrSubtractExpressionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:419:2: ( ( rule__AddOrSubtractExpressionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:419:2: ( ( rule__AddOrSubtractExpressionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:420:3: ( rule__AddOrSubtractExpressionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAddOrSubtractExpressionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:421:3: ( rule__AddOrSubtractExpressionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:421:4: rule__AddOrSubtractExpressionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__AddOrSubtractExpressionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAddOrSubtractExpressionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleAddOrSubtractExpressionRule"


    // $ANTLR start "entryRuleMultiplyDivideModuloExpressionRule"
    // InternalDataDescriptionLanguage.g:430:1: entryRuleMultiplyDivideModuloExpressionRule : ruleMultiplyDivideModuloExpressionRule EOF ;
    public final void entryRuleMultiplyDivideModuloExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:431:1: ( ruleMultiplyDivideModuloExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:432:1: ruleMultiplyDivideModuloExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getMultiplyDivideModuloExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleMultiplyDivideModuloExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getMultiplyDivideModuloExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleMultiplyDivideModuloExpressionRule"


    // $ANTLR start "ruleMultiplyDivideModuloExpressionRule"
    // InternalDataDescriptionLanguage.g:439:1: ruleMultiplyDivideModuloExpressionRule : ( ( rule__MultiplyDivideModuloExpressionRule__Group__0 ) ) ;
    public final void ruleMultiplyDivideModuloExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:443:2: ( ( ( rule__MultiplyDivideModuloExpressionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:444:2: ( ( rule__MultiplyDivideModuloExpressionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:444:2: ( ( rule__MultiplyDivideModuloExpressionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:445:3: ( rule__MultiplyDivideModuloExpressionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:446:3: ( rule__MultiplyDivideModuloExpressionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:446:4: rule__MultiplyDivideModuloExpressionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__MultiplyDivideModuloExpressionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleMultiplyDivideModuloExpressionRule"


    // $ANTLR start "entryRulePowerOfExpressionRule"
    // InternalDataDescriptionLanguage.g:455:1: entryRulePowerOfExpressionRule : rulePowerOfExpressionRule EOF ;
    public final void entryRulePowerOfExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:456:1: ( rulePowerOfExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:457:1: rulePowerOfExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPowerOfExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            rulePowerOfExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPowerOfExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRulePowerOfExpressionRule"


    // $ANTLR start "rulePowerOfExpressionRule"
    // InternalDataDescriptionLanguage.g:464:1: rulePowerOfExpressionRule : ( ( rule__PowerOfExpressionRule__Group__0 ) ) ;
    public final void rulePowerOfExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:468:2: ( ( ( rule__PowerOfExpressionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:469:2: ( ( rule__PowerOfExpressionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:469:2: ( ( rule__PowerOfExpressionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:470:3: ( rule__PowerOfExpressionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPowerOfExpressionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:471:3: ( rule__PowerOfExpressionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:471:4: rule__PowerOfExpressionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__PowerOfExpressionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getPowerOfExpressionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rulePowerOfExpressionRule"


    // $ANTLR start "entryRuleUnaryAddOrSubtractExpressionRule"
    // InternalDataDescriptionLanguage.g:480:1: entryRuleUnaryAddOrSubtractExpressionRule : ruleUnaryAddOrSubtractExpressionRule EOF ;
    public final void entryRuleUnaryAddOrSubtractExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:481:1: ( ruleUnaryAddOrSubtractExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:482:1: ruleUnaryAddOrSubtractExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUnaryAddOrSubtractExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleUnaryAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getUnaryAddOrSubtractExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleUnaryAddOrSubtractExpressionRule"


    // $ANTLR start "ruleUnaryAddOrSubtractExpressionRule"
    // InternalDataDescriptionLanguage.g:489:1: ruleUnaryAddOrSubtractExpressionRule : ( ( rule__UnaryAddOrSubtractExpressionRule__Alternatives ) ) ;
    public final void ruleUnaryAddOrSubtractExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:493:2: ( ( ( rule__UnaryAddOrSubtractExpressionRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:494:2: ( ( rule__UnaryAddOrSubtractExpressionRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:494:2: ( ( rule__UnaryAddOrSubtractExpressionRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:495:3: ( rule__UnaryAddOrSubtractExpressionRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:496:3: ( rule__UnaryAddOrSubtractExpressionRule__Alternatives )
            // InternalDataDescriptionLanguage.g:496:4: rule__UnaryAddOrSubtractExpressionRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__UnaryAddOrSubtractExpressionRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleUnaryAddOrSubtractExpressionRule"


    // $ANTLR start "entryRulePrimaryExpressionRule"
    // InternalDataDescriptionLanguage.g:505:1: entryRulePrimaryExpressionRule : rulePrimaryExpressionRule EOF ;
    public final void entryRulePrimaryExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:506:1: ( rulePrimaryExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:507:1: rulePrimaryExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPrimaryExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            rulePrimaryExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPrimaryExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRulePrimaryExpressionRule"


    // $ANTLR start "rulePrimaryExpressionRule"
    // InternalDataDescriptionLanguage.g:514:1: rulePrimaryExpressionRule : ( ( rule__PrimaryExpressionRule__Alternatives ) ) ;
    public final void rulePrimaryExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:518:2: ( ( ( rule__PrimaryExpressionRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:519:2: ( ( rule__PrimaryExpressionRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:519:2: ( ( rule__PrimaryExpressionRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:520:3: ( rule__PrimaryExpressionRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPrimaryExpressionRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:521:3: ( rule__PrimaryExpressionRule__Alternatives )
            // InternalDataDescriptionLanguage.g:521:4: rule__PrimaryExpressionRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__PrimaryExpressionRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getPrimaryExpressionRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rulePrimaryExpressionRule"


    // $ANTLR start "entryRuleArrayRule"
    // InternalDataDescriptionLanguage.g:530:1: entryRuleArrayRule : ruleArrayRule EOF ;
    public final void entryRuleArrayRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:531:1: ( ruleArrayRule EOF )
            // InternalDataDescriptionLanguage.g:532:1: ruleArrayRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getArrayRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleArrayRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getArrayRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleArrayRule"


    // $ANTLR start "ruleArrayRule"
    // InternalDataDescriptionLanguage.g:539:1: ruleArrayRule : ( ( rule__ArrayRule__Group__0 ) ) ;
    public final void ruleArrayRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:543:2: ( ( ( rule__ArrayRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:544:2: ( ( rule__ArrayRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:544:2: ( ( rule__ArrayRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:545:3: ( rule__ArrayRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getArrayRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:546:3: ( rule__ArrayRule__Group__0 )
            // InternalDataDescriptionLanguage.g:546:4: rule__ArrayRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__ArrayRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getArrayRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleArrayRule"


    // $ANTLR start "entryRulePathExpressionRule"
    // InternalDataDescriptionLanguage.g:555:1: entryRulePathExpressionRule : rulePathExpressionRule EOF ;
    public final void entryRulePathExpressionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:556:1: ( rulePathExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:557:1: rulePathExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPathExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            rulePathExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPathExpressionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRulePathExpressionRule"


    // $ANTLR start "rulePathExpressionRule"
    // InternalDataDescriptionLanguage.g:564:1: rulePathExpressionRule : ( ( rule__PathExpressionRule__Group__0 ) ) ;
    public final void rulePathExpressionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:568:2: ( ( ( rule__PathExpressionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:569:2: ( ( rule__PathExpressionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:569:2: ( ( rule__PathExpressionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:570:3: ( rule__PathExpressionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPathExpressionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:571:3: ( rule__PathExpressionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:571:4: rule__PathExpressionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__PathExpressionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getPathExpressionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rulePathExpressionRule"


    // $ANTLR start "entryRuleCallRule"
    // InternalDataDescriptionLanguage.g:580:1: entryRuleCallRule : ruleCallRule EOF ;
    public final void entryRuleCallRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:581:1: ( ruleCallRule EOF )
            // InternalDataDescriptionLanguage.g:582:1: ruleCallRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleCallRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleCallRule"


    // $ANTLR start "ruleCallRule"
    // InternalDataDescriptionLanguage.g:589:1: ruleCallRule : ( ( rule__CallRule__Group__0 ) ) ;
    public final void ruleCallRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:593:2: ( ( ( rule__CallRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:594:2: ( ( rule__CallRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:594:2: ( ( rule__CallRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:595:3: ( rule__CallRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:596:3: ( rule__CallRule__Group__0 )
            // InternalDataDescriptionLanguage.g:596:4: rule__CallRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__CallRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleCallRule"


    // $ANTLR start "entryRuleReferenceRule"
    // InternalDataDescriptionLanguage.g:605:1: entryRuleReferenceRule : ruleReferenceRule EOF ;
    public final void entryRuleReferenceRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:606:1: ( ruleReferenceRule EOF )
            // InternalDataDescriptionLanguage.g:607:1: ruleReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleReferenceRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getReferenceRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleReferenceRule"


    // $ANTLR start "ruleReferenceRule"
    // InternalDataDescriptionLanguage.g:614:1: ruleReferenceRule : ( ( rule__ReferenceRule__Alternatives ) ) ;
    public final void ruleReferenceRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:618:2: ( ( ( rule__ReferenceRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:619:2: ( ( rule__ReferenceRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:619:2: ( ( rule__ReferenceRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:620:3: ( rule__ReferenceRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getReferenceRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:621:3: ( rule__ReferenceRule__Alternatives )
            // InternalDataDescriptionLanguage.g:621:4: rule__ReferenceRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__ReferenceRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getReferenceRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleReferenceRule"


    // $ANTLR start "entryRuleAttributeReferenceRule"
    // InternalDataDescriptionLanguage.g:630:1: entryRuleAttributeReferenceRule : ruleAttributeReferenceRule EOF ;
    public final void entryRuleAttributeReferenceRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:631:1: ( ruleAttributeReferenceRule EOF )
            // InternalDataDescriptionLanguage.g:632:1: ruleAttributeReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleAttributeReferenceRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleAttributeReferenceRule"


    // $ANTLR start "ruleAttributeReferenceRule"
    // InternalDataDescriptionLanguage.g:639:1: ruleAttributeReferenceRule : ( ( rule__AttributeReferenceRule__Group__0 ) ) ;
    public final void ruleAttributeReferenceRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:643:2: ( ( ( rule__AttributeReferenceRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:644:2: ( ( rule__AttributeReferenceRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:644:2: ( ( rule__AttributeReferenceRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:645:3: ( rule__AttributeReferenceRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:646:3: ( rule__AttributeReferenceRule__Group__0 )
            // InternalDataDescriptionLanguage.g:646:4: rule__AttributeReferenceRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__AttributeReferenceRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleAttributeReferenceRule"


    // $ANTLR start "entryRuleValueDefinitionReferenceRule"
    // InternalDataDescriptionLanguage.g:655:1: entryRuleValueDefinitionReferenceRule : ruleValueDefinitionReferenceRule EOF ;
    public final void entryRuleValueDefinitionReferenceRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:656:1: ( ruleValueDefinitionReferenceRule EOF )
            // InternalDataDescriptionLanguage.g:657:1: ruleValueDefinitionReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getValueDefinitionReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleValueDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getValueDefinitionReferenceRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleValueDefinitionReferenceRule"


    // $ANTLR start "ruleValueDefinitionReferenceRule"
    // InternalDataDescriptionLanguage.g:664:1: ruleValueDefinitionReferenceRule : ( ( rule__ValueDefinitionReferenceRule__DefinitionAssignment ) ) ;
    public final void ruleValueDefinitionReferenceRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:668:2: ( ( ( rule__ValueDefinitionReferenceRule__DefinitionAssignment ) ) )
            // InternalDataDescriptionLanguage.g:669:2: ( ( rule__ValueDefinitionReferenceRule__DefinitionAssignment ) )
            {
            // InternalDataDescriptionLanguage.g:669:2: ( ( rule__ValueDefinitionReferenceRule__DefinitionAssignment ) )
            // InternalDataDescriptionLanguage.g:670:3: ( rule__ValueDefinitionReferenceRule__DefinitionAssignment )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getValueDefinitionReferenceRuleAccess().getDefinitionAssignment()); 
            }
            // InternalDataDescriptionLanguage.g:671:3: ( rule__ValueDefinitionReferenceRule__DefinitionAssignment )
            // InternalDataDescriptionLanguage.g:671:4: rule__ValueDefinitionReferenceRule__DefinitionAssignment
            {
            pushFollow(FOLLOW_2);
            rule__ValueDefinitionReferenceRule__DefinitionAssignment();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getValueDefinitionReferenceRuleAccess().getDefinitionAssignment()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleValueDefinitionReferenceRule"


    // $ANTLR start "entryRuleTypeDefinitionReferenceRule"
    // InternalDataDescriptionLanguage.g:680:1: entryRuleTypeDefinitionReferenceRule : ruleTypeDefinitionReferenceRule EOF ;
    public final void entryRuleTypeDefinitionReferenceRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:681:1: ( ruleTypeDefinitionReferenceRule EOF )
            // InternalDataDescriptionLanguage.g:682:1: ruleTypeDefinitionReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypeDefinitionReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleTypeDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypeDefinitionReferenceRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleTypeDefinitionReferenceRule"


    // $ANTLR start "ruleTypeDefinitionReferenceRule"
    // InternalDataDescriptionLanguage.g:689:1: ruleTypeDefinitionReferenceRule : ( ( rule__TypeDefinitionReferenceRule__Alternatives ) ) ;
    public final void ruleTypeDefinitionReferenceRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:693:2: ( ( ( rule__TypeDefinitionReferenceRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:694:2: ( ( rule__TypeDefinitionReferenceRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:694:2: ( ( rule__TypeDefinitionReferenceRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:695:3: ( rule__TypeDefinitionReferenceRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypeDefinitionReferenceRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:696:3: ( rule__TypeDefinitionReferenceRule__Alternatives )
            // InternalDataDescriptionLanguage.g:696:4: rule__TypeDefinitionReferenceRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__TypeDefinitionReferenceRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypeDefinitionReferenceRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleTypeDefinitionReferenceRule"


    // $ANTLR start "entryRuleBaseDataReferenceRule"
    // InternalDataDescriptionLanguage.g:705:1: entryRuleBaseDataReferenceRule : ruleBaseDataReferenceRule EOF ;
    public final void entryRuleBaseDataReferenceRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:706:1: ( ruleBaseDataReferenceRule EOF )
            // InternalDataDescriptionLanguage.g:707:1: ruleBaseDataReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleBaseDataReferenceRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataReferenceRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleBaseDataReferenceRule"


    // $ANTLR start "ruleBaseDataReferenceRule"
    // InternalDataDescriptionLanguage.g:714:1: ruleBaseDataReferenceRule : ( ( rule__BaseDataReferenceRule__Group__0 ) ) ;
    public final void ruleBaseDataReferenceRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:718:2: ( ( ( rule__BaseDataReferenceRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:719:2: ( ( rule__BaseDataReferenceRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:719:2: ( ( rule__BaseDataReferenceRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:720:3: ( rule__BaseDataReferenceRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataReferenceRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:721:3: ( rule__BaseDataReferenceRule__Group__0 )
            // InternalDataDescriptionLanguage.g:721:4: rule__BaseDataReferenceRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__BaseDataReferenceRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataReferenceRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleBaseDataReferenceRule"


    // $ANTLR start "entryRuleStructuredDataDescriptionReferenceRule"
    // InternalDataDescriptionLanguage.g:730:1: entryRuleStructuredDataDescriptionReferenceRule : ruleStructuredDataDescriptionReferenceRule EOF ;
    public final void entryRuleStructuredDataDescriptionReferenceRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:731:1: ( ruleStructuredDataDescriptionReferenceRule EOF )
            // InternalDataDescriptionLanguage.g:732:1: ruleStructuredDataDescriptionReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleStructuredDataDescriptionReferenceRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionReferenceRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleStructuredDataDescriptionReferenceRule"


    // $ANTLR start "ruleStructuredDataDescriptionReferenceRule"
    // InternalDataDescriptionLanguage.g:739:1: ruleStructuredDataDescriptionReferenceRule : ( ( rule__StructuredDataDescriptionReferenceRule__Group__0 ) ) ;
    public final void ruleStructuredDataDescriptionReferenceRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:743:2: ( ( ( rule__StructuredDataDescriptionReferenceRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:744:2: ( ( rule__StructuredDataDescriptionReferenceRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:744:2: ( ( rule__StructuredDataDescriptionReferenceRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:745:3: ( rule__StructuredDataDescriptionReferenceRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:746:3: ( rule__StructuredDataDescriptionReferenceRule__Group__0 )
            // InternalDataDescriptionLanguage.g:746:4: rule__StructuredDataDescriptionReferenceRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionReferenceRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleStructuredDataDescriptionReferenceRule"


    // $ANTLR start "entryRuleLiteralRule"
    // InternalDataDescriptionLanguage.g:755:1: entryRuleLiteralRule : ruleLiteralRule EOF ;
    public final void entryRuleLiteralRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:756:1: ( ruleLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:757:1: ruleLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleLiteralRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getLiteralRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleLiteralRule"


    // $ANTLR start "ruleLiteralRule"
    // InternalDataDescriptionLanguage.g:764:1: ruleLiteralRule : ( ( rule__LiteralRule__Alternatives ) ) ;
    public final void ruleLiteralRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:768:2: ( ( ( rule__LiteralRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:769:2: ( ( rule__LiteralRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:769:2: ( ( rule__LiteralRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:770:3: ( rule__LiteralRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getLiteralRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:771:3: ( rule__LiteralRule__Alternatives )
            // InternalDataDescriptionLanguage.g:771:4: rule__LiteralRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__LiteralRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getLiteralRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleLiteralRule"


    // $ANTLR start "entryRuleInstanceLiteralRule"
    // InternalDataDescriptionLanguage.g:780:1: entryRuleInstanceLiteralRule : ruleInstanceLiteralRule EOF ;
    public final void entryRuleInstanceLiteralRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:781:1: ( ruleInstanceLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:782:1: ruleInstanceLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getInstanceLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleInstanceLiteralRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getInstanceLiteralRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleInstanceLiteralRule"


    // $ANTLR start "ruleInstanceLiteralRule"
    // InternalDataDescriptionLanguage.g:789:1: ruleInstanceLiteralRule : ( ( rule__InstanceLiteralRule__Group__0 ) ) ;
    public final void ruleInstanceLiteralRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:793:2: ( ( ( rule__InstanceLiteralRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:794:2: ( ( rule__InstanceLiteralRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:794:2: ( ( rule__InstanceLiteralRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:795:3: ( rule__InstanceLiteralRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getInstanceLiteralRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:796:3: ( rule__InstanceLiteralRule__Group__0 )
            // InternalDataDescriptionLanguage.g:796:4: rule__InstanceLiteralRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__InstanceLiteralRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getInstanceLiteralRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleInstanceLiteralRule"


    // $ANTLR start "entryRuleAttributeRule"
    // InternalDataDescriptionLanguage.g:805:1: entryRuleAttributeRule : ruleAttributeRule EOF ;
    public final void entryRuleAttributeRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:806:1: ( ruleAttributeRule EOF )
            // InternalDataDescriptionLanguage.g:807:1: ruleAttributeRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleAttributeRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleAttributeRule"


    // $ANTLR start "ruleAttributeRule"
    // InternalDataDescriptionLanguage.g:814:1: ruleAttributeRule : ( ( rule__AttributeRule__Group__0 ) ) ;
    public final void ruleAttributeRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:818:2: ( ( ( rule__AttributeRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:819:2: ( ( rule__AttributeRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:819:2: ( ( rule__AttributeRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:820:3: ( rule__AttributeRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:821:3: ( rule__AttributeRule__Group__0 )
            // InternalDataDescriptionLanguage.g:821:4: rule__AttributeRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__AttributeRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleAttributeRule"


    // $ANTLR start "entryRuleNumberLiteralRule"
    // InternalDataDescriptionLanguage.g:830:1: entryRuleNumberLiteralRule : ruleNumberLiteralRule EOF ;
    public final void entryRuleNumberLiteralRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:831:1: ( ruleNumberLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:832:1: ruleNumberLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getNumberLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleNumberLiteralRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getNumberLiteralRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleNumberLiteralRule"


    // $ANTLR start "ruleNumberLiteralRule"
    // InternalDataDescriptionLanguage.g:839:1: ruleNumberLiteralRule : ( ( rule__NumberLiteralRule__Alternatives ) ) ;
    public final void ruleNumberLiteralRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:843:2: ( ( ( rule__NumberLiteralRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:844:2: ( ( rule__NumberLiteralRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:844:2: ( ( rule__NumberLiteralRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:845:3: ( rule__NumberLiteralRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getNumberLiteralRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:846:3: ( rule__NumberLiteralRule__Alternatives )
            // InternalDataDescriptionLanguage.g:846:4: rule__NumberLiteralRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__NumberLiteralRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getNumberLiteralRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleNumberLiteralRule"


    // $ANTLR start "entryRuleRealLiteralRule"
    // InternalDataDescriptionLanguage.g:855:1: entryRuleRealLiteralRule : ruleRealLiteralRule EOF ;
    public final void entryRuleRealLiteralRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:856:1: ( ruleRealLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:857:1: ruleRealLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getRealLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleRealLiteralRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getRealLiteralRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleRealLiteralRule"


    // $ANTLR start "ruleRealLiteralRule"
    // InternalDataDescriptionLanguage.g:864:1: ruleRealLiteralRule : ( ( rule__RealLiteralRule__Group__0 ) ) ;
    public final void ruleRealLiteralRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:868:2: ( ( ( rule__RealLiteralRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:869:2: ( ( rule__RealLiteralRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:869:2: ( ( rule__RealLiteralRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:870:3: ( rule__RealLiteralRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getRealLiteralRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:871:3: ( rule__RealLiteralRule__Group__0 )
            // InternalDataDescriptionLanguage.g:871:4: rule__RealLiteralRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__RealLiteralRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getRealLiteralRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleRealLiteralRule"


    // $ANTLR start "entryRuleIntegerLiteralRule"
    // InternalDataDescriptionLanguage.g:880:1: entryRuleIntegerLiteralRule : ruleIntegerLiteralRule EOF ;
    public final void entryRuleIntegerLiteralRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:881:1: ( ruleIntegerLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:882:1: ruleIntegerLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getIntegerLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleIntegerLiteralRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getIntegerLiteralRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleIntegerLiteralRule"


    // $ANTLR start "ruleIntegerLiteralRule"
    // InternalDataDescriptionLanguage.g:889:1: ruleIntegerLiteralRule : ( ( rule__IntegerLiteralRule__Group__0 ) ) ;
    public final void ruleIntegerLiteralRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:893:2: ( ( ( rule__IntegerLiteralRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:894:2: ( ( rule__IntegerLiteralRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:894:2: ( ( rule__IntegerLiteralRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:895:3: ( rule__IntegerLiteralRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getIntegerLiteralRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:896:3: ( rule__IntegerLiteralRule__Group__0 )
            // InternalDataDescriptionLanguage.g:896:4: rule__IntegerLiteralRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__IntegerLiteralRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getIntegerLiteralRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleIntegerLiteralRule"


    // $ANTLR start "entryRuleStringLiteralRule"
    // InternalDataDescriptionLanguage.g:905:1: entryRuleStringLiteralRule : ruleStringLiteralRule EOF ;
    public final void entryRuleStringLiteralRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:906:1: ( ruleStringLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:907:1: ruleStringLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStringLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleStringLiteralRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStringLiteralRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleStringLiteralRule"


    // $ANTLR start "ruleStringLiteralRule"
    // InternalDataDescriptionLanguage.g:914:1: ruleStringLiteralRule : ( ( rule__StringLiteralRule__LiteralAssignment ) ) ;
    public final void ruleStringLiteralRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:918:2: ( ( ( rule__StringLiteralRule__LiteralAssignment ) ) )
            // InternalDataDescriptionLanguage.g:919:2: ( ( rule__StringLiteralRule__LiteralAssignment ) )
            {
            // InternalDataDescriptionLanguage.g:919:2: ( ( rule__StringLiteralRule__LiteralAssignment ) )
            // InternalDataDescriptionLanguage.g:920:3: ( rule__StringLiteralRule__LiteralAssignment )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStringLiteralRuleAccess().getLiteralAssignment()); 
            }
            // InternalDataDescriptionLanguage.g:921:3: ( rule__StringLiteralRule__LiteralAssignment )
            // InternalDataDescriptionLanguage.g:921:4: rule__StringLiteralRule__LiteralAssignment
            {
            pushFollow(FOLLOW_2);
            rule__StringLiteralRule__LiteralAssignment();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getStringLiteralRuleAccess().getLiteralAssignment()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleStringLiteralRule"


    // $ANTLR start "entryRuleSiPrefixRule"
    // InternalDataDescriptionLanguage.g:930:1: entryRuleSiPrefixRule : ruleSiPrefixRule EOF ;
    public final void entryRuleSiPrefixRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:931:1: ( ruleSiPrefixRule EOF )
            // InternalDataDescriptionLanguage.g:932:1: ruleSiPrefixRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getSiPrefixRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleSiPrefixRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getSiPrefixRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleSiPrefixRule"


    // $ANTLR start "ruleSiPrefixRule"
    // InternalDataDescriptionLanguage.g:939:1: ruleSiPrefixRule : ( ( rule__SiPrefixRule__Alternatives ) ) ;
    public final void ruleSiPrefixRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:943:2: ( ( ( rule__SiPrefixRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:944:2: ( ( rule__SiPrefixRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:944:2: ( ( rule__SiPrefixRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:945:3: ( rule__SiPrefixRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getSiPrefixRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:946:3: ( rule__SiPrefixRule__Alternatives )
            // InternalDataDescriptionLanguage.g:946:4: rule__SiPrefixRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__SiPrefixRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getSiPrefixRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleSiPrefixRule"


    // $ANTLR start "entryRuleBooleanLiteralRule"
    // InternalDataDescriptionLanguage.g:955:1: entryRuleBooleanLiteralRule : ruleBooleanLiteralRule EOF ;
    public final void entryRuleBooleanLiteralRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:956:1: ( ruleBooleanLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:957:1: ruleBooleanLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBooleanLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleBooleanLiteralRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getBooleanLiteralRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleBooleanLiteralRule"


    // $ANTLR start "ruleBooleanLiteralRule"
    // InternalDataDescriptionLanguage.g:964:1: ruleBooleanLiteralRule : ( ( rule__BooleanLiteralRule__Group__0 ) ) ;
    public final void ruleBooleanLiteralRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:968:2: ( ( ( rule__BooleanLiteralRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:969:2: ( ( rule__BooleanLiteralRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:969:2: ( ( rule__BooleanLiteralRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:970:3: ( rule__BooleanLiteralRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBooleanLiteralRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:971:3: ( rule__BooleanLiteralRule__Group__0 )
            // InternalDataDescriptionLanguage.g:971:4: rule__BooleanLiteralRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__BooleanLiteralRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getBooleanLiteralRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleBooleanLiteralRule"


    // $ANTLR start "entryRuleConstraintRule"
    // InternalDataDescriptionLanguage.g:980:1: entryRuleConstraintRule : ruleConstraintRule EOF ;
    public final void entryRuleConstraintRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:981:1: ( ruleConstraintRule EOF )
            // InternalDataDescriptionLanguage.g:982:1: ruleConstraintRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getConstraintRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleConstraintRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getConstraintRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleConstraintRule"


    // $ANTLR start "ruleConstraintRule"
    // InternalDataDescriptionLanguage.g:989:1: ruleConstraintRule : ( ( rule__ConstraintRule__Group__0 ) ) ;
    public final void ruleConstraintRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:993:2: ( ( ( rule__ConstraintRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:994:2: ( ( rule__ConstraintRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:994:2: ( ( rule__ConstraintRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:995:3: ( rule__ConstraintRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getConstraintRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:996:3: ( rule__ConstraintRule__Group__0 )
            // InternalDataDescriptionLanguage.g:996:4: rule__ConstraintRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__ConstraintRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getConstraintRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleConstraintRule"


    // $ANTLR start "entryRuleEnumTypeDefinitionRule"
    // InternalDataDescriptionLanguage.g:1005:1: entryRuleEnumTypeDefinitionRule : ruleEnumTypeDefinitionRule EOF ;
    public final void entryRuleEnumTypeDefinitionRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:1006:1: ( ruleEnumTypeDefinitionRule EOF )
            // InternalDataDescriptionLanguage.g:1007:1: ruleEnumTypeDefinitionRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleEnumTypeDefinitionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleEnumTypeDefinitionRule"


    // $ANTLR start "ruleEnumTypeDefinitionRule"
    // InternalDataDescriptionLanguage.g:1014:1: ruleEnumTypeDefinitionRule : ( ( rule__EnumTypeDefinitionRule__Group__0 ) ) ;
    public final void ruleEnumTypeDefinitionRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1018:2: ( ( ( rule__EnumTypeDefinitionRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:1019:2: ( ( rule__EnumTypeDefinitionRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:1019:2: ( ( rule__EnumTypeDefinitionRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:1020:3: ( rule__EnumTypeDefinitionRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:1021:3: ( rule__EnumTypeDefinitionRule__Group__0 )
            // InternalDataDescriptionLanguage.g:1021:4: rule__EnumTypeDefinitionRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleEnumTypeDefinitionRule"


    // $ANTLR start "entryRuleEnumLiteralRule"
    // InternalDataDescriptionLanguage.g:1030:1: entryRuleEnumLiteralRule : ruleEnumLiteralRule EOF ;
    public final void entryRuleEnumLiteralRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:1031:1: ( ruleEnumLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:1032:1: ruleEnumLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleEnumLiteralRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumLiteralRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleEnumLiteralRule"


    // $ANTLR start "ruleEnumLiteralRule"
    // InternalDataDescriptionLanguage.g:1039:1: ruleEnumLiteralRule : ( ( rule__EnumLiteralRule__NameAssignment ) ) ;
    public final void ruleEnumLiteralRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1043:2: ( ( ( rule__EnumLiteralRule__NameAssignment ) ) )
            // InternalDataDescriptionLanguage.g:1044:2: ( ( rule__EnumLiteralRule__NameAssignment ) )
            {
            // InternalDataDescriptionLanguage.g:1044:2: ( ( rule__EnumLiteralRule__NameAssignment ) )
            // InternalDataDescriptionLanguage.g:1045:3: ( rule__EnumLiteralRule__NameAssignment )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumLiteralRuleAccess().getNameAssignment()); 
            }
            // InternalDataDescriptionLanguage.g:1046:3: ( rule__EnumLiteralRule__NameAssignment )
            // InternalDataDescriptionLanguage.g:1046:4: rule__EnumLiteralRule__NameAssignment
            {
            pushFollow(FOLLOW_2);
            rule__EnumLiteralRule__NameAssignment();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumLiteralRuleAccess().getNameAssignment()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleEnumLiteralRule"


    // $ANTLR start "entryRuleImportRule"
    // InternalDataDescriptionLanguage.g:1055:1: entryRuleImportRule : ruleImportRule EOF ;
    public final void entryRuleImportRule() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:1056:1: ( ruleImportRule EOF )
            // InternalDataDescriptionLanguage.g:1057:1: ruleImportRule EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getImportRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleImportRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getImportRuleRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleImportRule"


    // $ANTLR start "ruleImportRule"
    // InternalDataDescriptionLanguage.g:1064:1: ruleImportRule : ( ( rule__ImportRule__Group__0 ) ) ;
    public final void ruleImportRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1068:2: ( ( ( rule__ImportRule__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:1069:2: ( ( rule__ImportRule__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:1069:2: ( ( rule__ImportRule__Group__0 ) )
            // InternalDataDescriptionLanguage.g:1070:3: ( rule__ImportRule__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getImportRuleAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:1071:3: ( rule__ImportRule__Group__0 )
            // InternalDataDescriptionLanguage.g:1071:4: rule__ImportRule__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__ImportRule__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getImportRuleAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleImportRule"


    // $ANTLR start "entryRuleQualifiedName"
    // InternalDataDescriptionLanguage.g:1080:1: entryRuleQualifiedName : ruleQualifiedName EOF ;
    public final void entryRuleQualifiedName() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:1081:1: ( ruleQualifiedName EOF )
            // InternalDataDescriptionLanguage.g:1082:1: ruleQualifiedName EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getQualifiedNameRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getQualifiedNameRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleQualifiedName"


    // $ANTLR start "ruleQualifiedName"
    // InternalDataDescriptionLanguage.g:1089:1: ruleQualifiedName : ( ( rule__QualifiedName__Group__0 ) ) ;
    public final void ruleQualifiedName() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1093:2: ( ( ( rule__QualifiedName__Group__0 ) ) )
            // InternalDataDescriptionLanguage.g:1094:2: ( ( rule__QualifiedName__Group__0 ) )
            {
            // InternalDataDescriptionLanguage.g:1094:2: ( ( rule__QualifiedName__Group__0 ) )
            // InternalDataDescriptionLanguage.g:1095:3: ( rule__QualifiedName__Group__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getQualifiedNameAccess().getGroup()); 
            }
            // InternalDataDescriptionLanguage.g:1096:3: ( rule__QualifiedName__Group__0 )
            // InternalDataDescriptionLanguage.g:1096:4: rule__QualifiedName__Group__0
            {
            pushFollow(FOLLOW_2);
            rule__QualifiedName__Group__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getQualifiedNameAccess().getGroup()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleQualifiedName"


    // $ANTLR start "entryRuleStringOrId"
    // InternalDataDescriptionLanguage.g:1105:1: entryRuleStringOrId : ruleStringOrId EOF ;
    public final void entryRuleStringOrId() throws RecognitionException {
        try {
            // InternalDataDescriptionLanguage.g:1106:1: ( ruleStringOrId EOF )
            // InternalDataDescriptionLanguage.g:1107:1: ruleStringOrId EOF
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStringOrIdRule()); 
            }
            pushFollow(FOLLOW_1);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStringOrIdRule()); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {
        }
        return ;
    }
    // $ANTLR end "entryRuleStringOrId"


    // $ANTLR start "ruleStringOrId"
    // InternalDataDescriptionLanguage.g:1114:1: ruleStringOrId : ( ( rule__StringOrId__Alternatives ) ) ;
    public final void ruleStringOrId() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1118:2: ( ( ( rule__StringOrId__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:1119:2: ( ( rule__StringOrId__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:1119:2: ( ( rule__StringOrId__Alternatives ) )
            // InternalDataDescriptionLanguage.g:1120:3: ( rule__StringOrId__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStringOrIdAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:1121:3: ( rule__StringOrId__Alternatives )
            // InternalDataDescriptionLanguage.g:1121:4: rule__StringOrId__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__StringOrId__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getStringOrIdAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleStringOrId"


    // $ANTLR start "ruleRepresentationType"
    // InternalDataDescriptionLanguage.g:1130:1: ruleRepresentationType : ( ( rule__RepresentationType__Alternatives ) ) ;
    public final void ruleRepresentationType() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1134:1: ( ( ( rule__RepresentationType__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:1135:2: ( ( rule__RepresentationType__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:1135:2: ( ( rule__RepresentationType__Alternatives ) )
            // InternalDataDescriptionLanguage.g:1136:3: ( rule__RepresentationType__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getRepresentationTypeAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:1137:3: ( rule__RepresentationType__Alternatives )
            // InternalDataDescriptionLanguage.g:1137:4: rule__RepresentationType__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__RepresentationType__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getRepresentationTypeAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleRepresentationType"


    // $ANTLR start "ruleScaleType"
    // InternalDataDescriptionLanguage.g:1146:1: ruleScaleType : ( ( rule__ScaleType__Alternatives ) ) ;
    public final void ruleScaleType() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1150:1: ( ( ( rule__ScaleType__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:1151:2: ( ( rule__ScaleType__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:1151:2: ( ( rule__ScaleType__Alternatives ) )
            // InternalDataDescriptionLanguage.g:1152:3: ( rule__ScaleType__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getScaleTypeAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:1153:3: ( rule__ScaleType__Alternatives )
            // InternalDataDescriptionLanguage.g:1153:4: rule__ScaleType__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__ScaleType__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getScaleTypeAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleScaleType"


    // $ANTLR start "ruleComparisonOperatorRule"
    // InternalDataDescriptionLanguage.g:1162:1: ruleComparisonOperatorRule : ( ( rule__ComparisonOperatorRule__Alternatives ) ) ;
    public final void ruleComparisonOperatorRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1166:1: ( ( ( rule__ComparisonOperatorRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:1167:2: ( ( rule__ComparisonOperatorRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:1167:2: ( ( rule__ComparisonOperatorRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:1168:3: ( rule__ComparisonOperatorRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getComparisonOperatorRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:1169:3: ( rule__ComparisonOperatorRule__Alternatives )
            // InternalDataDescriptionLanguage.g:1169:4: rule__ComparisonOperatorRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__ComparisonOperatorRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getComparisonOperatorRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleComparisonOperatorRule"


    // $ANTLR start "ruleAddOrSubtractOperatorRule"
    // InternalDataDescriptionLanguage.g:1178:1: ruleAddOrSubtractOperatorRule : ( ( rule__AddOrSubtractOperatorRule__Alternatives ) ) ;
    public final void ruleAddOrSubtractOperatorRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1182:1: ( ( ( rule__AddOrSubtractOperatorRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:1183:2: ( ( rule__AddOrSubtractOperatorRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:1183:2: ( ( rule__AddOrSubtractOperatorRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:1184:3: ( rule__AddOrSubtractOperatorRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAddOrSubtractOperatorRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:1185:3: ( rule__AddOrSubtractOperatorRule__Alternatives )
            // InternalDataDescriptionLanguage.g:1185:4: rule__AddOrSubtractOperatorRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__AddOrSubtractOperatorRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAddOrSubtractOperatorRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleAddOrSubtractOperatorRule"


    // $ANTLR start "ruleMultiplyDivideModuloOperatorRule"
    // InternalDataDescriptionLanguage.g:1194:1: ruleMultiplyDivideModuloOperatorRule : ( ( rule__MultiplyDivideModuloOperatorRule__Alternatives ) ) ;
    public final void ruleMultiplyDivideModuloOperatorRule() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1198:1: ( ( ( rule__MultiplyDivideModuloOperatorRule__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:1199:2: ( ( rule__MultiplyDivideModuloOperatorRule__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:1199:2: ( ( rule__MultiplyDivideModuloOperatorRule__Alternatives ) )
            // InternalDataDescriptionLanguage.g:1200:3: ( rule__MultiplyDivideModuloOperatorRule__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:1201:3: ( rule__MultiplyDivideModuloOperatorRule__Alternatives )
            // InternalDataDescriptionLanguage.g:1201:4: rule__MultiplyDivideModuloOperatorRule__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__MultiplyDivideModuloOperatorRule__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleMultiplyDivideModuloOperatorRule"


    // $ANTLR start "ruleEnumScale"
    // InternalDataDescriptionLanguage.g:1210:1: ruleEnumScale : ( ( rule__EnumScale__Alternatives ) ) ;
    public final void ruleEnumScale() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1214:1: ( ( ( rule__EnumScale__Alternatives ) ) )
            // InternalDataDescriptionLanguage.g:1215:2: ( ( rule__EnumScale__Alternatives ) )
            {
            // InternalDataDescriptionLanguage.g:1215:2: ( ( rule__EnumScale__Alternatives ) )
            // InternalDataDescriptionLanguage.g:1216:3: ( rule__EnumScale__Alternatives )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumScaleAccess().getAlternatives()); 
            }
            // InternalDataDescriptionLanguage.g:1217:3: ( rule__EnumScale__Alternatives )
            // InternalDataDescriptionLanguage.g:1217:4: rule__EnumScale__Alternatives
            {
            pushFollow(FOLLOW_2);
            rule__EnumScale__Alternatives();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumScaleAccess().getAlternatives()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "ruleEnumScale"


    // $ANTLR start "rule__DataTypeDefinitionRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1225:1: rule__DataTypeDefinitionRule__Alternatives : ( ( ruleBaseDataTypeTypeDefinitionRule ) | ( ruleEnumTypeDefinitionRule ) );
    public final void rule__DataTypeDefinitionRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1229:1: ( ( ruleBaseDataTypeTypeDefinitionRule ) | ( ruleEnumTypeDefinitionRule ) )
            int alt1=2;
            switch ( input.LA(1) ) {
            case 63:
                {
                int LA1_1 = input.LA(2);

                if ( (synpred1_InternalDataDescriptionLanguage()) ) {
                    alt1=1;
                }
                else if ( (true) ) {
                    alt1=2;
                }
                else {
                    if (state.backtracking>0) {state.failed=true; return ;}
                    NoViableAltException nvae =
                        new NoViableAltException("", 1, 1, input);

                    throw nvae;
                }
                }
                break;
            case 22:
                {
                int LA1_2 = input.LA(2);

                if ( (synpred1_InternalDataDescriptionLanguage()) ) {
                    alt1=1;
                }
                else if ( (true) ) {
                    alt1=2;
                }
                else {
                    if (state.backtracking>0) {state.failed=true; return ;}
                    NoViableAltException nvae =
                        new NoViableAltException("", 1, 2, input);

                    throw nvae;
                }
                }
                break;
            case 23:
                {
                int LA1_3 = input.LA(2);

                if ( (synpred1_InternalDataDescriptionLanguage()) ) {
                    alt1=1;
                }
                else if ( (true) ) {
                    alt1=2;
                }
                else {
                    if (state.backtracking>0) {state.failed=true; return ;}
                    NoViableAltException nvae =
                        new NoViableAltException("", 1, 3, input);

                    throw nvae;
                }
                }
                break;
            case 24:
            case 25:
                {
                alt1=1;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 1, 0, input);

                throw nvae;
            }

            switch (alt1) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1230:2: ( ruleBaseDataTypeTypeDefinitionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1230:2: ( ruleBaseDataTypeTypeDefinitionRule )
                    // InternalDataDescriptionLanguage.g:1231:3: ruleBaseDataTypeTypeDefinitionRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getDataTypeDefinitionRuleAccess().getBaseDataTypeTypeDefinitionRuleParserRuleCall_0()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleBaseDataTypeTypeDefinitionRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getDataTypeDefinitionRuleAccess().getBaseDataTypeTypeDefinitionRuleParserRuleCall_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1236:2: ( ruleEnumTypeDefinitionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1236:2: ( ruleEnumTypeDefinitionRule )
                    // InternalDataDescriptionLanguage.g:1237:3: ruleEnumTypeDefinitionRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getDataTypeDefinitionRuleAccess().getEnumTypeDefinitionRuleParserRuleCall_1()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleEnumTypeDefinitionRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getDataTypeDefinitionRuleAccess().getEnumTypeDefinitionRuleParserRuleCall_1()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataTypeDefinitionRule__Alternatives"


    // $ANTLR start "rule__DataDescriptionRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1246:1: rule__DataDescriptionRule__Alternatives : ( ( ruleTypedBaseDataDescriptionRule ) | ( ruleUntypedBaseDataDescriptionRule ) | ( ruleStructuredDataDescriptionRule ) );
    public final void rule__DataDescriptionRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1250:1: ( ( ruleTypedBaseDataDescriptionRule ) | ( ruleUntypedBaseDataDescriptionRule ) | ( ruleStructuredDataDescriptionRule ) )
            int alt2=3;
            alt2 = dfa2.predict(input);
            switch (alt2) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1251:2: ( ruleTypedBaseDataDescriptionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1251:2: ( ruleTypedBaseDataDescriptionRule )
                    // InternalDataDescriptionLanguage.g:1252:3: ruleTypedBaseDataDescriptionRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getDataDescriptionRuleAccess().getTypedBaseDataDescriptionRuleParserRuleCall_0()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleTypedBaseDataDescriptionRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getDataDescriptionRuleAccess().getTypedBaseDataDescriptionRuleParserRuleCall_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1257:2: ( ruleUntypedBaseDataDescriptionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1257:2: ( ruleUntypedBaseDataDescriptionRule )
                    // InternalDataDescriptionLanguage.g:1258:3: ruleUntypedBaseDataDescriptionRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getDataDescriptionRuleAccess().getUntypedBaseDataDescriptionRuleParserRuleCall_1()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleUntypedBaseDataDescriptionRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getDataDescriptionRuleAccess().getUntypedBaseDataDescriptionRuleParserRuleCall_1()); 
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:1263:2: ( ruleStructuredDataDescriptionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1263:2: ( ruleStructuredDataDescriptionRule )
                    // InternalDataDescriptionLanguage.g:1264:3: ruleStructuredDataDescriptionRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getDataDescriptionRuleAccess().getStructuredDataDescriptionRuleParserRuleCall_2()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleStructuredDataDescriptionRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getDataDescriptionRuleAccess().getStructuredDataDescriptionRuleParserRuleCall_2()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionRule__Alternatives"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Alternatives_5"
    // InternalDataDescriptionLanguage.g:1273:1: rule__TypedBaseDataDescriptionRule__Alternatives_5 : ( ( ( rule__TypedBaseDataDescriptionRule__Group_5_0__0 ) ) | ( ( rule__TypedBaseDataDescriptionRule__Group_5_1__0 ) ) );
    public final void rule__TypedBaseDataDescriptionRule__Alternatives_5() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1277:1: ( ( ( rule__TypedBaseDataDescriptionRule__Group_5_0__0 ) ) | ( ( rule__TypedBaseDataDescriptionRule__Group_5_1__0 ) ) )
            int alt3=2;
            int LA3_0 = input.LA(1);

            if ( (LA3_0==45) ) {
                alt3=1;
            }
            else if ( (LA3_0==47) ) {
                alt3=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 3, 0, input);

                throw nvae;
            }
            switch (alt3) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1278:2: ( ( rule__TypedBaseDataDescriptionRule__Group_5_0__0 ) )
                    {
                    // InternalDataDescriptionLanguage.g:1278:2: ( ( rule__TypedBaseDataDescriptionRule__Group_5_0__0 ) )
                    // InternalDataDescriptionLanguage.g:1279:3: ( rule__TypedBaseDataDescriptionRule__Group_5_0__0 )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getGroup_5_0()); 
                    }
                    // InternalDataDescriptionLanguage.g:1280:3: ( rule__TypedBaseDataDescriptionRule__Group_5_0__0 )
                    // InternalDataDescriptionLanguage.g:1280:4: rule__TypedBaseDataDescriptionRule__Group_5_0__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__TypedBaseDataDescriptionRule__Group_5_0__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getGroup_5_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1284:2: ( ( rule__TypedBaseDataDescriptionRule__Group_5_1__0 ) )
                    {
                    // InternalDataDescriptionLanguage.g:1284:2: ( ( rule__TypedBaseDataDescriptionRule__Group_5_1__0 ) )
                    // InternalDataDescriptionLanguage.g:1285:3: ( rule__TypedBaseDataDescriptionRule__Group_5_1__0 )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getGroup_5_1()); 
                    }
                    // InternalDataDescriptionLanguage.g:1286:3: ( rule__TypedBaseDataDescriptionRule__Group_5_1__0 )
                    // InternalDataDescriptionLanguage.g:1286:4: rule__TypedBaseDataDescriptionRule__Group_5_1__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__TypedBaseDataDescriptionRule__Group_5_1__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getGroup_5_1()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Alternatives_5"


    // $ANTLR start "rule__NotExpressionRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1294:1: rule__NotExpressionRule__Alternatives : ( ( ruleComparisonExpressionRule ) | ( ( rule__NotExpressionRule__Group_1__0 ) ) );
    public final void rule__NotExpressionRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1298:1: ( ( ruleComparisonExpressionRule ) | ( ( rule__NotExpressionRule__Group_1__0 ) ) )
            int alt4=2;
            int LA4_0 = input.LA(1);

            if ( ((LA4_0>=RULE_ID && LA4_0<=RULE_INT)||LA4_0==17||(LA4_0>=32 && LA4_0<=33)||LA4_0==42||LA4_0==48||LA4_0==54||LA4_0==56||(LA4_0>=59 && LA4_0<=60)||LA4_0==66) ) {
                alt4=1;
            }
            else if ( (LA4_0==52) ) {
                alt4=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 4, 0, input);

                throw nvae;
            }
            switch (alt4) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1299:2: ( ruleComparisonExpressionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1299:2: ( ruleComparisonExpressionRule )
                    // InternalDataDescriptionLanguage.g:1300:3: ruleComparisonExpressionRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getNotExpressionRuleAccess().getComparisonExpressionRuleParserRuleCall_0()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleComparisonExpressionRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getNotExpressionRuleAccess().getComparisonExpressionRuleParserRuleCall_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1305:2: ( ( rule__NotExpressionRule__Group_1__0 ) )
                    {
                    // InternalDataDescriptionLanguage.g:1305:2: ( ( rule__NotExpressionRule__Group_1__0 ) )
                    // InternalDataDescriptionLanguage.g:1306:3: ( rule__NotExpressionRule__Group_1__0 )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getNotExpressionRuleAccess().getGroup_1()); 
                    }
                    // InternalDataDescriptionLanguage.g:1307:3: ( rule__NotExpressionRule__Group_1__0 )
                    // InternalDataDescriptionLanguage.g:1307:4: rule__NotExpressionRule__Group_1__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__NotExpressionRule__Group_1__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getNotExpressionRuleAccess().getGroup_1()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__NotExpressionRule__Alternatives"


    // $ANTLR start "rule__UnaryAddOrSubtractExpressionRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1315:1: rule__UnaryAddOrSubtractExpressionRule__Alternatives : ( ( rulePrimaryExpressionRule ) | ( ( rule__UnaryAddOrSubtractExpressionRule__Group_1__0 ) ) );
    public final void rule__UnaryAddOrSubtractExpressionRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1319:1: ( ( rulePrimaryExpressionRule ) | ( ( rule__UnaryAddOrSubtractExpressionRule__Group_1__0 ) ) )
            int alt5=2;
            int LA5_0 = input.LA(1);

            if ( ((LA5_0>=RULE_ID && LA5_0<=RULE_INT)||LA5_0==17||LA5_0==42||LA5_0==48||LA5_0==54||LA5_0==56||(LA5_0>=59 && LA5_0<=60)||LA5_0==66) ) {
                alt5=1;
            }
            else if ( ((LA5_0>=32 && LA5_0<=33)) ) {
                alt5=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 5, 0, input);

                throw nvae;
            }
            switch (alt5) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1320:2: ( rulePrimaryExpressionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1320:2: ( rulePrimaryExpressionRule )
                    // InternalDataDescriptionLanguage.g:1321:3: rulePrimaryExpressionRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getPrimaryExpressionRuleParserRuleCall_0()); 
                    }
                    pushFollow(FOLLOW_2);
                    rulePrimaryExpressionRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getPrimaryExpressionRuleParserRuleCall_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1326:2: ( ( rule__UnaryAddOrSubtractExpressionRule__Group_1__0 ) )
                    {
                    // InternalDataDescriptionLanguage.g:1326:2: ( ( rule__UnaryAddOrSubtractExpressionRule__Group_1__0 ) )
                    // InternalDataDescriptionLanguage.g:1327:3: ( rule__UnaryAddOrSubtractExpressionRule__Group_1__0 )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getGroup_1()); 
                    }
                    // InternalDataDescriptionLanguage.g:1328:3: ( rule__UnaryAddOrSubtractExpressionRule__Group_1__0 )
                    // InternalDataDescriptionLanguage.g:1328:4: rule__UnaryAddOrSubtractExpressionRule__Group_1__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__UnaryAddOrSubtractExpressionRule__Group_1__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getGroup_1()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UnaryAddOrSubtractExpressionRule__Alternatives"


    // $ANTLR start "rule__PrimaryExpressionRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1336:1: rule__PrimaryExpressionRule__Alternatives : ( ( ruleArrayRule ) | ( ruleCallRule ) | ( ruleLiteralRule ) | ( ( rule__PrimaryExpressionRule__Group_3__0 ) ) | ( rulePathExpressionRule ) | ( ruleReferenceRule ) );
    public final void rule__PrimaryExpressionRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1340:1: ( ( ruleArrayRule ) | ( ruleCallRule ) | ( ruleLiteralRule ) | ( ( rule__PrimaryExpressionRule__Group_3__0 ) ) | ( rulePathExpressionRule ) | ( ruleReferenceRule ) )
            int alt6=6;
            alt6 = dfa6.predict(input);
            switch (alt6) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1341:2: ( ruleArrayRule )
                    {
                    // InternalDataDescriptionLanguage.g:1341:2: ( ruleArrayRule )
                    // InternalDataDescriptionLanguage.g:1342:3: ruleArrayRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getPrimaryExpressionRuleAccess().getArrayRuleParserRuleCall_0()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleArrayRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getPrimaryExpressionRuleAccess().getArrayRuleParserRuleCall_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1347:2: ( ruleCallRule )
                    {
                    // InternalDataDescriptionLanguage.g:1347:2: ( ruleCallRule )
                    // InternalDataDescriptionLanguage.g:1348:3: ruleCallRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getPrimaryExpressionRuleAccess().getCallRuleParserRuleCall_1()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleCallRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getPrimaryExpressionRuleAccess().getCallRuleParserRuleCall_1()); 
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:1353:2: ( ruleLiteralRule )
                    {
                    // InternalDataDescriptionLanguage.g:1353:2: ( ruleLiteralRule )
                    // InternalDataDescriptionLanguage.g:1354:3: ruleLiteralRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getPrimaryExpressionRuleAccess().getLiteralRuleParserRuleCall_2()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleLiteralRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getPrimaryExpressionRuleAccess().getLiteralRuleParserRuleCall_2()); 
                    }

                    }


                    }
                    break;
                case 4 :
                    // InternalDataDescriptionLanguage.g:1359:2: ( ( rule__PrimaryExpressionRule__Group_3__0 ) )
                    {
                    // InternalDataDescriptionLanguage.g:1359:2: ( ( rule__PrimaryExpressionRule__Group_3__0 ) )
                    // InternalDataDescriptionLanguage.g:1360:3: ( rule__PrimaryExpressionRule__Group_3__0 )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getPrimaryExpressionRuleAccess().getGroup_3()); 
                    }
                    // InternalDataDescriptionLanguage.g:1361:3: ( rule__PrimaryExpressionRule__Group_3__0 )
                    // InternalDataDescriptionLanguage.g:1361:4: rule__PrimaryExpressionRule__Group_3__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__PrimaryExpressionRule__Group_3__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getPrimaryExpressionRuleAccess().getGroup_3()); 
                    }

                    }


                    }
                    break;
                case 5 :
                    // InternalDataDescriptionLanguage.g:1365:2: ( rulePathExpressionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1365:2: ( rulePathExpressionRule )
                    // InternalDataDescriptionLanguage.g:1366:3: rulePathExpressionRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getPrimaryExpressionRuleAccess().getPathExpressionRuleParserRuleCall_4()); 
                    }
                    pushFollow(FOLLOW_2);
                    rulePathExpressionRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getPrimaryExpressionRuleAccess().getPathExpressionRuleParserRuleCall_4()); 
                    }

                    }


                    }
                    break;
                case 6 :
                    // InternalDataDescriptionLanguage.g:1371:2: ( ruleReferenceRule )
                    {
                    // InternalDataDescriptionLanguage.g:1371:2: ( ruleReferenceRule )
                    // InternalDataDescriptionLanguage.g:1372:3: ruleReferenceRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getPrimaryExpressionRuleAccess().getReferenceRuleParserRuleCall_5()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleReferenceRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getPrimaryExpressionRuleAccess().getReferenceRuleParserRuleCall_5()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PrimaryExpressionRule__Alternatives"


    // $ANTLR start "rule__ReferenceRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1381:1: rule__ReferenceRule__Alternatives : ( ( ruleValueDefinitionReferenceRule ) | ( ruleTypeDefinitionReferenceRule ) | ( ruleAttributeReferenceRule ) );
    public final void rule__ReferenceRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1385:1: ( ( ruleValueDefinitionReferenceRule ) | ( ruleTypeDefinitionReferenceRule ) | ( ruleAttributeReferenceRule ) )
            int alt7=3;
            switch ( input.LA(1) ) {
            case RULE_ID:
            case RULE_QUOTED_ID:
                {
                alt7=1;
                }
                break;
            case 42:
            case 48:
                {
                alt7=2;
                }
                break;
            case 60:
                {
                alt7=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 7, 0, input);

                throw nvae;
            }

            switch (alt7) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1386:2: ( ruleValueDefinitionReferenceRule )
                    {
                    // InternalDataDescriptionLanguage.g:1386:2: ( ruleValueDefinitionReferenceRule )
                    // InternalDataDescriptionLanguage.g:1387:3: ruleValueDefinitionReferenceRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getReferenceRuleAccess().getValueDefinitionReferenceRuleParserRuleCall_0()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleValueDefinitionReferenceRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getReferenceRuleAccess().getValueDefinitionReferenceRuleParserRuleCall_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1392:2: ( ruleTypeDefinitionReferenceRule )
                    {
                    // InternalDataDescriptionLanguage.g:1392:2: ( ruleTypeDefinitionReferenceRule )
                    // InternalDataDescriptionLanguage.g:1393:3: ruleTypeDefinitionReferenceRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getReferenceRuleAccess().getTypeDefinitionReferenceRuleParserRuleCall_1()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleTypeDefinitionReferenceRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getReferenceRuleAccess().getTypeDefinitionReferenceRuleParserRuleCall_1()); 
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:1398:2: ( ruleAttributeReferenceRule )
                    {
                    // InternalDataDescriptionLanguage.g:1398:2: ( ruleAttributeReferenceRule )
                    // InternalDataDescriptionLanguage.g:1399:3: ruleAttributeReferenceRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getReferenceRuleAccess().getAttributeReferenceRuleParserRuleCall_2()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleAttributeReferenceRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getReferenceRuleAccess().getAttributeReferenceRuleParserRuleCall_2()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ReferenceRule__Alternatives"


    // $ANTLR start "rule__TypeDefinitionReferenceRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1408:1: rule__TypeDefinitionReferenceRule__Alternatives : ( ( ruleBaseDataReferenceRule ) | ( ruleStructuredDataDescriptionReferenceRule ) );
    public final void rule__TypeDefinitionReferenceRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1412:1: ( ( ruleBaseDataReferenceRule ) | ( ruleStructuredDataDescriptionReferenceRule ) )
            int alt8=2;
            int LA8_0 = input.LA(1);

            if ( (LA8_0==42) ) {
                alt8=1;
            }
            else if ( (LA8_0==48) ) {
                alt8=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 8, 0, input);

                throw nvae;
            }
            switch (alt8) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1413:2: ( ruleBaseDataReferenceRule )
                    {
                    // InternalDataDescriptionLanguage.g:1413:2: ( ruleBaseDataReferenceRule )
                    // InternalDataDescriptionLanguage.g:1414:3: ruleBaseDataReferenceRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getTypeDefinitionReferenceRuleAccess().getBaseDataReferenceRuleParserRuleCall_0()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleBaseDataReferenceRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getTypeDefinitionReferenceRuleAccess().getBaseDataReferenceRuleParserRuleCall_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1419:2: ( ruleStructuredDataDescriptionReferenceRule )
                    {
                    // InternalDataDescriptionLanguage.g:1419:2: ( ruleStructuredDataDescriptionReferenceRule )
                    // InternalDataDescriptionLanguage.g:1420:3: ruleStructuredDataDescriptionReferenceRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getTypeDefinitionReferenceRuleAccess().getStructuredDataDescriptionReferenceRuleParserRuleCall_1()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleStructuredDataDescriptionReferenceRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getTypeDefinitionReferenceRuleAccess().getStructuredDataDescriptionReferenceRuleParserRuleCall_1()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypeDefinitionReferenceRule__Alternatives"


    // $ANTLR start "rule__LiteralRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1429:1: rule__LiteralRule__Alternatives : ( ( ruleNumberLiteralRule ) | ( ruleStringLiteralRule ) | ( ruleBooleanLiteralRule ) | ( ruleInstanceLiteralRule ) );
    public final void rule__LiteralRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1433:1: ( ( ruleNumberLiteralRule ) | ( ruleStringLiteralRule ) | ( ruleBooleanLiteralRule ) | ( ruleInstanceLiteralRule ) )
            int alt9=4;
            switch ( input.LA(1) ) {
            case RULE_DOUBLE:
            case RULE_INT:
                {
                alt9=1;
                }
                break;
            case RULE_STRING:
                {
                alt9=2;
                }
                break;
            case 17:
            case 66:
                {
                alt9=3;
                }
                break;
            case RULE_ID:
            case RULE_QUOTED_ID:
                {
                alt9=4;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 9, 0, input);

                throw nvae;
            }

            switch (alt9) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1434:2: ( ruleNumberLiteralRule )
                    {
                    // InternalDataDescriptionLanguage.g:1434:2: ( ruleNumberLiteralRule )
                    // InternalDataDescriptionLanguage.g:1435:3: ruleNumberLiteralRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getLiteralRuleAccess().getNumberLiteralRuleParserRuleCall_0()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleNumberLiteralRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getLiteralRuleAccess().getNumberLiteralRuleParserRuleCall_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1440:2: ( ruleStringLiteralRule )
                    {
                    // InternalDataDescriptionLanguage.g:1440:2: ( ruleStringLiteralRule )
                    // InternalDataDescriptionLanguage.g:1441:3: ruleStringLiteralRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getLiteralRuleAccess().getStringLiteralRuleParserRuleCall_1()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleStringLiteralRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getLiteralRuleAccess().getStringLiteralRuleParserRuleCall_1()); 
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:1446:2: ( ruleBooleanLiteralRule )
                    {
                    // InternalDataDescriptionLanguage.g:1446:2: ( ruleBooleanLiteralRule )
                    // InternalDataDescriptionLanguage.g:1447:3: ruleBooleanLiteralRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getLiteralRuleAccess().getBooleanLiteralRuleParserRuleCall_2()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleBooleanLiteralRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getLiteralRuleAccess().getBooleanLiteralRuleParserRuleCall_2()); 
                    }

                    }


                    }
                    break;
                case 4 :
                    // InternalDataDescriptionLanguage.g:1452:2: ( ruleInstanceLiteralRule )
                    {
                    // InternalDataDescriptionLanguage.g:1452:2: ( ruleInstanceLiteralRule )
                    // InternalDataDescriptionLanguage.g:1453:3: ruleInstanceLiteralRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getLiteralRuleAccess().getInstanceLiteralRuleParserRuleCall_3()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleInstanceLiteralRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getLiteralRuleAccess().getInstanceLiteralRuleParserRuleCall_3()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__LiteralRule__Alternatives"


    // $ANTLR start "rule__NumberLiteralRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1462:1: rule__NumberLiteralRule__Alternatives : ( ( ruleRealLiteralRule ) | ( ruleIntegerLiteralRule ) );
    public final void rule__NumberLiteralRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1466:1: ( ( ruleRealLiteralRule ) | ( ruleIntegerLiteralRule ) )
            int alt10=2;
            int LA10_0 = input.LA(1);

            if ( (LA10_0==RULE_DOUBLE) ) {
                alt10=1;
            }
            else if ( (LA10_0==RULE_INT) ) {
                alt10=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 10, 0, input);

                throw nvae;
            }
            switch (alt10) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1467:2: ( ruleRealLiteralRule )
                    {
                    // InternalDataDescriptionLanguage.g:1467:2: ( ruleRealLiteralRule )
                    // InternalDataDescriptionLanguage.g:1468:3: ruleRealLiteralRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getNumberLiteralRuleAccess().getRealLiteralRuleParserRuleCall_0()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleRealLiteralRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getNumberLiteralRuleAccess().getRealLiteralRuleParserRuleCall_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1473:2: ( ruleIntegerLiteralRule )
                    {
                    // InternalDataDescriptionLanguage.g:1473:2: ( ruleIntegerLiteralRule )
                    // InternalDataDescriptionLanguage.g:1474:3: ruleIntegerLiteralRule
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getNumberLiteralRuleAccess().getIntegerLiteralRuleParserRuleCall_1()); 
                    }
                    pushFollow(FOLLOW_2);
                    ruleIntegerLiteralRule();

                    state._fsp--;
                    if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getNumberLiteralRuleAccess().getIntegerLiteralRuleParserRuleCall_1()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__NumberLiteralRule__Alternatives"


    // $ANTLR start "rule__SiPrefixRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1483:1: rule__SiPrefixRule__Alternatives : ( ( RULE_ID ) | ( '\\u00B5' ) | ( '\\u03BC' ) );
    public final void rule__SiPrefixRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1487:1: ( ( RULE_ID ) | ( '\\u00B5' ) | ( '\\u03BC' ) )
            int alt11=3;
            switch ( input.LA(1) ) {
            case RULE_ID:
                {
                alt11=1;
                }
                break;
            case 15:
                {
                alt11=2;
                }
                break;
            case 16:
                {
                alt11=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 11, 0, input);

                throw nvae;
            }

            switch (alt11) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1488:2: ( RULE_ID )
                    {
                    // InternalDataDescriptionLanguage.g:1488:2: ( RULE_ID )
                    // InternalDataDescriptionLanguage.g:1489:3: RULE_ID
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getSiPrefixRuleAccess().getIDTerminalRuleCall_0()); 
                    }
                    match(input,RULE_ID,FOLLOW_2); if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getSiPrefixRuleAccess().getIDTerminalRuleCall_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1494:2: ( '\\u00B5' )
                    {
                    // InternalDataDescriptionLanguage.g:1494:2: ( '\\u00B5' )
                    // InternalDataDescriptionLanguage.g:1495:3: '\\u00B5'
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getSiPrefixRuleAccess().getMicroSignKeyword_1()); 
                    }
                    match(input,15,FOLLOW_2); if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getSiPrefixRuleAccess().getMicroSignKeyword_1()); 
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:1500:2: ( '\\u03BC' )
                    {
                    // InternalDataDescriptionLanguage.g:1500:2: ( '\\u03BC' )
                    // InternalDataDescriptionLanguage.g:1501:3: '\\u03BC'
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getSiPrefixRuleAccess().getGreekSmallLetterMuKeyword_2()); 
                    }
                    match(input,16,FOLLOW_2); if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getSiPrefixRuleAccess().getGreekSmallLetterMuKeyword_2()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__SiPrefixRule__Alternatives"


    // $ANTLR start "rule__BooleanLiteralRule__Alternatives_1"
    // InternalDataDescriptionLanguage.g:1510:1: rule__BooleanLiteralRule__Alternatives_1 : ( ( ( rule__BooleanLiteralRule__LiteralAssignment_1_0 ) ) | ( 'false' ) );
    public final void rule__BooleanLiteralRule__Alternatives_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1514:1: ( ( ( rule__BooleanLiteralRule__LiteralAssignment_1_0 ) ) | ( 'false' ) )
            int alt12=2;
            int LA12_0 = input.LA(1);

            if ( (LA12_0==66) ) {
                alt12=1;
            }
            else if ( (LA12_0==17) ) {
                alt12=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 12, 0, input);

                throw nvae;
            }
            switch (alt12) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1515:2: ( ( rule__BooleanLiteralRule__LiteralAssignment_1_0 ) )
                    {
                    // InternalDataDescriptionLanguage.g:1515:2: ( ( rule__BooleanLiteralRule__LiteralAssignment_1_0 ) )
                    // InternalDataDescriptionLanguage.g:1516:3: ( rule__BooleanLiteralRule__LiteralAssignment_1_0 )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getBooleanLiteralRuleAccess().getLiteralAssignment_1_0()); 
                    }
                    // InternalDataDescriptionLanguage.g:1517:3: ( rule__BooleanLiteralRule__LiteralAssignment_1_0 )
                    // InternalDataDescriptionLanguage.g:1517:4: rule__BooleanLiteralRule__LiteralAssignment_1_0
                    {
                    pushFollow(FOLLOW_2);
                    rule__BooleanLiteralRule__LiteralAssignment_1_0();

                    state._fsp--;
                    if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getBooleanLiteralRuleAccess().getLiteralAssignment_1_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1521:2: ( 'false' )
                    {
                    // InternalDataDescriptionLanguage.g:1521:2: ( 'false' )
                    // InternalDataDescriptionLanguage.g:1522:3: 'false'
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getBooleanLiteralRuleAccess().getFalseKeyword_1_1()); 
                    }
                    match(input,17,FOLLOW_2); if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getBooleanLiteralRuleAccess().getFalseKeyword_1_1()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BooleanLiteralRule__Alternatives_1"


    // $ANTLR start "rule__StringOrId__Alternatives"
    // InternalDataDescriptionLanguage.g:1531:1: rule__StringOrId__Alternatives : ( ( RULE_QUOTED_ID ) | ( RULE_ID ) );
    public final void rule__StringOrId__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1535:1: ( ( RULE_QUOTED_ID ) | ( RULE_ID ) )
            int alt13=2;
            int LA13_0 = input.LA(1);

            if ( (LA13_0==RULE_QUOTED_ID) ) {
                alt13=1;
            }
            else if ( (LA13_0==RULE_ID) ) {
                alt13=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 13, 0, input);

                throw nvae;
            }
            switch (alt13) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1536:2: ( RULE_QUOTED_ID )
                    {
                    // InternalDataDescriptionLanguage.g:1536:2: ( RULE_QUOTED_ID )
                    // InternalDataDescriptionLanguage.g:1537:3: RULE_QUOTED_ID
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getStringOrIdAccess().getQUOTED_IDTerminalRuleCall_0()); 
                    }
                    match(input,RULE_QUOTED_ID,FOLLOW_2); if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getStringOrIdAccess().getQUOTED_IDTerminalRuleCall_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1542:2: ( RULE_ID )
                    {
                    // InternalDataDescriptionLanguage.g:1542:2: ( RULE_ID )
                    // InternalDataDescriptionLanguage.g:1543:3: RULE_ID
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getStringOrIdAccess().getIDTerminalRuleCall_1()); 
                    }
                    match(input,RULE_ID,FOLLOW_2); if (state.failed) return ;
                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getStringOrIdAccess().getIDTerminalRuleCall_1()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StringOrId__Alternatives"


    // $ANTLR start "rule__RepresentationType__Alternatives"
    // InternalDataDescriptionLanguage.g:1552:1: rule__RepresentationType__Alternatives : ( ( ( 'real' ) ) | ( ( 'integer' ) ) | ( ( 'boolean' ) ) | ( ( 'string' ) ) );
    public final void rule__RepresentationType__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1556:1: ( ( ( 'real' ) ) | ( ( 'integer' ) ) | ( ( 'boolean' ) ) | ( ( 'string' ) ) )
            int alt14=4;
            switch ( input.LA(1) ) {
            case 18:
                {
                alt14=1;
                }
                break;
            case 19:
                {
                alt14=2;
                }
                break;
            case 20:
                {
                alt14=3;
                }
                break;
            case 21:
                {
                alt14=4;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 14, 0, input);

                throw nvae;
            }

            switch (alt14) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1557:2: ( ( 'real' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1557:2: ( ( 'real' ) )
                    // InternalDataDescriptionLanguage.g:1558:3: ( 'real' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getRepresentationTypeAccess().getRealEnumLiteralDeclaration_0()); 
                    }
                    // InternalDataDescriptionLanguage.g:1559:3: ( 'real' )
                    // InternalDataDescriptionLanguage.g:1559:4: 'real'
                    {
                    match(input,18,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getRepresentationTypeAccess().getRealEnumLiteralDeclaration_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1563:2: ( ( 'integer' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1563:2: ( ( 'integer' ) )
                    // InternalDataDescriptionLanguage.g:1564:3: ( 'integer' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getRepresentationTypeAccess().getIntegerEnumLiteralDeclaration_1()); 
                    }
                    // InternalDataDescriptionLanguage.g:1565:3: ( 'integer' )
                    // InternalDataDescriptionLanguage.g:1565:4: 'integer'
                    {
                    match(input,19,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getRepresentationTypeAccess().getIntegerEnumLiteralDeclaration_1()); 
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:1569:2: ( ( 'boolean' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1569:2: ( ( 'boolean' ) )
                    // InternalDataDescriptionLanguage.g:1570:3: ( 'boolean' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getRepresentationTypeAccess().getBooleanEnumLiteralDeclaration_2()); 
                    }
                    // InternalDataDescriptionLanguage.g:1571:3: ( 'boolean' )
                    // InternalDataDescriptionLanguage.g:1571:4: 'boolean'
                    {
                    match(input,20,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getRepresentationTypeAccess().getBooleanEnumLiteralDeclaration_2()); 
                    }

                    }


                    }
                    break;
                case 4 :
                    // InternalDataDescriptionLanguage.g:1575:2: ( ( 'string' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1575:2: ( ( 'string' ) )
                    // InternalDataDescriptionLanguage.g:1576:3: ( 'string' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getRepresentationTypeAccess().getStringEnumLiteralDeclaration_3()); 
                    }
                    // InternalDataDescriptionLanguage.g:1577:3: ( 'string' )
                    // InternalDataDescriptionLanguage.g:1577:4: 'string'
                    {
                    match(input,21,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getRepresentationTypeAccess().getStringEnumLiteralDeclaration_3()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__RepresentationType__Alternatives"


    // $ANTLR start "rule__ScaleType__Alternatives"
    // InternalDataDescriptionLanguage.g:1585:1: rule__ScaleType__Alternatives : ( ( ( 'nominal' ) ) | ( ( 'ordinal' ) ) | ( ( 'cardinal' ) ) | ( ( 'quotient' ) ) );
    public final void rule__ScaleType__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1589:1: ( ( ( 'nominal' ) ) | ( ( 'ordinal' ) ) | ( ( 'cardinal' ) ) | ( ( 'quotient' ) ) )
            int alt15=4;
            switch ( input.LA(1) ) {
            case 22:
                {
                alt15=1;
                }
                break;
            case 23:
                {
                alt15=2;
                }
                break;
            case 24:
                {
                alt15=3;
                }
                break;
            case 25:
                {
                alt15=4;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 15, 0, input);

                throw nvae;
            }

            switch (alt15) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1590:2: ( ( 'nominal' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1590:2: ( ( 'nominal' ) )
                    // InternalDataDescriptionLanguage.g:1591:3: ( 'nominal' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getScaleTypeAccess().getNominalEnumLiteralDeclaration_0()); 
                    }
                    // InternalDataDescriptionLanguage.g:1592:3: ( 'nominal' )
                    // InternalDataDescriptionLanguage.g:1592:4: 'nominal'
                    {
                    match(input,22,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getScaleTypeAccess().getNominalEnumLiteralDeclaration_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1596:2: ( ( 'ordinal' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1596:2: ( ( 'ordinal' ) )
                    // InternalDataDescriptionLanguage.g:1597:3: ( 'ordinal' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getScaleTypeAccess().getOrdinalEnumLiteralDeclaration_1()); 
                    }
                    // InternalDataDescriptionLanguage.g:1598:3: ( 'ordinal' )
                    // InternalDataDescriptionLanguage.g:1598:4: 'ordinal'
                    {
                    match(input,23,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getScaleTypeAccess().getOrdinalEnumLiteralDeclaration_1()); 
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:1602:2: ( ( 'cardinal' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1602:2: ( ( 'cardinal' ) )
                    // InternalDataDescriptionLanguage.g:1603:3: ( 'cardinal' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getScaleTypeAccess().getCardinalEnumLiteralDeclaration_2()); 
                    }
                    // InternalDataDescriptionLanguage.g:1604:3: ( 'cardinal' )
                    // InternalDataDescriptionLanguage.g:1604:4: 'cardinal'
                    {
                    match(input,24,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getScaleTypeAccess().getCardinalEnumLiteralDeclaration_2()); 
                    }

                    }


                    }
                    break;
                case 4 :
                    // InternalDataDescriptionLanguage.g:1608:2: ( ( 'quotient' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1608:2: ( ( 'quotient' ) )
                    // InternalDataDescriptionLanguage.g:1609:3: ( 'quotient' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getScaleTypeAccess().getQuotientEnumLiteralDeclaration_3()); 
                    }
                    // InternalDataDescriptionLanguage.g:1610:3: ( 'quotient' )
                    // InternalDataDescriptionLanguage.g:1610:4: 'quotient'
                    {
                    match(input,25,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getScaleTypeAccess().getQuotientEnumLiteralDeclaration_3()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ScaleType__Alternatives"


    // $ANTLR start "rule__ComparisonOperatorRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1618:1: rule__ComparisonOperatorRule__Alternatives : ( ( ( '>' ) ) | ( ( '>=' ) ) | ( ( '=' ) ) | ( ( '!=' ) ) | ( ( '<=' ) ) | ( ( '<' ) ) );
    public final void rule__ComparisonOperatorRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1622:1: ( ( ( '>' ) ) | ( ( '>=' ) ) | ( ( '=' ) ) | ( ( '!=' ) ) | ( ( '<=' ) ) | ( ( '<' ) ) )
            int alt16=6;
            switch ( input.LA(1) ) {
            case 26:
                {
                alt16=1;
                }
                break;
            case 27:
                {
                alt16=2;
                }
                break;
            case 28:
                {
                alt16=3;
                }
                break;
            case 29:
                {
                alt16=4;
                }
                break;
            case 30:
                {
                alt16=5;
                }
                break;
            case 31:
                {
                alt16=6;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 16, 0, input);

                throw nvae;
            }

            switch (alt16) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1623:2: ( ( '>' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1623:2: ( ( '>' ) )
                    // InternalDataDescriptionLanguage.g:1624:3: ( '>' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getComparisonOperatorRuleAccess().getGreaterThanEnumLiteralDeclaration_0()); 
                    }
                    // InternalDataDescriptionLanguage.g:1625:3: ( '>' )
                    // InternalDataDescriptionLanguage.g:1625:4: '>'
                    {
                    match(input,26,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getComparisonOperatorRuleAccess().getGreaterThanEnumLiteralDeclaration_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1629:2: ( ( '>=' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1629:2: ( ( '>=' ) )
                    // InternalDataDescriptionLanguage.g:1630:3: ( '>=' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getComparisonOperatorRuleAccess().getGreaterEqualEnumLiteralDeclaration_1()); 
                    }
                    // InternalDataDescriptionLanguage.g:1631:3: ( '>=' )
                    // InternalDataDescriptionLanguage.g:1631:4: '>='
                    {
                    match(input,27,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getComparisonOperatorRuleAccess().getGreaterEqualEnumLiteralDeclaration_1()); 
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:1635:2: ( ( '=' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1635:2: ( ( '=' ) )
                    // InternalDataDescriptionLanguage.g:1636:3: ( '=' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getComparisonOperatorRuleAccess().getEqualEnumLiteralDeclaration_2()); 
                    }
                    // InternalDataDescriptionLanguage.g:1637:3: ( '=' )
                    // InternalDataDescriptionLanguage.g:1637:4: '='
                    {
                    match(input,28,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getComparisonOperatorRuleAccess().getEqualEnumLiteralDeclaration_2()); 
                    }

                    }


                    }
                    break;
                case 4 :
                    // InternalDataDescriptionLanguage.g:1641:2: ( ( '!=' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1641:2: ( ( '!=' ) )
                    // InternalDataDescriptionLanguage.g:1642:3: ( '!=' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getComparisonOperatorRuleAccess().getUnequalEnumLiteralDeclaration_3()); 
                    }
                    // InternalDataDescriptionLanguage.g:1643:3: ( '!=' )
                    // InternalDataDescriptionLanguage.g:1643:4: '!='
                    {
                    match(input,29,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getComparisonOperatorRuleAccess().getUnequalEnumLiteralDeclaration_3()); 
                    }

                    }


                    }
                    break;
                case 5 :
                    // InternalDataDescriptionLanguage.g:1647:2: ( ( '<=' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1647:2: ( ( '<=' ) )
                    // InternalDataDescriptionLanguage.g:1648:3: ( '<=' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getComparisonOperatorRuleAccess().getLessEqualEnumLiteralDeclaration_4()); 
                    }
                    // InternalDataDescriptionLanguage.g:1649:3: ( '<=' )
                    // InternalDataDescriptionLanguage.g:1649:4: '<='
                    {
                    match(input,30,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getComparisonOperatorRuleAccess().getLessEqualEnumLiteralDeclaration_4()); 
                    }

                    }


                    }
                    break;
                case 6 :
                    // InternalDataDescriptionLanguage.g:1653:2: ( ( '<' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1653:2: ( ( '<' ) )
                    // InternalDataDescriptionLanguage.g:1654:3: ( '<' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getComparisonOperatorRuleAccess().getLessThanEnumLiteralDeclaration_5()); 
                    }
                    // InternalDataDescriptionLanguage.g:1655:3: ( '<' )
                    // InternalDataDescriptionLanguage.g:1655:4: '<'
                    {
                    match(input,31,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getComparisonOperatorRuleAccess().getLessThanEnumLiteralDeclaration_5()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ComparisonOperatorRule__Alternatives"


    // $ANTLR start "rule__AddOrSubtractOperatorRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1663:1: rule__AddOrSubtractOperatorRule__Alternatives : ( ( ( '+' ) ) | ( ( '-' ) ) );
    public final void rule__AddOrSubtractOperatorRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1667:1: ( ( ( '+' ) ) | ( ( '-' ) ) )
            int alt17=2;
            int LA17_0 = input.LA(1);

            if ( (LA17_0==32) ) {
                alt17=1;
            }
            else if ( (LA17_0==33) ) {
                alt17=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 17, 0, input);

                throw nvae;
            }
            switch (alt17) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1668:2: ( ( '+' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1668:2: ( ( '+' ) )
                    // InternalDataDescriptionLanguage.g:1669:3: ( '+' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getAddOrSubtractOperatorRuleAccess().getAddEnumLiteralDeclaration_0()); 
                    }
                    // InternalDataDescriptionLanguage.g:1670:3: ( '+' )
                    // InternalDataDescriptionLanguage.g:1670:4: '+'
                    {
                    match(input,32,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getAddOrSubtractOperatorRuleAccess().getAddEnumLiteralDeclaration_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1674:2: ( ( '-' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1674:2: ( ( '-' ) )
                    // InternalDataDescriptionLanguage.g:1675:3: ( '-' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getAddOrSubtractOperatorRuleAccess().getSubtractEnumLiteralDeclaration_1()); 
                    }
                    // InternalDataDescriptionLanguage.g:1676:3: ( '-' )
                    // InternalDataDescriptionLanguage.g:1676:4: '-'
                    {
                    match(input,33,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getAddOrSubtractOperatorRuleAccess().getSubtractEnumLiteralDeclaration_1()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractOperatorRule__Alternatives"


    // $ANTLR start "rule__MultiplyDivideModuloOperatorRule__Alternatives"
    // InternalDataDescriptionLanguage.g:1684:1: rule__MultiplyDivideModuloOperatorRule__Alternatives : ( ( ( '*' ) ) | ( ( '/' ) ) | ( ( '%' ) ) );
    public final void rule__MultiplyDivideModuloOperatorRule__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1688:1: ( ( ( '*' ) ) | ( ( '/' ) ) | ( ( '%' ) ) )
            int alt18=3;
            switch ( input.LA(1) ) {
            case 34:
                {
                alt18=1;
                }
                break;
            case 35:
                {
                alt18=2;
                }
                break;
            case 36:
                {
                alt18=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 18, 0, input);

                throw nvae;
            }

            switch (alt18) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1689:2: ( ( '*' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1689:2: ( ( '*' ) )
                    // InternalDataDescriptionLanguage.g:1690:3: ( '*' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getMultiplyEnumLiteralDeclaration_0()); 
                    }
                    // InternalDataDescriptionLanguage.g:1691:3: ( '*' )
                    // InternalDataDescriptionLanguage.g:1691:4: '*'
                    {
                    match(input,34,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getMultiplyEnumLiteralDeclaration_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1695:2: ( ( '/' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1695:2: ( ( '/' ) )
                    // InternalDataDescriptionLanguage.g:1696:3: ( '/' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getDivideEnumLiteralDeclaration_1()); 
                    }
                    // InternalDataDescriptionLanguage.g:1697:3: ( '/' )
                    // InternalDataDescriptionLanguage.g:1697:4: '/'
                    {
                    match(input,35,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getDivideEnumLiteralDeclaration_1()); 
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:1701:2: ( ( '%' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1701:2: ( ( '%' ) )
                    // InternalDataDescriptionLanguage.g:1702:3: ( '%' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getModuloEnumLiteralDeclaration_2()); 
                    }
                    // InternalDataDescriptionLanguage.g:1703:3: ( '%' )
                    // InternalDataDescriptionLanguage.g:1703:4: '%'
                    {
                    match(input,36,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getModuloEnumLiteralDeclaration_2()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloOperatorRule__Alternatives"


    // $ANTLR start "rule__EnumScale__Alternatives"
    // InternalDataDescriptionLanguage.g:1711:1: rule__EnumScale__Alternatives : ( ( ( 'nominal' ) ) | ( ( 'ordinal' ) ) );
    public final void rule__EnumScale__Alternatives() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1715:1: ( ( ( 'nominal' ) ) | ( ( 'ordinal' ) ) )
            int alt19=2;
            int LA19_0 = input.LA(1);

            if ( (LA19_0==22) ) {
                alt19=1;
            }
            else if ( (LA19_0==23) ) {
                alt19=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return ;}
                NoViableAltException nvae =
                    new NoViableAltException("", 19, 0, input);

                throw nvae;
            }
            switch (alt19) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1716:2: ( ( 'nominal' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1716:2: ( ( 'nominal' ) )
                    // InternalDataDescriptionLanguage.g:1717:3: ( 'nominal' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getEnumScaleAccess().getNominalEnumLiteralDeclaration_0()); 
                    }
                    // InternalDataDescriptionLanguage.g:1718:3: ( 'nominal' )
                    // InternalDataDescriptionLanguage.g:1718:4: 'nominal'
                    {
                    match(input,22,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getEnumScaleAccess().getNominalEnumLiteralDeclaration_0()); 
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1722:2: ( ( 'ordinal' ) )
                    {
                    // InternalDataDescriptionLanguage.g:1722:2: ( ( 'ordinal' ) )
                    // InternalDataDescriptionLanguage.g:1723:3: ( 'ordinal' )
                    {
                    if ( state.backtracking==0 ) {
                       before(grammarAccess.getEnumScaleAccess().getOrdinalEnumLiteralDeclaration_1()); 
                    }
                    // InternalDataDescriptionLanguage.g:1724:3: ( 'ordinal' )
                    // InternalDataDescriptionLanguage.g:1724:4: 'ordinal'
                    {
                    match(input,23,FOLLOW_2); if (state.failed) return ;

                    }

                    if ( state.backtracking==0 ) {
                       after(grammarAccess.getEnumScaleAccess().getOrdinalEnumLiteralDeclaration_1()); 
                    }

                    }


                    }
                    break;

            }
        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumScale__Alternatives"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__0"
    // InternalDataDescriptionLanguage.g:1732:1: rule__DataDescriptionModelRule__Group__0 : rule__DataDescriptionModelRule__Group__0__Impl rule__DataDescriptionModelRule__Group__1 ;
    public final void rule__DataDescriptionModelRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1736:1: ( rule__DataDescriptionModelRule__Group__0__Impl rule__DataDescriptionModelRule__Group__1 )
            // InternalDataDescriptionLanguage.g:1737:2: rule__DataDescriptionModelRule__Group__0__Impl rule__DataDescriptionModelRule__Group__1
            {
            pushFollow(FOLLOW_3);
            rule__DataDescriptionModelRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__0"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:1744:1: rule__DataDescriptionModelRule__Group__0__Impl : ( ( rule__DataDescriptionModelRule__ImportsAssignment_0 )* ) ;
    public final void rule__DataDescriptionModelRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1748:1: ( ( ( rule__DataDescriptionModelRule__ImportsAssignment_0 )* ) )
            // InternalDataDescriptionLanguage.g:1749:1: ( ( rule__DataDescriptionModelRule__ImportsAssignment_0 )* )
            {
            // InternalDataDescriptionLanguage.g:1749:1: ( ( rule__DataDescriptionModelRule__ImportsAssignment_0 )* )
            // InternalDataDescriptionLanguage.g:1750:2: ( rule__DataDescriptionModelRule__ImportsAssignment_0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getImportsAssignment_0()); 
            }
            // InternalDataDescriptionLanguage.g:1751:2: ( rule__DataDescriptionModelRule__ImportsAssignment_0 )*
            loop20:
            do {
                int alt20=2;
                int LA20_0 = input.LA(1);

                if ( (LA20_0==64) ) {
                    alt20=1;
                }


                switch (alt20) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:1751:3: rule__DataDescriptionModelRule__ImportsAssignment_0
            	    {
            	    pushFollow(FOLLOW_4);
            	    rule__DataDescriptionModelRule__ImportsAssignment_0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop20;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getImportsAssignment_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__0__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__1"
    // InternalDataDescriptionLanguage.g:1759:1: rule__DataDescriptionModelRule__Group__1 : rule__DataDescriptionModelRule__Group__1__Impl rule__DataDescriptionModelRule__Group__2 ;
    public final void rule__DataDescriptionModelRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1763:1: ( rule__DataDescriptionModelRule__Group__1__Impl rule__DataDescriptionModelRule__Group__2 )
            // InternalDataDescriptionLanguage.g:1764:2: rule__DataDescriptionModelRule__Group__1__Impl rule__DataDescriptionModelRule__Group__2
            {
            pushFollow(FOLLOW_5);
            rule__DataDescriptionModelRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__1"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:1771:1: rule__DataDescriptionModelRule__Group__1__Impl : ( 'module' ) ;
    public final void rule__DataDescriptionModelRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1775:1: ( ( 'module' ) )
            // InternalDataDescriptionLanguage.g:1776:1: ( 'module' )
            {
            // InternalDataDescriptionLanguage.g:1776:1: ( 'module' )
            // InternalDataDescriptionLanguage.g:1777:2: 'module'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getModuleKeyword_1()); 
            }
            match(input,37,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getModuleKeyword_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__1__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__2"
    // InternalDataDescriptionLanguage.g:1786:1: rule__DataDescriptionModelRule__Group__2 : rule__DataDescriptionModelRule__Group__2__Impl rule__DataDescriptionModelRule__Group__3 ;
    public final void rule__DataDescriptionModelRule__Group__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1790:1: ( rule__DataDescriptionModelRule__Group__2__Impl rule__DataDescriptionModelRule__Group__3 )
            // InternalDataDescriptionLanguage.g:1791:2: rule__DataDescriptionModelRule__Group__2__Impl rule__DataDescriptionModelRule__Group__3
            {
            pushFollow(FOLLOW_6);
            rule__DataDescriptionModelRule__Group__2__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group__3();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__2"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__2__Impl"
    // InternalDataDescriptionLanguage.g:1798:1: rule__DataDescriptionModelRule__Group__2__Impl : ( ( rule__DataDescriptionModelRule__NameAssignment_2 ) ) ;
    public final void rule__DataDescriptionModelRule__Group__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1802:1: ( ( ( rule__DataDescriptionModelRule__NameAssignment_2 ) ) )
            // InternalDataDescriptionLanguage.g:1803:1: ( ( rule__DataDescriptionModelRule__NameAssignment_2 ) )
            {
            // InternalDataDescriptionLanguage.g:1803:1: ( ( rule__DataDescriptionModelRule__NameAssignment_2 ) )
            // InternalDataDescriptionLanguage.g:1804:2: ( rule__DataDescriptionModelRule__NameAssignment_2 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getNameAssignment_2()); 
            }
            // InternalDataDescriptionLanguage.g:1805:2: ( rule__DataDescriptionModelRule__NameAssignment_2 )
            // InternalDataDescriptionLanguage.g:1805:3: rule__DataDescriptionModelRule__NameAssignment_2
            {
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__NameAssignment_2();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getNameAssignment_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__2__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__3"
    // InternalDataDescriptionLanguage.g:1813:1: rule__DataDescriptionModelRule__Group__3 : rule__DataDescriptionModelRule__Group__3__Impl rule__DataDescriptionModelRule__Group__4 ;
    public final void rule__DataDescriptionModelRule__Group__3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1817:1: ( rule__DataDescriptionModelRule__Group__3__Impl rule__DataDescriptionModelRule__Group__4 )
            // InternalDataDescriptionLanguage.g:1818:2: rule__DataDescriptionModelRule__Group__3__Impl rule__DataDescriptionModelRule__Group__4
            {
            pushFollow(FOLLOW_7);
            rule__DataDescriptionModelRule__Group__3__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group__4();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__3"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__3__Impl"
    // InternalDataDescriptionLanguage.g:1825:1: rule__DataDescriptionModelRule__Group__3__Impl : ( '{' ) ;
    public final void rule__DataDescriptionModelRule__Group__3__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1829:1: ( ( '{' ) )
            // InternalDataDescriptionLanguage.g:1830:1: ( '{' )
            {
            // InternalDataDescriptionLanguage.g:1830:1: ( '{' )
            // InternalDataDescriptionLanguage.g:1831:2: '{'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getLeftCurlyBracketKeyword_3()); 
            }
            match(input,38,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getLeftCurlyBracketKeyword_3()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__3__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__4"
    // InternalDataDescriptionLanguage.g:1840:1: rule__DataDescriptionModelRule__Group__4 : rule__DataDescriptionModelRule__Group__4__Impl rule__DataDescriptionModelRule__Group__5 ;
    public final void rule__DataDescriptionModelRule__Group__4() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1844:1: ( rule__DataDescriptionModelRule__Group__4__Impl rule__DataDescriptionModelRule__Group__5 )
            // InternalDataDescriptionLanguage.g:1845:2: rule__DataDescriptionModelRule__Group__4__Impl rule__DataDescriptionModelRule__Group__5
            {
            pushFollow(FOLLOW_7);
            rule__DataDescriptionModelRule__Group__4__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group__5();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__4"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__4__Impl"
    // InternalDataDescriptionLanguage.g:1852:1: rule__DataDescriptionModelRule__Group__4__Impl : ( ( rule__DataDescriptionModelRule__Group_4__0 )? ) ;
    public final void rule__DataDescriptionModelRule__Group__4__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1856:1: ( ( ( rule__DataDescriptionModelRule__Group_4__0 )? ) )
            // InternalDataDescriptionLanguage.g:1857:1: ( ( rule__DataDescriptionModelRule__Group_4__0 )? )
            {
            // InternalDataDescriptionLanguage.g:1857:1: ( ( rule__DataDescriptionModelRule__Group_4__0 )? )
            // InternalDataDescriptionLanguage.g:1858:2: ( rule__DataDescriptionModelRule__Group_4__0 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getGroup_4()); 
            }
            // InternalDataDescriptionLanguage.g:1859:2: ( rule__DataDescriptionModelRule__Group_4__0 )?
            int alt21=2;
            int LA21_0 = input.LA(1);

            if ( (LA21_0==40) ) {
                alt21=1;
            }
            switch (alt21) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1859:3: rule__DataDescriptionModelRule__Group_4__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__DataDescriptionModelRule__Group_4__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getGroup_4()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__4__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__5"
    // InternalDataDescriptionLanguage.g:1867:1: rule__DataDescriptionModelRule__Group__5 : rule__DataDescriptionModelRule__Group__5__Impl rule__DataDescriptionModelRule__Group__6 ;
    public final void rule__DataDescriptionModelRule__Group__5() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1871:1: ( rule__DataDescriptionModelRule__Group__5__Impl rule__DataDescriptionModelRule__Group__6 )
            // InternalDataDescriptionLanguage.g:1872:2: rule__DataDescriptionModelRule__Group__5__Impl rule__DataDescriptionModelRule__Group__6
            {
            pushFollow(FOLLOW_7);
            rule__DataDescriptionModelRule__Group__5__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group__6();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__5"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__5__Impl"
    // InternalDataDescriptionLanguage.g:1879:1: rule__DataDescriptionModelRule__Group__5__Impl : ( ( rule__DataDescriptionModelRule__Group_5__0 )? ) ;
    public final void rule__DataDescriptionModelRule__Group__5__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1883:1: ( ( ( rule__DataDescriptionModelRule__Group_5__0 )? ) )
            // InternalDataDescriptionLanguage.g:1884:1: ( ( rule__DataDescriptionModelRule__Group_5__0 )? )
            {
            // InternalDataDescriptionLanguage.g:1884:1: ( ( rule__DataDescriptionModelRule__Group_5__0 )? )
            // InternalDataDescriptionLanguage.g:1885:2: ( rule__DataDescriptionModelRule__Group_5__0 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getGroup_5()); 
            }
            // InternalDataDescriptionLanguage.g:1886:2: ( rule__DataDescriptionModelRule__Group_5__0 )?
            int alt22=2;
            int LA22_0 = input.LA(1);

            if ( (LA22_0==42) ) {
                alt22=1;
            }
            switch (alt22) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1886:3: rule__DataDescriptionModelRule__Group_5__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__DataDescriptionModelRule__Group_5__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getGroup_5()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__5__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__6"
    // InternalDataDescriptionLanguage.g:1894:1: rule__DataDescriptionModelRule__Group__6 : rule__DataDescriptionModelRule__Group__6__Impl rule__DataDescriptionModelRule__Group__7 ;
    public final void rule__DataDescriptionModelRule__Group__6() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1898:1: ( rule__DataDescriptionModelRule__Group__6__Impl rule__DataDescriptionModelRule__Group__7 )
            // InternalDataDescriptionLanguage.g:1899:2: rule__DataDescriptionModelRule__Group__6__Impl rule__DataDescriptionModelRule__Group__7
            {
            pushFollow(FOLLOW_7);
            rule__DataDescriptionModelRule__Group__6__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group__7();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__6"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__6__Impl"
    // InternalDataDescriptionLanguage.g:1906:1: rule__DataDescriptionModelRule__Group__6__Impl : ( ( rule__DataDescriptionModelRule__Group_6__0 )? ) ;
    public final void rule__DataDescriptionModelRule__Group__6__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1910:1: ( ( ( rule__DataDescriptionModelRule__Group_6__0 )? ) )
            // InternalDataDescriptionLanguage.g:1911:1: ( ( rule__DataDescriptionModelRule__Group_6__0 )? )
            {
            // InternalDataDescriptionLanguage.g:1911:1: ( ( rule__DataDescriptionModelRule__Group_6__0 )? )
            // InternalDataDescriptionLanguage.g:1912:2: ( rule__DataDescriptionModelRule__Group_6__0 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getGroup_6()); 
            }
            // InternalDataDescriptionLanguage.g:1913:2: ( rule__DataDescriptionModelRule__Group_6__0 )?
            int alt23=2;
            int LA23_0 = input.LA(1);

            if ( (LA23_0==43) ) {
                alt23=1;
            }
            switch (alt23) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1913:3: rule__DataDescriptionModelRule__Group_6__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__DataDescriptionModelRule__Group_6__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getGroup_6()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__6__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__7"
    // InternalDataDescriptionLanguage.g:1921:1: rule__DataDescriptionModelRule__Group__7 : rule__DataDescriptionModelRule__Group__7__Impl ;
    public final void rule__DataDescriptionModelRule__Group__7() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1925:1: ( rule__DataDescriptionModelRule__Group__7__Impl )
            // InternalDataDescriptionLanguage.g:1926:2: rule__DataDescriptionModelRule__Group__7__Impl
            {
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group__7__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__7"


    // $ANTLR start "rule__DataDescriptionModelRule__Group__7__Impl"
    // InternalDataDescriptionLanguage.g:1932:1: rule__DataDescriptionModelRule__Group__7__Impl : ( '}' ) ;
    public final void rule__DataDescriptionModelRule__Group__7__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1936:1: ( ( '}' ) )
            // InternalDataDescriptionLanguage.g:1937:1: ( '}' )
            {
            // InternalDataDescriptionLanguage.g:1937:1: ( '}' )
            // InternalDataDescriptionLanguage.g:1938:2: '}'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getRightCurlyBracketKeyword_7()); 
            }
            match(input,39,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getRightCurlyBracketKeyword_7()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group__7__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_4__0"
    // InternalDataDescriptionLanguage.g:1948:1: rule__DataDescriptionModelRule__Group_4__0 : rule__DataDescriptionModelRule__Group_4__0__Impl rule__DataDescriptionModelRule__Group_4__1 ;
    public final void rule__DataDescriptionModelRule__Group_4__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1952:1: ( rule__DataDescriptionModelRule__Group_4__0__Impl rule__DataDescriptionModelRule__Group_4__1 )
            // InternalDataDescriptionLanguage.g:1953:2: rule__DataDescriptionModelRule__Group_4__0__Impl rule__DataDescriptionModelRule__Group_4__1
            {
            pushFollow(FOLLOW_8);
            rule__DataDescriptionModelRule__Group_4__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group_4__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_4__0"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_4__0__Impl"
    // InternalDataDescriptionLanguage.g:1960:1: rule__DataDescriptionModelRule__Group_4__0__Impl : ( 'types' ) ;
    public final void rule__DataDescriptionModelRule__Group_4__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1964:1: ( ( 'types' ) )
            // InternalDataDescriptionLanguage.g:1965:1: ( 'types' )
            {
            // InternalDataDescriptionLanguage.g:1965:1: ( 'types' )
            // InternalDataDescriptionLanguage.g:1966:2: 'types'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getTypesKeyword_4_0()); 
            }
            match(input,40,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getTypesKeyword_4_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_4__0__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_4__1"
    // InternalDataDescriptionLanguage.g:1975:1: rule__DataDescriptionModelRule__Group_4__1 : rule__DataDescriptionModelRule__Group_4__1__Impl rule__DataDescriptionModelRule__Group_4__2 ;
    public final void rule__DataDescriptionModelRule__Group_4__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1979:1: ( rule__DataDescriptionModelRule__Group_4__1__Impl rule__DataDescriptionModelRule__Group_4__2 )
            // InternalDataDescriptionLanguage.g:1980:2: rule__DataDescriptionModelRule__Group_4__1__Impl rule__DataDescriptionModelRule__Group_4__2
            {
            pushFollow(FOLLOW_9);
            rule__DataDescriptionModelRule__Group_4__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group_4__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_4__1"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_4__1__Impl"
    // InternalDataDescriptionLanguage.g:1987:1: rule__DataDescriptionModelRule__Group_4__1__Impl : ( ':' ) ;
    public final void rule__DataDescriptionModelRule__Group_4__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:1991:1: ( ( ':' ) )
            // InternalDataDescriptionLanguage.g:1992:1: ( ':' )
            {
            // InternalDataDescriptionLanguage.g:1992:1: ( ':' )
            // InternalDataDescriptionLanguage.g:1993:2: ':'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getColonKeyword_4_1()); 
            }
            match(input,41,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getColonKeyword_4_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_4__1__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_4__2"
    // InternalDataDescriptionLanguage.g:2002:1: rule__DataDescriptionModelRule__Group_4__2 : rule__DataDescriptionModelRule__Group_4__2__Impl ;
    public final void rule__DataDescriptionModelRule__Group_4__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2006:1: ( rule__DataDescriptionModelRule__Group_4__2__Impl )
            // InternalDataDescriptionLanguage.g:2007:2: rule__DataDescriptionModelRule__Group_4__2__Impl
            {
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group_4__2__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_4__2"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_4__2__Impl"
    // InternalDataDescriptionLanguage.g:2013:1: rule__DataDescriptionModelRule__Group_4__2__Impl : ( ( rule__DataDescriptionModelRule__TypesAssignment_4_2 )* ) ;
    public final void rule__DataDescriptionModelRule__Group_4__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2017:1: ( ( ( rule__DataDescriptionModelRule__TypesAssignment_4_2 )* ) )
            // InternalDataDescriptionLanguage.g:2018:1: ( ( rule__DataDescriptionModelRule__TypesAssignment_4_2 )* )
            {
            // InternalDataDescriptionLanguage.g:2018:1: ( ( rule__DataDescriptionModelRule__TypesAssignment_4_2 )* )
            // InternalDataDescriptionLanguage.g:2019:2: ( rule__DataDescriptionModelRule__TypesAssignment_4_2 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getTypesAssignment_4_2()); 
            }
            // InternalDataDescriptionLanguage.g:2020:2: ( rule__DataDescriptionModelRule__TypesAssignment_4_2 )*
            loop24:
            do {
                int alt24=2;
                int LA24_0 = input.LA(1);

                if ( ((LA24_0>=22 && LA24_0<=25)||LA24_0==63) ) {
                    alt24=1;
                }


                switch (alt24) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:2020:3: rule__DataDescriptionModelRule__TypesAssignment_4_2
            	    {
            	    pushFollow(FOLLOW_10);
            	    rule__DataDescriptionModelRule__TypesAssignment_4_2();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop24;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getTypesAssignment_4_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_4__2__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_5__0"
    // InternalDataDescriptionLanguage.g:2029:1: rule__DataDescriptionModelRule__Group_5__0 : rule__DataDescriptionModelRule__Group_5__0__Impl rule__DataDescriptionModelRule__Group_5__1 ;
    public final void rule__DataDescriptionModelRule__Group_5__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2033:1: ( rule__DataDescriptionModelRule__Group_5__0__Impl rule__DataDescriptionModelRule__Group_5__1 )
            // InternalDataDescriptionLanguage.g:2034:2: rule__DataDescriptionModelRule__Group_5__0__Impl rule__DataDescriptionModelRule__Group_5__1
            {
            pushFollow(FOLLOW_8);
            rule__DataDescriptionModelRule__Group_5__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group_5__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_5__0"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_5__0__Impl"
    // InternalDataDescriptionLanguage.g:2041:1: rule__DataDescriptionModelRule__Group_5__0__Impl : ( 'data' ) ;
    public final void rule__DataDescriptionModelRule__Group_5__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2045:1: ( ( 'data' ) )
            // InternalDataDescriptionLanguage.g:2046:1: ( 'data' )
            {
            // InternalDataDescriptionLanguage.g:2046:1: ( 'data' )
            // InternalDataDescriptionLanguage.g:2047:2: 'data'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getDataKeyword_5_0()); 
            }
            match(input,42,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getDataKeyword_5_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_5__0__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_5__1"
    // InternalDataDescriptionLanguage.g:2056:1: rule__DataDescriptionModelRule__Group_5__1 : rule__DataDescriptionModelRule__Group_5__1__Impl rule__DataDescriptionModelRule__Group_5__2 ;
    public final void rule__DataDescriptionModelRule__Group_5__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2060:1: ( rule__DataDescriptionModelRule__Group_5__1__Impl rule__DataDescriptionModelRule__Group_5__2 )
            // InternalDataDescriptionLanguage.g:2061:2: rule__DataDescriptionModelRule__Group_5__1__Impl rule__DataDescriptionModelRule__Group_5__2
            {
            pushFollow(FOLLOW_11);
            rule__DataDescriptionModelRule__Group_5__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group_5__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_5__1"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_5__1__Impl"
    // InternalDataDescriptionLanguage.g:2068:1: rule__DataDescriptionModelRule__Group_5__1__Impl : ( ':' ) ;
    public final void rule__DataDescriptionModelRule__Group_5__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2072:1: ( ( ':' ) )
            // InternalDataDescriptionLanguage.g:2073:1: ( ':' )
            {
            // InternalDataDescriptionLanguage.g:2073:1: ( ':' )
            // InternalDataDescriptionLanguage.g:2074:2: ':'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getColonKeyword_5_1()); 
            }
            match(input,41,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getColonKeyword_5_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_5__1__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_5__2"
    // InternalDataDescriptionLanguage.g:2083:1: rule__DataDescriptionModelRule__Group_5__2 : rule__DataDescriptionModelRule__Group_5__2__Impl ;
    public final void rule__DataDescriptionModelRule__Group_5__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2087:1: ( rule__DataDescriptionModelRule__Group_5__2__Impl )
            // InternalDataDescriptionLanguage.g:2088:2: rule__DataDescriptionModelRule__Group_5__2__Impl
            {
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group_5__2__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_5__2"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_5__2__Impl"
    // InternalDataDescriptionLanguage.g:2094:1: rule__DataDescriptionModelRule__Group_5__2__Impl : ( ( rule__DataDescriptionModelRule__DescriptionsAssignment_5_2 )* ) ;
    public final void rule__DataDescriptionModelRule__Group_5__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2098:1: ( ( ( rule__DataDescriptionModelRule__DescriptionsAssignment_5_2 )* ) )
            // InternalDataDescriptionLanguage.g:2099:1: ( ( rule__DataDescriptionModelRule__DescriptionsAssignment_5_2 )* )
            {
            // InternalDataDescriptionLanguage.g:2099:1: ( ( rule__DataDescriptionModelRule__DescriptionsAssignment_5_2 )* )
            // InternalDataDescriptionLanguage.g:2100:2: ( rule__DataDescriptionModelRule__DescriptionsAssignment_5_2 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getDescriptionsAssignment_5_2()); 
            }
            // InternalDataDescriptionLanguage.g:2101:2: ( rule__DataDescriptionModelRule__DescriptionsAssignment_5_2 )*
            loop25:
            do {
                int alt25=2;
                int LA25_0 = input.LA(1);

                if ( ((LA25_0>=18 && LA25_0<=25)||LA25_0==42||LA25_0==63) ) {
                    alt25=1;
                }


                switch (alt25) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:2101:3: rule__DataDescriptionModelRule__DescriptionsAssignment_5_2
            	    {
            	    pushFollow(FOLLOW_12);
            	    rule__DataDescriptionModelRule__DescriptionsAssignment_5_2();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop25;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getDescriptionsAssignment_5_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_5__2__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_6__0"
    // InternalDataDescriptionLanguage.g:2110:1: rule__DataDescriptionModelRule__Group_6__0 : rule__DataDescriptionModelRule__Group_6__0__Impl rule__DataDescriptionModelRule__Group_6__1 ;
    public final void rule__DataDescriptionModelRule__Group_6__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2114:1: ( rule__DataDescriptionModelRule__Group_6__0__Impl rule__DataDescriptionModelRule__Group_6__1 )
            // InternalDataDescriptionLanguage.g:2115:2: rule__DataDescriptionModelRule__Group_6__0__Impl rule__DataDescriptionModelRule__Group_6__1
            {
            pushFollow(FOLLOW_8);
            rule__DataDescriptionModelRule__Group_6__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group_6__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_6__0"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_6__0__Impl"
    // InternalDataDescriptionLanguage.g:2122:1: rule__DataDescriptionModelRule__Group_6__0__Impl : ( 'constraints' ) ;
    public final void rule__DataDescriptionModelRule__Group_6__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2126:1: ( ( 'constraints' ) )
            // InternalDataDescriptionLanguage.g:2127:1: ( 'constraints' )
            {
            // InternalDataDescriptionLanguage.g:2127:1: ( 'constraints' )
            // InternalDataDescriptionLanguage.g:2128:2: 'constraints'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getConstraintsKeyword_6_0()); 
            }
            match(input,43,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getConstraintsKeyword_6_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_6__0__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_6__1"
    // InternalDataDescriptionLanguage.g:2137:1: rule__DataDescriptionModelRule__Group_6__1 : rule__DataDescriptionModelRule__Group_6__1__Impl rule__DataDescriptionModelRule__Group_6__2 ;
    public final void rule__DataDescriptionModelRule__Group_6__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2141:1: ( rule__DataDescriptionModelRule__Group_6__1__Impl rule__DataDescriptionModelRule__Group_6__2 )
            // InternalDataDescriptionLanguage.g:2142:2: rule__DataDescriptionModelRule__Group_6__1__Impl rule__DataDescriptionModelRule__Group_6__2
            {
            pushFollow(FOLLOW_5);
            rule__DataDescriptionModelRule__Group_6__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group_6__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_6__1"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_6__1__Impl"
    // InternalDataDescriptionLanguage.g:2149:1: rule__DataDescriptionModelRule__Group_6__1__Impl : ( ':' ) ;
    public final void rule__DataDescriptionModelRule__Group_6__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2153:1: ( ( ':' ) )
            // InternalDataDescriptionLanguage.g:2154:1: ( ':' )
            {
            // InternalDataDescriptionLanguage.g:2154:1: ( ':' )
            // InternalDataDescriptionLanguage.g:2155:2: ':'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getColonKeyword_6_1()); 
            }
            match(input,41,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getColonKeyword_6_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_6__1__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_6__2"
    // InternalDataDescriptionLanguage.g:2164:1: rule__DataDescriptionModelRule__Group_6__2 : rule__DataDescriptionModelRule__Group_6__2__Impl ;
    public final void rule__DataDescriptionModelRule__Group_6__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2168:1: ( rule__DataDescriptionModelRule__Group_6__2__Impl )
            // InternalDataDescriptionLanguage.g:2169:2: rule__DataDescriptionModelRule__Group_6__2__Impl
            {
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group_6__2__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_6__2"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_6__2__Impl"
    // InternalDataDescriptionLanguage.g:2175:1: rule__DataDescriptionModelRule__Group_6__2__Impl : ( ( rule__DataDescriptionModelRule__Group_6_2__0 )* ) ;
    public final void rule__DataDescriptionModelRule__Group_6__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2179:1: ( ( ( rule__DataDescriptionModelRule__Group_6_2__0 )* ) )
            // InternalDataDescriptionLanguage.g:2180:1: ( ( rule__DataDescriptionModelRule__Group_6_2__0 )* )
            {
            // InternalDataDescriptionLanguage.g:2180:1: ( ( rule__DataDescriptionModelRule__Group_6_2__0 )* )
            // InternalDataDescriptionLanguage.g:2181:2: ( rule__DataDescriptionModelRule__Group_6_2__0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getGroup_6_2()); 
            }
            // InternalDataDescriptionLanguage.g:2182:2: ( rule__DataDescriptionModelRule__Group_6_2__0 )*
            loop26:
            do {
                int alt26=2;
                int LA26_0 = input.LA(1);

                if ( ((LA26_0>=RULE_ID && LA26_0<=RULE_QUOTED_ID)) ) {
                    alt26=1;
                }


                switch (alt26) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:2182:3: rule__DataDescriptionModelRule__Group_6_2__0
            	    {
            	    pushFollow(FOLLOW_13);
            	    rule__DataDescriptionModelRule__Group_6_2__0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop26;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getGroup_6_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_6__2__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_6_2__0"
    // InternalDataDescriptionLanguage.g:2191:1: rule__DataDescriptionModelRule__Group_6_2__0 : rule__DataDescriptionModelRule__Group_6_2__0__Impl rule__DataDescriptionModelRule__Group_6_2__1 ;
    public final void rule__DataDescriptionModelRule__Group_6_2__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2195:1: ( rule__DataDescriptionModelRule__Group_6_2__0__Impl rule__DataDescriptionModelRule__Group_6_2__1 )
            // InternalDataDescriptionLanguage.g:2196:2: rule__DataDescriptionModelRule__Group_6_2__0__Impl rule__DataDescriptionModelRule__Group_6_2__1
            {
            pushFollow(FOLLOW_14);
            rule__DataDescriptionModelRule__Group_6_2__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group_6_2__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_6_2__0"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_6_2__0__Impl"
    // InternalDataDescriptionLanguage.g:2203:1: rule__DataDescriptionModelRule__Group_6_2__0__Impl : ( ( rule__DataDescriptionModelRule__ConstraintsAssignment_6_2_0 ) ) ;
    public final void rule__DataDescriptionModelRule__Group_6_2__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2207:1: ( ( ( rule__DataDescriptionModelRule__ConstraintsAssignment_6_2_0 ) ) )
            // InternalDataDescriptionLanguage.g:2208:1: ( ( rule__DataDescriptionModelRule__ConstraintsAssignment_6_2_0 ) )
            {
            // InternalDataDescriptionLanguage.g:2208:1: ( ( rule__DataDescriptionModelRule__ConstraintsAssignment_6_2_0 ) )
            // InternalDataDescriptionLanguage.g:2209:2: ( rule__DataDescriptionModelRule__ConstraintsAssignment_6_2_0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getConstraintsAssignment_6_2_0()); 
            }
            // InternalDataDescriptionLanguage.g:2210:2: ( rule__DataDescriptionModelRule__ConstraintsAssignment_6_2_0 )
            // InternalDataDescriptionLanguage.g:2210:3: rule__DataDescriptionModelRule__ConstraintsAssignment_6_2_0
            {
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__ConstraintsAssignment_6_2_0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getConstraintsAssignment_6_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_6_2__0__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_6_2__1"
    // InternalDataDescriptionLanguage.g:2218:1: rule__DataDescriptionModelRule__Group_6_2__1 : rule__DataDescriptionModelRule__Group_6_2__1__Impl ;
    public final void rule__DataDescriptionModelRule__Group_6_2__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2222:1: ( rule__DataDescriptionModelRule__Group_6_2__1__Impl )
            // InternalDataDescriptionLanguage.g:2223:2: rule__DataDescriptionModelRule__Group_6_2__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__DataDescriptionModelRule__Group_6_2__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_6_2__1"


    // $ANTLR start "rule__DataDescriptionModelRule__Group_6_2__1__Impl"
    // InternalDataDescriptionLanguage.g:2229:1: rule__DataDescriptionModelRule__Group_6_2__1__Impl : ( ';' ) ;
    public final void rule__DataDescriptionModelRule__Group_6_2__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2233:1: ( ( ';' ) )
            // InternalDataDescriptionLanguage.g:2234:1: ( ';' )
            {
            // InternalDataDescriptionLanguage.g:2234:1: ( ';' )
            // InternalDataDescriptionLanguage.g:2235:2: ';'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getSemicolonKeyword_6_2_1()); 
            }
            match(input,44,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getSemicolonKeyword_6_2_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__Group_6_2__1__Impl"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__Group__0"
    // InternalDataDescriptionLanguage.g:2245:1: rule__BaseDataTypeTypeDefinitionRule__Group__0 : rule__BaseDataTypeTypeDefinitionRule__Group__0__Impl rule__BaseDataTypeTypeDefinitionRule__Group__1 ;
    public final void rule__BaseDataTypeTypeDefinitionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2249:1: ( rule__BaseDataTypeTypeDefinitionRule__Group__0__Impl rule__BaseDataTypeTypeDefinitionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:2250:2: rule__BaseDataTypeTypeDefinitionRule__Group__0__Impl rule__BaseDataTypeTypeDefinitionRule__Group__1
            {
            pushFollow(FOLLOW_9);
            rule__BaseDataTypeTypeDefinitionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__BaseDataTypeTypeDefinitionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__Group__0"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:2257:1: rule__BaseDataTypeTypeDefinitionRule__Group__0__Impl : ( ( rule__BaseDataTypeTypeDefinitionRule__ConstraintsAssignment_0 )* ) ;
    public final void rule__BaseDataTypeTypeDefinitionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2261:1: ( ( ( rule__BaseDataTypeTypeDefinitionRule__ConstraintsAssignment_0 )* ) )
            // InternalDataDescriptionLanguage.g:2262:1: ( ( rule__BaseDataTypeTypeDefinitionRule__ConstraintsAssignment_0 )* )
            {
            // InternalDataDescriptionLanguage.g:2262:1: ( ( rule__BaseDataTypeTypeDefinitionRule__ConstraintsAssignment_0 )* )
            // InternalDataDescriptionLanguage.g:2263:2: ( rule__BaseDataTypeTypeDefinitionRule__ConstraintsAssignment_0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getConstraintsAssignment_0()); 
            }
            // InternalDataDescriptionLanguage.g:2264:2: ( rule__BaseDataTypeTypeDefinitionRule__ConstraintsAssignment_0 )*
            loop27:
            do {
                int alt27=2;
                int LA27_0 = input.LA(1);

                if ( (LA27_0==63) ) {
                    alt27=1;
                }


                switch (alt27) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:2264:3: rule__BaseDataTypeTypeDefinitionRule__ConstraintsAssignment_0
            	    {
            	    pushFollow(FOLLOW_15);
            	    rule__BaseDataTypeTypeDefinitionRule__ConstraintsAssignment_0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop27;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getConstraintsAssignment_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__Group__0__Impl"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__Group__1"
    // InternalDataDescriptionLanguage.g:2272:1: rule__BaseDataTypeTypeDefinitionRule__Group__1 : rule__BaseDataTypeTypeDefinitionRule__Group__1__Impl rule__BaseDataTypeTypeDefinitionRule__Group__2 ;
    public final void rule__BaseDataTypeTypeDefinitionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2276:1: ( rule__BaseDataTypeTypeDefinitionRule__Group__1__Impl rule__BaseDataTypeTypeDefinitionRule__Group__2 )
            // InternalDataDescriptionLanguage.g:2277:2: rule__BaseDataTypeTypeDefinitionRule__Group__1__Impl rule__BaseDataTypeTypeDefinitionRule__Group__2
            {
            pushFollow(FOLLOW_16);
            rule__BaseDataTypeTypeDefinitionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__BaseDataTypeTypeDefinitionRule__Group__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__Group__1"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:2284:1: rule__BaseDataTypeTypeDefinitionRule__Group__1__Impl : ( ( rule__BaseDataTypeTypeDefinitionRule__ScaleAssignment_1 ) ) ;
    public final void rule__BaseDataTypeTypeDefinitionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2288:1: ( ( ( rule__BaseDataTypeTypeDefinitionRule__ScaleAssignment_1 ) ) )
            // InternalDataDescriptionLanguage.g:2289:1: ( ( rule__BaseDataTypeTypeDefinitionRule__ScaleAssignment_1 ) )
            {
            // InternalDataDescriptionLanguage.g:2289:1: ( ( rule__BaseDataTypeTypeDefinitionRule__ScaleAssignment_1 ) )
            // InternalDataDescriptionLanguage.g:2290:2: ( rule__BaseDataTypeTypeDefinitionRule__ScaleAssignment_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getScaleAssignment_1()); 
            }
            // InternalDataDescriptionLanguage.g:2291:2: ( rule__BaseDataTypeTypeDefinitionRule__ScaleAssignment_1 )
            // InternalDataDescriptionLanguage.g:2291:3: rule__BaseDataTypeTypeDefinitionRule__ScaleAssignment_1
            {
            pushFollow(FOLLOW_2);
            rule__BaseDataTypeTypeDefinitionRule__ScaleAssignment_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getScaleAssignment_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__Group__1__Impl"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__Group__2"
    // InternalDataDescriptionLanguage.g:2299:1: rule__BaseDataTypeTypeDefinitionRule__Group__2 : rule__BaseDataTypeTypeDefinitionRule__Group__2__Impl rule__BaseDataTypeTypeDefinitionRule__Group__3 ;
    public final void rule__BaseDataTypeTypeDefinitionRule__Group__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2303:1: ( rule__BaseDataTypeTypeDefinitionRule__Group__2__Impl rule__BaseDataTypeTypeDefinitionRule__Group__3 )
            // InternalDataDescriptionLanguage.g:2304:2: rule__BaseDataTypeTypeDefinitionRule__Group__2__Impl rule__BaseDataTypeTypeDefinitionRule__Group__3
            {
            pushFollow(FOLLOW_5);
            rule__BaseDataTypeTypeDefinitionRule__Group__2__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__BaseDataTypeTypeDefinitionRule__Group__3();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__Group__2"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__Group__2__Impl"
    // InternalDataDescriptionLanguage.g:2311:1: rule__BaseDataTypeTypeDefinitionRule__Group__2__Impl : ( 'type' ) ;
    public final void rule__BaseDataTypeTypeDefinitionRule__Group__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2315:1: ( ( 'type' ) )
            // InternalDataDescriptionLanguage.g:2316:1: ( 'type' )
            {
            // InternalDataDescriptionLanguage.g:2316:1: ( 'type' )
            // InternalDataDescriptionLanguage.g:2317:2: 'type'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getTypeKeyword_2()); 
            }
            match(input,45,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getTypeKeyword_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__Group__2__Impl"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__Group__3"
    // InternalDataDescriptionLanguage.g:2326:1: rule__BaseDataTypeTypeDefinitionRule__Group__3 : rule__BaseDataTypeTypeDefinitionRule__Group__3__Impl rule__BaseDataTypeTypeDefinitionRule__Group__4 ;
    public final void rule__BaseDataTypeTypeDefinitionRule__Group__3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2330:1: ( rule__BaseDataTypeTypeDefinitionRule__Group__3__Impl rule__BaseDataTypeTypeDefinitionRule__Group__4 )
            // InternalDataDescriptionLanguage.g:2331:2: rule__BaseDataTypeTypeDefinitionRule__Group__3__Impl rule__BaseDataTypeTypeDefinitionRule__Group__4
            {
            pushFollow(FOLLOW_14);
            rule__BaseDataTypeTypeDefinitionRule__Group__3__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__BaseDataTypeTypeDefinitionRule__Group__4();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__Group__3"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__Group__3__Impl"
    // InternalDataDescriptionLanguage.g:2338:1: rule__BaseDataTypeTypeDefinitionRule__Group__3__Impl : ( ( rule__BaseDataTypeTypeDefinitionRule__NameAssignment_3 ) ) ;
    public final void rule__BaseDataTypeTypeDefinitionRule__Group__3__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2342:1: ( ( ( rule__BaseDataTypeTypeDefinitionRule__NameAssignment_3 ) ) )
            // InternalDataDescriptionLanguage.g:2343:1: ( ( rule__BaseDataTypeTypeDefinitionRule__NameAssignment_3 ) )
            {
            // InternalDataDescriptionLanguage.g:2343:1: ( ( rule__BaseDataTypeTypeDefinitionRule__NameAssignment_3 ) )
            // InternalDataDescriptionLanguage.g:2344:2: ( rule__BaseDataTypeTypeDefinitionRule__NameAssignment_3 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getNameAssignment_3()); 
            }
            // InternalDataDescriptionLanguage.g:2345:2: ( rule__BaseDataTypeTypeDefinitionRule__NameAssignment_3 )
            // InternalDataDescriptionLanguage.g:2345:3: rule__BaseDataTypeTypeDefinitionRule__NameAssignment_3
            {
            pushFollow(FOLLOW_2);
            rule__BaseDataTypeTypeDefinitionRule__NameAssignment_3();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getNameAssignment_3()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__Group__3__Impl"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__Group__4"
    // InternalDataDescriptionLanguage.g:2353:1: rule__BaseDataTypeTypeDefinitionRule__Group__4 : rule__BaseDataTypeTypeDefinitionRule__Group__4__Impl ;
    public final void rule__BaseDataTypeTypeDefinitionRule__Group__4() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2357:1: ( rule__BaseDataTypeTypeDefinitionRule__Group__4__Impl )
            // InternalDataDescriptionLanguage.g:2358:2: rule__BaseDataTypeTypeDefinitionRule__Group__4__Impl
            {
            pushFollow(FOLLOW_2);
            rule__BaseDataTypeTypeDefinitionRule__Group__4__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__Group__4"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__Group__4__Impl"
    // InternalDataDescriptionLanguage.g:2364:1: rule__BaseDataTypeTypeDefinitionRule__Group__4__Impl : ( ';' ) ;
    public final void rule__BaseDataTypeTypeDefinitionRule__Group__4__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2368:1: ( ( ';' ) )
            // InternalDataDescriptionLanguage.g:2369:1: ( ';' )
            {
            // InternalDataDescriptionLanguage.g:2369:1: ( ';' )
            // InternalDataDescriptionLanguage.g:2370:2: ';'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getSemicolonKeyword_4()); 
            }
            match(input,44,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getSemicolonKeyword_4()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__Group__4__Impl"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__0"
    // InternalDataDescriptionLanguage.g:2380:1: rule__TypedBaseDataDescriptionRule__Group__0 : rule__TypedBaseDataDescriptionRule__Group__0__Impl rule__TypedBaseDataDescriptionRule__Group__1 ;
    public final void rule__TypedBaseDataDescriptionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2384:1: ( rule__TypedBaseDataDescriptionRule__Group__0__Impl rule__TypedBaseDataDescriptionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:2385:2: rule__TypedBaseDataDescriptionRule__Group__0__Impl rule__TypedBaseDataDescriptionRule__Group__1
            {
            pushFollow(FOLLOW_17);
            rule__TypedBaseDataDescriptionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__0"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:2392:1: rule__TypedBaseDataDescriptionRule__Group__0__Impl : ( ( rule__TypedBaseDataDescriptionRule__ConstraintsAssignment_0 )* ) ;
    public final void rule__TypedBaseDataDescriptionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2396:1: ( ( ( rule__TypedBaseDataDescriptionRule__ConstraintsAssignment_0 )* ) )
            // InternalDataDescriptionLanguage.g:2397:1: ( ( rule__TypedBaseDataDescriptionRule__ConstraintsAssignment_0 )* )
            {
            // InternalDataDescriptionLanguage.g:2397:1: ( ( rule__TypedBaseDataDescriptionRule__ConstraintsAssignment_0 )* )
            // InternalDataDescriptionLanguage.g:2398:2: ( rule__TypedBaseDataDescriptionRule__ConstraintsAssignment_0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getConstraintsAssignment_0()); 
            }
            // InternalDataDescriptionLanguage.g:2399:2: ( rule__TypedBaseDataDescriptionRule__ConstraintsAssignment_0 )*
            loop28:
            do {
                int alt28=2;
                int LA28_0 = input.LA(1);

                if ( (LA28_0==63) ) {
                    alt28=1;
                }


                switch (alt28) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:2399:3: rule__TypedBaseDataDescriptionRule__ConstraintsAssignment_0
            	    {
            	    pushFollow(FOLLOW_15);
            	    rule__TypedBaseDataDescriptionRule__ConstraintsAssignment_0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop28;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getConstraintsAssignment_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__0__Impl"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__1"
    // InternalDataDescriptionLanguage.g:2407:1: rule__TypedBaseDataDescriptionRule__Group__1 : rule__TypedBaseDataDescriptionRule__Group__1__Impl rule__TypedBaseDataDescriptionRule__Group__2 ;
    public final void rule__TypedBaseDataDescriptionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2411:1: ( rule__TypedBaseDataDescriptionRule__Group__1__Impl rule__TypedBaseDataDescriptionRule__Group__2 )
            // InternalDataDescriptionLanguage.g:2412:2: rule__TypedBaseDataDescriptionRule__Group__1__Impl rule__TypedBaseDataDescriptionRule__Group__2
            {
            pushFollow(FOLLOW_18);
            rule__TypedBaseDataDescriptionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Group__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__1"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:2419:1: rule__TypedBaseDataDescriptionRule__Group__1__Impl : ( ( rule__TypedBaseDataDescriptionRule__RepresentationAssignment_1 ) ) ;
    public final void rule__TypedBaseDataDescriptionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2423:1: ( ( ( rule__TypedBaseDataDescriptionRule__RepresentationAssignment_1 ) ) )
            // InternalDataDescriptionLanguage.g:2424:1: ( ( rule__TypedBaseDataDescriptionRule__RepresentationAssignment_1 ) )
            {
            // InternalDataDescriptionLanguage.g:2424:1: ( ( rule__TypedBaseDataDescriptionRule__RepresentationAssignment_1 ) )
            // InternalDataDescriptionLanguage.g:2425:2: ( rule__TypedBaseDataDescriptionRule__RepresentationAssignment_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getRepresentationAssignment_1()); 
            }
            // InternalDataDescriptionLanguage.g:2426:2: ( rule__TypedBaseDataDescriptionRule__RepresentationAssignment_1 )
            // InternalDataDescriptionLanguage.g:2426:3: rule__TypedBaseDataDescriptionRule__RepresentationAssignment_1
            {
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__RepresentationAssignment_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getRepresentationAssignment_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__1__Impl"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__2"
    // InternalDataDescriptionLanguage.g:2434:1: rule__TypedBaseDataDescriptionRule__Group__2 : rule__TypedBaseDataDescriptionRule__Group__2__Impl rule__TypedBaseDataDescriptionRule__Group__3 ;
    public final void rule__TypedBaseDataDescriptionRule__Group__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2438:1: ( rule__TypedBaseDataDescriptionRule__Group__2__Impl rule__TypedBaseDataDescriptionRule__Group__3 )
            // InternalDataDescriptionLanguage.g:2439:2: rule__TypedBaseDataDescriptionRule__Group__2__Impl rule__TypedBaseDataDescriptionRule__Group__3
            {
            pushFollow(FOLLOW_5);
            rule__TypedBaseDataDescriptionRule__Group__2__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Group__3();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__2"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__2__Impl"
    // InternalDataDescriptionLanguage.g:2446:1: rule__TypedBaseDataDescriptionRule__Group__2__Impl : ( 'data' ) ;
    public final void rule__TypedBaseDataDescriptionRule__Group__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2450:1: ( ( 'data' ) )
            // InternalDataDescriptionLanguage.g:2451:1: ( 'data' )
            {
            // InternalDataDescriptionLanguage.g:2451:1: ( 'data' )
            // InternalDataDescriptionLanguage.g:2452:2: 'data'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getDataKeyword_2()); 
            }
            match(input,42,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getDataKeyword_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__2__Impl"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__3"
    // InternalDataDescriptionLanguage.g:2461:1: rule__TypedBaseDataDescriptionRule__Group__3 : rule__TypedBaseDataDescriptionRule__Group__3__Impl rule__TypedBaseDataDescriptionRule__Group__4 ;
    public final void rule__TypedBaseDataDescriptionRule__Group__3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2465:1: ( rule__TypedBaseDataDescriptionRule__Group__3__Impl rule__TypedBaseDataDescriptionRule__Group__4 )
            // InternalDataDescriptionLanguage.g:2466:2: rule__TypedBaseDataDescriptionRule__Group__3__Impl rule__TypedBaseDataDescriptionRule__Group__4
            {
            pushFollow(FOLLOW_19);
            rule__TypedBaseDataDescriptionRule__Group__3__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Group__4();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__3"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__3__Impl"
    // InternalDataDescriptionLanguage.g:2473:1: rule__TypedBaseDataDescriptionRule__Group__3__Impl : ( ( rule__TypedBaseDataDescriptionRule__NameAssignment_3 ) ) ;
    public final void rule__TypedBaseDataDescriptionRule__Group__3__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2477:1: ( ( ( rule__TypedBaseDataDescriptionRule__NameAssignment_3 ) ) )
            // InternalDataDescriptionLanguage.g:2478:1: ( ( rule__TypedBaseDataDescriptionRule__NameAssignment_3 ) )
            {
            // InternalDataDescriptionLanguage.g:2478:1: ( ( rule__TypedBaseDataDescriptionRule__NameAssignment_3 ) )
            // InternalDataDescriptionLanguage.g:2479:2: ( rule__TypedBaseDataDescriptionRule__NameAssignment_3 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getNameAssignment_3()); 
            }
            // InternalDataDescriptionLanguage.g:2480:2: ( rule__TypedBaseDataDescriptionRule__NameAssignment_3 )
            // InternalDataDescriptionLanguage.g:2480:3: rule__TypedBaseDataDescriptionRule__NameAssignment_3
            {
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__NameAssignment_3();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getNameAssignment_3()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__3__Impl"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__4"
    // InternalDataDescriptionLanguage.g:2488:1: rule__TypedBaseDataDescriptionRule__Group__4 : rule__TypedBaseDataDescriptionRule__Group__4__Impl rule__TypedBaseDataDescriptionRule__Group__5 ;
    public final void rule__TypedBaseDataDescriptionRule__Group__4() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2492:1: ( rule__TypedBaseDataDescriptionRule__Group__4__Impl rule__TypedBaseDataDescriptionRule__Group__5 )
            // InternalDataDescriptionLanguage.g:2493:2: rule__TypedBaseDataDescriptionRule__Group__4__Impl rule__TypedBaseDataDescriptionRule__Group__5
            {
            pushFollow(FOLLOW_20);
            rule__TypedBaseDataDescriptionRule__Group__4__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Group__5();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__4"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__4__Impl"
    // InternalDataDescriptionLanguage.g:2500:1: rule__TypedBaseDataDescriptionRule__Group__4__Impl : ( 'of' ) ;
    public final void rule__TypedBaseDataDescriptionRule__Group__4__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2504:1: ( ( 'of' ) )
            // InternalDataDescriptionLanguage.g:2505:1: ( 'of' )
            {
            // InternalDataDescriptionLanguage.g:2505:1: ( 'of' )
            // InternalDataDescriptionLanguage.g:2506:2: 'of'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getOfKeyword_4()); 
            }
            match(input,46,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getOfKeyword_4()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__4__Impl"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__5"
    // InternalDataDescriptionLanguage.g:2515:1: rule__TypedBaseDataDescriptionRule__Group__5 : rule__TypedBaseDataDescriptionRule__Group__5__Impl rule__TypedBaseDataDescriptionRule__Group__6 ;
    public final void rule__TypedBaseDataDescriptionRule__Group__5() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2519:1: ( rule__TypedBaseDataDescriptionRule__Group__5__Impl rule__TypedBaseDataDescriptionRule__Group__6 )
            // InternalDataDescriptionLanguage.g:2520:2: rule__TypedBaseDataDescriptionRule__Group__5__Impl rule__TypedBaseDataDescriptionRule__Group__6
            {
            pushFollow(FOLLOW_14);
            rule__TypedBaseDataDescriptionRule__Group__5__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Group__6();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__5"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__5__Impl"
    // InternalDataDescriptionLanguage.g:2527:1: rule__TypedBaseDataDescriptionRule__Group__5__Impl : ( ( rule__TypedBaseDataDescriptionRule__Alternatives_5 ) ) ;
    public final void rule__TypedBaseDataDescriptionRule__Group__5__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2531:1: ( ( ( rule__TypedBaseDataDescriptionRule__Alternatives_5 ) ) )
            // InternalDataDescriptionLanguage.g:2532:1: ( ( rule__TypedBaseDataDescriptionRule__Alternatives_5 ) )
            {
            // InternalDataDescriptionLanguage.g:2532:1: ( ( rule__TypedBaseDataDescriptionRule__Alternatives_5 ) )
            // InternalDataDescriptionLanguage.g:2533:2: ( rule__TypedBaseDataDescriptionRule__Alternatives_5 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getAlternatives_5()); 
            }
            // InternalDataDescriptionLanguage.g:2534:2: ( rule__TypedBaseDataDescriptionRule__Alternatives_5 )
            // InternalDataDescriptionLanguage.g:2534:3: rule__TypedBaseDataDescriptionRule__Alternatives_5
            {
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Alternatives_5();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getAlternatives_5()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__5__Impl"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__6"
    // InternalDataDescriptionLanguage.g:2542:1: rule__TypedBaseDataDescriptionRule__Group__6 : rule__TypedBaseDataDescriptionRule__Group__6__Impl ;
    public final void rule__TypedBaseDataDescriptionRule__Group__6() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2546:1: ( rule__TypedBaseDataDescriptionRule__Group__6__Impl )
            // InternalDataDescriptionLanguage.g:2547:2: rule__TypedBaseDataDescriptionRule__Group__6__Impl
            {
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Group__6__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__6"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group__6__Impl"
    // InternalDataDescriptionLanguage.g:2553:1: rule__TypedBaseDataDescriptionRule__Group__6__Impl : ( ';' ) ;
    public final void rule__TypedBaseDataDescriptionRule__Group__6__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2557:1: ( ( ';' ) )
            // InternalDataDescriptionLanguage.g:2558:1: ( ';' )
            {
            // InternalDataDescriptionLanguage.g:2558:1: ( ';' )
            // InternalDataDescriptionLanguage.g:2559:2: ';'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getSemicolonKeyword_6()); 
            }
            match(input,44,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getSemicolonKeyword_6()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group__6__Impl"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group_5_0__0"
    // InternalDataDescriptionLanguage.g:2569:1: rule__TypedBaseDataDescriptionRule__Group_5_0__0 : rule__TypedBaseDataDescriptionRule__Group_5_0__0__Impl rule__TypedBaseDataDescriptionRule__Group_5_0__1 ;
    public final void rule__TypedBaseDataDescriptionRule__Group_5_0__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2573:1: ( rule__TypedBaseDataDescriptionRule__Group_5_0__0__Impl rule__TypedBaseDataDescriptionRule__Group_5_0__1 )
            // InternalDataDescriptionLanguage.g:2574:2: rule__TypedBaseDataDescriptionRule__Group_5_0__0__Impl rule__TypedBaseDataDescriptionRule__Group_5_0__1
            {
            pushFollow(FOLLOW_5);
            rule__TypedBaseDataDescriptionRule__Group_5_0__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Group_5_0__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group_5_0__0"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group_5_0__0__Impl"
    // InternalDataDescriptionLanguage.g:2581:1: rule__TypedBaseDataDescriptionRule__Group_5_0__0__Impl : ( 'type' ) ;
    public final void rule__TypedBaseDataDescriptionRule__Group_5_0__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2585:1: ( ( 'type' ) )
            // InternalDataDescriptionLanguage.g:2586:1: ( 'type' )
            {
            // InternalDataDescriptionLanguage.g:2586:1: ( 'type' )
            // InternalDataDescriptionLanguage.g:2587:2: 'type'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeKeyword_5_0_0()); 
            }
            match(input,45,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeKeyword_5_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group_5_0__0__Impl"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group_5_0__1"
    // InternalDataDescriptionLanguage.g:2596:1: rule__TypedBaseDataDescriptionRule__Group_5_0__1 : rule__TypedBaseDataDescriptionRule__Group_5_0__1__Impl ;
    public final void rule__TypedBaseDataDescriptionRule__Group_5_0__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2600:1: ( rule__TypedBaseDataDescriptionRule__Group_5_0__1__Impl )
            // InternalDataDescriptionLanguage.g:2601:2: rule__TypedBaseDataDescriptionRule__Group_5_0__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Group_5_0__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group_5_0__1"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group_5_0__1__Impl"
    // InternalDataDescriptionLanguage.g:2607:1: rule__TypedBaseDataDescriptionRule__Group_5_0__1__Impl : ( ( rule__TypedBaseDataDescriptionRule__TypeAssignment_5_0_1 ) ) ;
    public final void rule__TypedBaseDataDescriptionRule__Group_5_0__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2611:1: ( ( ( rule__TypedBaseDataDescriptionRule__TypeAssignment_5_0_1 ) ) )
            // InternalDataDescriptionLanguage.g:2612:1: ( ( rule__TypedBaseDataDescriptionRule__TypeAssignment_5_0_1 ) )
            {
            // InternalDataDescriptionLanguage.g:2612:1: ( ( rule__TypedBaseDataDescriptionRule__TypeAssignment_5_0_1 ) )
            // InternalDataDescriptionLanguage.g:2613:2: ( rule__TypedBaseDataDescriptionRule__TypeAssignment_5_0_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeAssignment_5_0_1()); 
            }
            // InternalDataDescriptionLanguage.g:2614:2: ( rule__TypedBaseDataDescriptionRule__TypeAssignment_5_0_1 )
            // InternalDataDescriptionLanguage.g:2614:3: rule__TypedBaseDataDescriptionRule__TypeAssignment_5_0_1
            {
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__TypeAssignment_5_0_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeAssignment_5_0_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group_5_0__1__Impl"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group_5_1__0"
    // InternalDataDescriptionLanguage.g:2623:1: rule__TypedBaseDataDescriptionRule__Group_5_1__0 : rule__TypedBaseDataDescriptionRule__Group_5_1__0__Impl rule__TypedBaseDataDescriptionRule__Group_5_1__1 ;
    public final void rule__TypedBaseDataDescriptionRule__Group_5_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2627:1: ( rule__TypedBaseDataDescriptionRule__Group_5_1__0__Impl rule__TypedBaseDataDescriptionRule__Group_5_1__1 )
            // InternalDataDescriptionLanguage.g:2628:2: rule__TypedBaseDataDescriptionRule__Group_5_1__0__Impl rule__TypedBaseDataDescriptionRule__Group_5_1__1
            {
            pushFollow(FOLLOW_5);
            rule__TypedBaseDataDescriptionRule__Group_5_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Group_5_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group_5_1__0"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group_5_1__0__Impl"
    // InternalDataDescriptionLanguage.g:2635:1: rule__TypedBaseDataDescriptionRule__Group_5_1__0__Impl : ( 'enum' ) ;
    public final void rule__TypedBaseDataDescriptionRule__Group_5_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2639:1: ( ( 'enum' ) )
            // InternalDataDescriptionLanguage.g:2640:1: ( 'enum' )
            {
            // InternalDataDescriptionLanguage.g:2640:1: ( 'enum' )
            // InternalDataDescriptionLanguage.g:2641:2: 'enum'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getEnumKeyword_5_1_0()); 
            }
            match(input,47,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getEnumKeyword_5_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group_5_1__0__Impl"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group_5_1__1"
    // InternalDataDescriptionLanguage.g:2650:1: rule__TypedBaseDataDescriptionRule__Group_5_1__1 : rule__TypedBaseDataDescriptionRule__Group_5_1__1__Impl ;
    public final void rule__TypedBaseDataDescriptionRule__Group_5_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2654:1: ( rule__TypedBaseDataDescriptionRule__Group_5_1__1__Impl )
            // InternalDataDescriptionLanguage.g:2655:2: rule__TypedBaseDataDescriptionRule__Group_5_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__Group_5_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group_5_1__1"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__Group_5_1__1__Impl"
    // InternalDataDescriptionLanguage.g:2661:1: rule__TypedBaseDataDescriptionRule__Group_5_1__1__Impl : ( ( rule__TypedBaseDataDescriptionRule__TypeAssignment_5_1_1 ) ) ;
    public final void rule__TypedBaseDataDescriptionRule__Group_5_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2665:1: ( ( ( rule__TypedBaseDataDescriptionRule__TypeAssignment_5_1_1 ) ) )
            // InternalDataDescriptionLanguage.g:2666:1: ( ( rule__TypedBaseDataDescriptionRule__TypeAssignment_5_1_1 ) )
            {
            // InternalDataDescriptionLanguage.g:2666:1: ( ( rule__TypedBaseDataDescriptionRule__TypeAssignment_5_1_1 ) )
            // InternalDataDescriptionLanguage.g:2667:2: ( rule__TypedBaseDataDescriptionRule__TypeAssignment_5_1_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeAssignment_5_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:2668:2: ( rule__TypedBaseDataDescriptionRule__TypeAssignment_5_1_1 )
            // InternalDataDescriptionLanguage.g:2668:3: rule__TypedBaseDataDescriptionRule__TypeAssignment_5_1_1
            {
            pushFollow(FOLLOW_2);
            rule__TypedBaseDataDescriptionRule__TypeAssignment_5_1_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeAssignment_5_1_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__Group_5_1__1__Impl"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__Group__0"
    // InternalDataDescriptionLanguage.g:2677:1: rule__UntypedBaseDataDescriptionRule__Group__0 : rule__UntypedBaseDataDescriptionRule__Group__0__Impl rule__UntypedBaseDataDescriptionRule__Group__1 ;
    public final void rule__UntypedBaseDataDescriptionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2681:1: ( rule__UntypedBaseDataDescriptionRule__Group__0__Impl rule__UntypedBaseDataDescriptionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:2682:2: rule__UntypedBaseDataDescriptionRule__Group__0__Impl rule__UntypedBaseDataDescriptionRule__Group__1
            {
            pushFollow(FOLLOW_21);
            rule__UntypedBaseDataDescriptionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__UntypedBaseDataDescriptionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__Group__0"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:2689:1: rule__UntypedBaseDataDescriptionRule__Group__0__Impl : ( ( rule__UntypedBaseDataDescriptionRule__ConstraintsAssignment_0 )* ) ;
    public final void rule__UntypedBaseDataDescriptionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2693:1: ( ( ( rule__UntypedBaseDataDescriptionRule__ConstraintsAssignment_0 )* ) )
            // InternalDataDescriptionLanguage.g:2694:1: ( ( rule__UntypedBaseDataDescriptionRule__ConstraintsAssignment_0 )* )
            {
            // InternalDataDescriptionLanguage.g:2694:1: ( ( rule__UntypedBaseDataDescriptionRule__ConstraintsAssignment_0 )* )
            // InternalDataDescriptionLanguage.g:2695:2: ( rule__UntypedBaseDataDescriptionRule__ConstraintsAssignment_0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getConstraintsAssignment_0()); 
            }
            // InternalDataDescriptionLanguage.g:2696:2: ( rule__UntypedBaseDataDescriptionRule__ConstraintsAssignment_0 )*
            loop29:
            do {
                int alt29=2;
                int LA29_0 = input.LA(1);

                if ( (LA29_0==63) ) {
                    alt29=1;
                }


                switch (alt29) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:2696:3: rule__UntypedBaseDataDescriptionRule__ConstraintsAssignment_0
            	    {
            	    pushFollow(FOLLOW_15);
            	    rule__UntypedBaseDataDescriptionRule__ConstraintsAssignment_0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop29;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getConstraintsAssignment_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__Group__0__Impl"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__Group__1"
    // InternalDataDescriptionLanguage.g:2704:1: rule__UntypedBaseDataDescriptionRule__Group__1 : rule__UntypedBaseDataDescriptionRule__Group__1__Impl rule__UntypedBaseDataDescriptionRule__Group__2 ;
    public final void rule__UntypedBaseDataDescriptionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2708:1: ( rule__UntypedBaseDataDescriptionRule__Group__1__Impl rule__UntypedBaseDataDescriptionRule__Group__2 )
            // InternalDataDescriptionLanguage.g:2709:2: rule__UntypedBaseDataDescriptionRule__Group__1__Impl rule__UntypedBaseDataDescriptionRule__Group__2
            {
            pushFollow(FOLLOW_21);
            rule__UntypedBaseDataDescriptionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__UntypedBaseDataDescriptionRule__Group__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__Group__1"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:2716:1: rule__UntypedBaseDataDescriptionRule__Group__1__Impl : ( ( rule__UntypedBaseDataDescriptionRule__ScaleAssignment_1 )? ) ;
    public final void rule__UntypedBaseDataDescriptionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2720:1: ( ( ( rule__UntypedBaseDataDescriptionRule__ScaleAssignment_1 )? ) )
            // InternalDataDescriptionLanguage.g:2721:1: ( ( rule__UntypedBaseDataDescriptionRule__ScaleAssignment_1 )? )
            {
            // InternalDataDescriptionLanguage.g:2721:1: ( ( rule__UntypedBaseDataDescriptionRule__ScaleAssignment_1 )? )
            // InternalDataDescriptionLanguage.g:2722:2: ( rule__UntypedBaseDataDescriptionRule__ScaleAssignment_1 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getScaleAssignment_1()); 
            }
            // InternalDataDescriptionLanguage.g:2723:2: ( rule__UntypedBaseDataDescriptionRule__ScaleAssignment_1 )?
            int alt30=2;
            int LA30_0 = input.LA(1);

            if ( ((LA30_0>=22 && LA30_0<=25)) ) {
                alt30=1;
            }
            switch (alt30) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:2723:3: rule__UntypedBaseDataDescriptionRule__ScaleAssignment_1
                    {
                    pushFollow(FOLLOW_2);
                    rule__UntypedBaseDataDescriptionRule__ScaleAssignment_1();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getScaleAssignment_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__Group__1__Impl"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__Group__2"
    // InternalDataDescriptionLanguage.g:2731:1: rule__UntypedBaseDataDescriptionRule__Group__2 : rule__UntypedBaseDataDescriptionRule__Group__2__Impl rule__UntypedBaseDataDescriptionRule__Group__3 ;
    public final void rule__UntypedBaseDataDescriptionRule__Group__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2735:1: ( rule__UntypedBaseDataDescriptionRule__Group__2__Impl rule__UntypedBaseDataDescriptionRule__Group__3 )
            // InternalDataDescriptionLanguage.g:2736:2: rule__UntypedBaseDataDescriptionRule__Group__2__Impl rule__UntypedBaseDataDescriptionRule__Group__3
            {
            pushFollow(FOLLOW_18);
            rule__UntypedBaseDataDescriptionRule__Group__2__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__UntypedBaseDataDescriptionRule__Group__3();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__Group__2"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__Group__2__Impl"
    // InternalDataDescriptionLanguage.g:2743:1: rule__UntypedBaseDataDescriptionRule__Group__2__Impl : ( ( rule__UntypedBaseDataDescriptionRule__RepresentationAssignment_2 ) ) ;
    public final void rule__UntypedBaseDataDescriptionRule__Group__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2747:1: ( ( ( rule__UntypedBaseDataDescriptionRule__RepresentationAssignment_2 ) ) )
            // InternalDataDescriptionLanguage.g:2748:1: ( ( rule__UntypedBaseDataDescriptionRule__RepresentationAssignment_2 ) )
            {
            // InternalDataDescriptionLanguage.g:2748:1: ( ( rule__UntypedBaseDataDescriptionRule__RepresentationAssignment_2 ) )
            // InternalDataDescriptionLanguage.g:2749:2: ( rule__UntypedBaseDataDescriptionRule__RepresentationAssignment_2 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getRepresentationAssignment_2()); 
            }
            // InternalDataDescriptionLanguage.g:2750:2: ( rule__UntypedBaseDataDescriptionRule__RepresentationAssignment_2 )
            // InternalDataDescriptionLanguage.g:2750:3: rule__UntypedBaseDataDescriptionRule__RepresentationAssignment_2
            {
            pushFollow(FOLLOW_2);
            rule__UntypedBaseDataDescriptionRule__RepresentationAssignment_2();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getRepresentationAssignment_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__Group__2__Impl"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__Group__3"
    // InternalDataDescriptionLanguage.g:2758:1: rule__UntypedBaseDataDescriptionRule__Group__3 : rule__UntypedBaseDataDescriptionRule__Group__3__Impl rule__UntypedBaseDataDescriptionRule__Group__4 ;
    public final void rule__UntypedBaseDataDescriptionRule__Group__3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2762:1: ( rule__UntypedBaseDataDescriptionRule__Group__3__Impl rule__UntypedBaseDataDescriptionRule__Group__4 )
            // InternalDataDescriptionLanguage.g:2763:2: rule__UntypedBaseDataDescriptionRule__Group__3__Impl rule__UntypedBaseDataDescriptionRule__Group__4
            {
            pushFollow(FOLLOW_5);
            rule__UntypedBaseDataDescriptionRule__Group__3__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__UntypedBaseDataDescriptionRule__Group__4();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__Group__3"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__Group__3__Impl"
    // InternalDataDescriptionLanguage.g:2770:1: rule__UntypedBaseDataDescriptionRule__Group__3__Impl : ( 'data' ) ;
    public final void rule__UntypedBaseDataDescriptionRule__Group__3__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2774:1: ( ( 'data' ) )
            // InternalDataDescriptionLanguage.g:2775:1: ( 'data' )
            {
            // InternalDataDescriptionLanguage.g:2775:1: ( 'data' )
            // InternalDataDescriptionLanguage.g:2776:2: 'data'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getDataKeyword_3()); 
            }
            match(input,42,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getDataKeyword_3()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__Group__3__Impl"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__Group__4"
    // InternalDataDescriptionLanguage.g:2785:1: rule__UntypedBaseDataDescriptionRule__Group__4 : rule__UntypedBaseDataDescriptionRule__Group__4__Impl rule__UntypedBaseDataDescriptionRule__Group__5 ;
    public final void rule__UntypedBaseDataDescriptionRule__Group__4() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2789:1: ( rule__UntypedBaseDataDescriptionRule__Group__4__Impl rule__UntypedBaseDataDescriptionRule__Group__5 )
            // InternalDataDescriptionLanguage.g:2790:2: rule__UntypedBaseDataDescriptionRule__Group__4__Impl rule__UntypedBaseDataDescriptionRule__Group__5
            {
            pushFollow(FOLLOW_14);
            rule__UntypedBaseDataDescriptionRule__Group__4__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__UntypedBaseDataDescriptionRule__Group__5();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__Group__4"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__Group__4__Impl"
    // InternalDataDescriptionLanguage.g:2797:1: rule__UntypedBaseDataDescriptionRule__Group__4__Impl : ( ( rule__UntypedBaseDataDescriptionRule__NameAssignment_4 ) ) ;
    public final void rule__UntypedBaseDataDescriptionRule__Group__4__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2801:1: ( ( ( rule__UntypedBaseDataDescriptionRule__NameAssignment_4 ) ) )
            // InternalDataDescriptionLanguage.g:2802:1: ( ( rule__UntypedBaseDataDescriptionRule__NameAssignment_4 ) )
            {
            // InternalDataDescriptionLanguage.g:2802:1: ( ( rule__UntypedBaseDataDescriptionRule__NameAssignment_4 ) )
            // InternalDataDescriptionLanguage.g:2803:2: ( rule__UntypedBaseDataDescriptionRule__NameAssignment_4 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getNameAssignment_4()); 
            }
            // InternalDataDescriptionLanguage.g:2804:2: ( rule__UntypedBaseDataDescriptionRule__NameAssignment_4 )
            // InternalDataDescriptionLanguage.g:2804:3: rule__UntypedBaseDataDescriptionRule__NameAssignment_4
            {
            pushFollow(FOLLOW_2);
            rule__UntypedBaseDataDescriptionRule__NameAssignment_4();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getNameAssignment_4()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__Group__4__Impl"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__Group__5"
    // InternalDataDescriptionLanguage.g:2812:1: rule__UntypedBaseDataDescriptionRule__Group__5 : rule__UntypedBaseDataDescriptionRule__Group__5__Impl ;
    public final void rule__UntypedBaseDataDescriptionRule__Group__5() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2816:1: ( rule__UntypedBaseDataDescriptionRule__Group__5__Impl )
            // InternalDataDescriptionLanguage.g:2817:2: rule__UntypedBaseDataDescriptionRule__Group__5__Impl
            {
            pushFollow(FOLLOW_2);
            rule__UntypedBaseDataDescriptionRule__Group__5__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__Group__5"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__Group__5__Impl"
    // InternalDataDescriptionLanguage.g:2823:1: rule__UntypedBaseDataDescriptionRule__Group__5__Impl : ( ';' ) ;
    public final void rule__UntypedBaseDataDescriptionRule__Group__5__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2827:1: ( ( ';' ) )
            // InternalDataDescriptionLanguage.g:2828:1: ( ';' )
            {
            // InternalDataDescriptionLanguage.g:2828:1: ( ';' )
            // InternalDataDescriptionLanguage.g:2829:2: ';'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getSemicolonKeyword_5()); 
            }
            match(input,44,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getSemicolonKeyword_5()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__Group__5__Impl"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__0"
    // InternalDataDescriptionLanguage.g:2839:1: rule__StructuredDataDescriptionRule__Group__0 : rule__StructuredDataDescriptionRule__Group__0__Impl rule__StructuredDataDescriptionRule__Group__1 ;
    public final void rule__StructuredDataDescriptionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2843:1: ( rule__StructuredDataDescriptionRule__Group__0__Impl rule__StructuredDataDescriptionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:2844:2: rule__StructuredDataDescriptionRule__Group__0__Impl rule__StructuredDataDescriptionRule__Group__1
            {
            pushFollow(FOLLOW_11);
            rule__StructuredDataDescriptionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__0"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:2851:1: rule__StructuredDataDescriptionRule__Group__0__Impl : ( ( rule__StructuredDataDescriptionRule__ConstraintsAssignment_0 )* ) ;
    public final void rule__StructuredDataDescriptionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2855:1: ( ( ( rule__StructuredDataDescriptionRule__ConstraintsAssignment_0 )* ) )
            // InternalDataDescriptionLanguage.g:2856:1: ( ( rule__StructuredDataDescriptionRule__ConstraintsAssignment_0 )* )
            {
            // InternalDataDescriptionLanguage.g:2856:1: ( ( rule__StructuredDataDescriptionRule__ConstraintsAssignment_0 )* )
            // InternalDataDescriptionLanguage.g:2857:2: ( rule__StructuredDataDescriptionRule__ConstraintsAssignment_0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleAccess().getConstraintsAssignment_0()); 
            }
            // InternalDataDescriptionLanguage.g:2858:2: ( rule__StructuredDataDescriptionRule__ConstraintsAssignment_0 )*
            loop31:
            do {
                int alt31=2;
                int LA31_0 = input.LA(1);

                if ( (LA31_0==63) ) {
                    alt31=1;
                }


                switch (alt31) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:2858:3: rule__StructuredDataDescriptionRule__ConstraintsAssignment_0
            	    {
            	    pushFollow(FOLLOW_15);
            	    rule__StructuredDataDescriptionRule__ConstraintsAssignment_0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop31;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleAccess().getConstraintsAssignment_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__0__Impl"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__1"
    // InternalDataDescriptionLanguage.g:2866:1: rule__StructuredDataDescriptionRule__Group__1 : rule__StructuredDataDescriptionRule__Group__1__Impl rule__StructuredDataDescriptionRule__Group__2 ;
    public final void rule__StructuredDataDescriptionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2870:1: ( rule__StructuredDataDescriptionRule__Group__1__Impl rule__StructuredDataDescriptionRule__Group__2 )
            // InternalDataDescriptionLanguage.g:2871:2: rule__StructuredDataDescriptionRule__Group__1__Impl rule__StructuredDataDescriptionRule__Group__2
            {
            pushFollow(FOLLOW_5);
            rule__StructuredDataDescriptionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionRule__Group__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__1"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:2878:1: rule__StructuredDataDescriptionRule__Group__1__Impl : ( 'data' ) ;
    public final void rule__StructuredDataDescriptionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2882:1: ( ( 'data' ) )
            // InternalDataDescriptionLanguage.g:2883:1: ( 'data' )
            {
            // InternalDataDescriptionLanguage.g:2883:1: ( 'data' )
            // InternalDataDescriptionLanguage.g:2884:2: 'data'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleAccess().getDataKeyword_1()); 
            }
            match(input,42,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleAccess().getDataKeyword_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__1__Impl"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__2"
    // InternalDataDescriptionLanguage.g:2893:1: rule__StructuredDataDescriptionRule__Group__2 : rule__StructuredDataDescriptionRule__Group__2__Impl rule__StructuredDataDescriptionRule__Group__3 ;
    public final void rule__StructuredDataDescriptionRule__Group__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2897:1: ( rule__StructuredDataDescriptionRule__Group__2__Impl rule__StructuredDataDescriptionRule__Group__3 )
            // InternalDataDescriptionLanguage.g:2898:2: rule__StructuredDataDescriptionRule__Group__2__Impl rule__StructuredDataDescriptionRule__Group__3
            {
            pushFollow(FOLLOW_19);
            rule__StructuredDataDescriptionRule__Group__2__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionRule__Group__3();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__2"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__2__Impl"
    // InternalDataDescriptionLanguage.g:2905:1: rule__StructuredDataDescriptionRule__Group__2__Impl : ( ( rule__StructuredDataDescriptionRule__NameAssignment_2 ) ) ;
    public final void rule__StructuredDataDescriptionRule__Group__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2909:1: ( ( ( rule__StructuredDataDescriptionRule__NameAssignment_2 ) ) )
            // InternalDataDescriptionLanguage.g:2910:1: ( ( rule__StructuredDataDescriptionRule__NameAssignment_2 ) )
            {
            // InternalDataDescriptionLanguage.g:2910:1: ( ( rule__StructuredDataDescriptionRule__NameAssignment_2 ) )
            // InternalDataDescriptionLanguage.g:2911:2: ( rule__StructuredDataDescriptionRule__NameAssignment_2 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleAccess().getNameAssignment_2()); 
            }
            // InternalDataDescriptionLanguage.g:2912:2: ( rule__StructuredDataDescriptionRule__NameAssignment_2 )
            // InternalDataDescriptionLanguage.g:2912:3: rule__StructuredDataDescriptionRule__NameAssignment_2
            {
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionRule__NameAssignment_2();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleAccess().getNameAssignment_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__2__Impl"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__3"
    // InternalDataDescriptionLanguage.g:2920:1: rule__StructuredDataDescriptionRule__Group__3 : rule__StructuredDataDescriptionRule__Group__3__Impl rule__StructuredDataDescriptionRule__Group__4 ;
    public final void rule__StructuredDataDescriptionRule__Group__3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2924:1: ( rule__StructuredDataDescriptionRule__Group__3__Impl rule__StructuredDataDescriptionRule__Group__4 )
            // InternalDataDescriptionLanguage.g:2925:2: rule__StructuredDataDescriptionRule__Group__3__Impl rule__StructuredDataDescriptionRule__Group__4
            {
            pushFollow(FOLLOW_22);
            rule__StructuredDataDescriptionRule__Group__3__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionRule__Group__4();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__3"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__3__Impl"
    // InternalDataDescriptionLanguage.g:2932:1: rule__StructuredDataDescriptionRule__Group__3__Impl : ( 'of' ) ;
    public final void rule__StructuredDataDescriptionRule__Group__3__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2936:1: ( ( 'of' ) )
            // InternalDataDescriptionLanguage.g:2937:1: ( 'of' )
            {
            // InternalDataDescriptionLanguage.g:2937:1: ( 'of' )
            // InternalDataDescriptionLanguage.g:2938:2: 'of'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleAccess().getOfKeyword_3()); 
            }
            match(input,46,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleAccess().getOfKeyword_3()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__3__Impl"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__4"
    // InternalDataDescriptionLanguage.g:2947:1: rule__StructuredDataDescriptionRule__Group__4 : rule__StructuredDataDescriptionRule__Group__4__Impl rule__StructuredDataDescriptionRule__Group__5 ;
    public final void rule__StructuredDataDescriptionRule__Group__4() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2951:1: ( rule__StructuredDataDescriptionRule__Group__4__Impl rule__StructuredDataDescriptionRule__Group__5 )
            // InternalDataDescriptionLanguage.g:2952:2: rule__StructuredDataDescriptionRule__Group__4__Impl rule__StructuredDataDescriptionRule__Group__5
            {
            pushFollow(FOLLOW_5);
            rule__StructuredDataDescriptionRule__Group__4__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionRule__Group__5();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__4"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__4__Impl"
    // InternalDataDescriptionLanguage.g:2959:1: rule__StructuredDataDescriptionRule__Group__4__Impl : ( 'instance' ) ;
    public final void rule__StructuredDataDescriptionRule__Group__4__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2963:1: ( ( 'instance' ) )
            // InternalDataDescriptionLanguage.g:2964:1: ( 'instance' )
            {
            // InternalDataDescriptionLanguage.g:2964:1: ( 'instance' )
            // InternalDataDescriptionLanguage.g:2965:2: 'instance'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleAccess().getInstanceKeyword_4()); 
            }
            match(input,48,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleAccess().getInstanceKeyword_4()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__4__Impl"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__5"
    // InternalDataDescriptionLanguage.g:2974:1: rule__StructuredDataDescriptionRule__Group__5 : rule__StructuredDataDescriptionRule__Group__5__Impl rule__StructuredDataDescriptionRule__Group__6 ;
    public final void rule__StructuredDataDescriptionRule__Group__5() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2978:1: ( rule__StructuredDataDescriptionRule__Group__5__Impl rule__StructuredDataDescriptionRule__Group__6 )
            // InternalDataDescriptionLanguage.g:2979:2: rule__StructuredDataDescriptionRule__Group__5__Impl rule__StructuredDataDescriptionRule__Group__6
            {
            pushFollow(FOLLOW_14);
            rule__StructuredDataDescriptionRule__Group__5__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionRule__Group__6();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__5"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__5__Impl"
    // InternalDataDescriptionLanguage.g:2986:1: rule__StructuredDataDescriptionRule__Group__5__Impl : ( ( rule__StructuredDataDescriptionRule__TypeAssignment_5 ) ) ;
    public final void rule__StructuredDataDescriptionRule__Group__5__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:2990:1: ( ( ( rule__StructuredDataDescriptionRule__TypeAssignment_5 ) ) )
            // InternalDataDescriptionLanguage.g:2991:1: ( ( rule__StructuredDataDescriptionRule__TypeAssignment_5 ) )
            {
            // InternalDataDescriptionLanguage.g:2991:1: ( ( rule__StructuredDataDescriptionRule__TypeAssignment_5 ) )
            // InternalDataDescriptionLanguage.g:2992:2: ( rule__StructuredDataDescriptionRule__TypeAssignment_5 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleAccess().getTypeAssignment_5()); 
            }
            // InternalDataDescriptionLanguage.g:2993:2: ( rule__StructuredDataDescriptionRule__TypeAssignment_5 )
            // InternalDataDescriptionLanguage.g:2993:3: rule__StructuredDataDescriptionRule__TypeAssignment_5
            {
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionRule__TypeAssignment_5();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleAccess().getTypeAssignment_5()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__5__Impl"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__6"
    // InternalDataDescriptionLanguage.g:3001:1: rule__StructuredDataDescriptionRule__Group__6 : rule__StructuredDataDescriptionRule__Group__6__Impl ;
    public final void rule__StructuredDataDescriptionRule__Group__6() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3005:1: ( rule__StructuredDataDescriptionRule__Group__6__Impl )
            // InternalDataDescriptionLanguage.g:3006:2: rule__StructuredDataDescriptionRule__Group__6__Impl
            {
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionRule__Group__6__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__6"


    // $ANTLR start "rule__StructuredDataDescriptionRule__Group__6__Impl"
    // InternalDataDescriptionLanguage.g:3012:1: rule__StructuredDataDescriptionRule__Group__6__Impl : ( ';' ) ;
    public final void rule__StructuredDataDescriptionRule__Group__6__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3016:1: ( ( ';' ) )
            // InternalDataDescriptionLanguage.g:3017:1: ( ';' )
            {
            // InternalDataDescriptionLanguage.g:3017:1: ( ';' )
            // InternalDataDescriptionLanguage.g:3018:2: ';'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleAccess().getSemicolonKeyword_6()); 
            }
            match(input,44,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleAccess().getSemicolonKeyword_6()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__Group__6__Impl"


    // $ANTLR start "rule__OrExpressionRule__Group__0"
    // InternalDataDescriptionLanguage.g:3028:1: rule__OrExpressionRule__Group__0 : rule__OrExpressionRule__Group__0__Impl rule__OrExpressionRule__Group__1 ;
    public final void rule__OrExpressionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3032:1: ( rule__OrExpressionRule__Group__0__Impl rule__OrExpressionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:3033:2: rule__OrExpressionRule__Group__0__Impl rule__OrExpressionRule__Group__1
            {
            pushFollow(FOLLOW_23);
            rule__OrExpressionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__OrExpressionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__Group__0"


    // $ANTLR start "rule__OrExpressionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:3040:1: rule__OrExpressionRule__Group__0__Impl : ( ruleXorExpressionRule ) ;
    public final void rule__OrExpressionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3044:1: ( ( ruleXorExpressionRule ) )
            // InternalDataDescriptionLanguage.g:3045:1: ( ruleXorExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:3045:1: ( ruleXorExpressionRule )
            // InternalDataDescriptionLanguage.g:3046:2: ruleXorExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getOrExpressionRuleAccess().getXorExpressionRuleParserRuleCall_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleXorExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getOrExpressionRuleAccess().getXorExpressionRuleParserRuleCall_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__Group__0__Impl"


    // $ANTLR start "rule__OrExpressionRule__Group__1"
    // InternalDataDescriptionLanguage.g:3055:1: rule__OrExpressionRule__Group__1 : rule__OrExpressionRule__Group__1__Impl ;
    public final void rule__OrExpressionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3059:1: ( rule__OrExpressionRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:3060:2: rule__OrExpressionRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__OrExpressionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__Group__1"


    // $ANTLR start "rule__OrExpressionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:3066:1: rule__OrExpressionRule__Group__1__Impl : ( ( rule__OrExpressionRule__Group_1__0 )? ) ;
    public final void rule__OrExpressionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3070:1: ( ( ( rule__OrExpressionRule__Group_1__0 )? ) )
            // InternalDataDescriptionLanguage.g:3071:1: ( ( rule__OrExpressionRule__Group_1__0 )? )
            {
            // InternalDataDescriptionLanguage.g:3071:1: ( ( rule__OrExpressionRule__Group_1__0 )? )
            // InternalDataDescriptionLanguage.g:3072:2: ( rule__OrExpressionRule__Group_1__0 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getOrExpressionRuleAccess().getGroup_1()); 
            }
            // InternalDataDescriptionLanguage.g:3073:2: ( rule__OrExpressionRule__Group_1__0 )?
            int alt32=2;
            int LA32_0 = input.LA(1);

            if ( (LA32_0==49) ) {
                alt32=1;
            }
            switch (alt32) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3073:3: rule__OrExpressionRule__Group_1__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__OrExpressionRule__Group_1__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getOrExpressionRuleAccess().getGroup_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__Group__1__Impl"


    // $ANTLR start "rule__OrExpressionRule__Group_1__0"
    // InternalDataDescriptionLanguage.g:3082:1: rule__OrExpressionRule__Group_1__0 : rule__OrExpressionRule__Group_1__0__Impl rule__OrExpressionRule__Group_1__1 ;
    public final void rule__OrExpressionRule__Group_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3086:1: ( rule__OrExpressionRule__Group_1__0__Impl rule__OrExpressionRule__Group_1__1 )
            // InternalDataDescriptionLanguage.g:3087:2: rule__OrExpressionRule__Group_1__0__Impl rule__OrExpressionRule__Group_1__1
            {
            pushFollow(FOLLOW_23);
            rule__OrExpressionRule__Group_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__OrExpressionRule__Group_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__Group_1__0"


    // $ANTLR start "rule__OrExpressionRule__Group_1__0__Impl"
    // InternalDataDescriptionLanguage.g:3094:1: rule__OrExpressionRule__Group_1__0__Impl : ( () ) ;
    public final void rule__OrExpressionRule__Group_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3098:1: ( ( () ) )
            // InternalDataDescriptionLanguage.g:3099:1: ( () )
            {
            // InternalDataDescriptionLanguage.g:3099:1: ( () )
            // InternalDataDescriptionLanguage.g:3100:2: ()
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getOrExpressionRuleAccess().getOrExpressionSubExpressionsAction_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:3101:2: ()
            // InternalDataDescriptionLanguage.g:3101:3: 
            {
            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getOrExpressionRuleAccess().getOrExpressionSubExpressionsAction_1_0()); 
            }

            }


            }

        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__Group_1__0__Impl"


    // $ANTLR start "rule__OrExpressionRule__Group_1__1"
    // InternalDataDescriptionLanguage.g:3109:1: rule__OrExpressionRule__Group_1__1 : rule__OrExpressionRule__Group_1__1__Impl ;
    public final void rule__OrExpressionRule__Group_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3113:1: ( rule__OrExpressionRule__Group_1__1__Impl )
            // InternalDataDescriptionLanguage.g:3114:2: rule__OrExpressionRule__Group_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__OrExpressionRule__Group_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__Group_1__1"


    // $ANTLR start "rule__OrExpressionRule__Group_1__1__Impl"
    // InternalDataDescriptionLanguage.g:3120:1: rule__OrExpressionRule__Group_1__1__Impl : ( ( ( rule__OrExpressionRule__Group_1_1__0 ) ) ( ( rule__OrExpressionRule__Group_1_1__0 )* ) ) ;
    public final void rule__OrExpressionRule__Group_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3124:1: ( ( ( ( rule__OrExpressionRule__Group_1_1__0 ) ) ( ( rule__OrExpressionRule__Group_1_1__0 )* ) ) )
            // InternalDataDescriptionLanguage.g:3125:1: ( ( ( rule__OrExpressionRule__Group_1_1__0 ) ) ( ( rule__OrExpressionRule__Group_1_1__0 )* ) )
            {
            // InternalDataDescriptionLanguage.g:3125:1: ( ( ( rule__OrExpressionRule__Group_1_1__0 ) ) ( ( rule__OrExpressionRule__Group_1_1__0 )* ) )
            // InternalDataDescriptionLanguage.g:3126:2: ( ( rule__OrExpressionRule__Group_1_1__0 ) ) ( ( rule__OrExpressionRule__Group_1_1__0 )* )
            {
            // InternalDataDescriptionLanguage.g:3126:2: ( ( rule__OrExpressionRule__Group_1_1__0 ) )
            // InternalDataDescriptionLanguage.g:3127:3: ( rule__OrExpressionRule__Group_1_1__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getOrExpressionRuleAccess().getGroup_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3128:3: ( rule__OrExpressionRule__Group_1_1__0 )
            // InternalDataDescriptionLanguage.g:3128:4: rule__OrExpressionRule__Group_1_1__0
            {
            pushFollow(FOLLOW_24);
            rule__OrExpressionRule__Group_1_1__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getOrExpressionRuleAccess().getGroup_1_1()); 
            }

            }

            // InternalDataDescriptionLanguage.g:3131:2: ( ( rule__OrExpressionRule__Group_1_1__0 )* )
            // InternalDataDescriptionLanguage.g:3132:3: ( rule__OrExpressionRule__Group_1_1__0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getOrExpressionRuleAccess().getGroup_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3133:3: ( rule__OrExpressionRule__Group_1_1__0 )*
            loop33:
            do {
                int alt33=2;
                int LA33_0 = input.LA(1);

                if ( (LA33_0==49) ) {
                    alt33=1;
                }


                switch (alt33) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:3133:4: rule__OrExpressionRule__Group_1_1__0
            	    {
            	    pushFollow(FOLLOW_24);
            	    rule__OrExpressionRule__Group_1_1__0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop33;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getOrExpressionRuleAccess().getGroup_1_1()); 
            }

            }


            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__Group_1__1__Impl"


    // $ANTLR start "rule__OrExpressionRule__Group_1_1__0"
    // InternalDataDescriptionLanguage.g:3143:1: rule__OrExpressionRule__Group_1_1__0 : rule__OrExpressionRule__Group_1_1__0__Impl rule__OrExpressionRule__Group_1_1__1 ;
    public final void rule__OrExpressionRule__Group_1_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3147:1: ( rule__OrExpressionRule__Group_1_1__0__Impl rule__OrExpressionRule__Group_1_1__1 )
            // InternalDataDescriptionLanguage.g:3148:2: rule__OrExpressionRule__Group_1_1__0__Impl rule__OrExpressionRule__Group_1_1__1
            {
            pushFollow(FOLLOW_25);
            rule__OrExpressionRule__Group_1_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__OrExpressionRule__Group_1_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__Group_1_1__0"


    // $ANTLR start "rule__OrExpressionRule__Group_1_1__0__Impl"
    // InternalDataDescriptionLanguage.g:3155:1: rule__OrExpressionRule__Group_1_1__0__Impl : ( 'OR' ) ;
    public final void rule__OrExpressionRule__Group_1_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3159:1: ( ( 'OR' ) )
            // InternalDataDescriptionLanguage.g:3160:1: ( 'OR' )
            {
            // InternalDataDescriptionLanguage.g:3160:1: ( 'OR' )
            // InternalDataDescriptionLanguage.g:3161:2: 'OR'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getOrExpressionRuleAccess().getORKeyword_1_1_0()); 
            }
            match(input,49,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getOrExpressionRuleAccess().getORKeyword_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__Group_1_1__0__Impl"


    // $ANTLR start "rule__OrExpressionRule__Group_1_1__1"
    // InternalDataDescriptionLanguage.g:3170:1: rule__OrExpressionRule__Group_1_1__1 : rule__OrExpressionRule__Group_1_1__1__Impl ;
    public final void rule__OrExpressionRule__Group_1_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3174:1: ( rule__OrExpressionRule__Group_1_1__1__Impl )
            // InternalDataDescriptionLanguage.g:3175:2: rule__OrExpressionRule__Group_1_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__OrExpressionRule__Group_1_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__Group_1_1__1"


    // $ANTLR start "rule__OrExpressionRule__Group_1_1__1__Impl"
    // InternalDataDescriptionLanguage.g:3181:1: rule__OrExpressionRule__Group_1_1__1__Impl : ( ( rule__OrExpressionRule__SubExpressionsAssignment_1_1_1 ) ) ;
    public final void rule__OrExpressionRule__Group_1_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3185:1: ( ( ( rule__OrExpressionRule__SubExpressionsAssignment_1_1_1 ) ) )
            // InternalDataDescriptionLanguage.g:3186:1: ( ( rule__OrExpressionRule__SubExpressionsAssignment_1_1_1 ) )
            {
            // InternalDataDescriptionLanguage.g:3186:1: ( ( rule__OrExpressionRule__SubExpressionsAssignment_1_1_1 ) )
            // InternalDataDescriptionLanguage.g:3187:2: ( rule__OrExpressionRule__SubExpressionsAssignment_1_1_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getOrExpressionRuleAccess().getSubExpressionsAssignment_1_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3188:2: ( rule__OrExpressionRule__SubExpressionsAssignment_1_1_1 )
            // InternalDataDescriptionLanguage.g:3188:3: rule__OrExpressionRule__SubExpressionsAssignment_1_1_1
            {
            pushFollow(FOLLOW_2);
            rule__OrExpressionRule__SubExpressionsAssignment_1_1_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getOrExpressionRuleAccess().getSubExpressionsAssignment_1_1_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__Group_1_1__1__Impl"


    // $ANTLR start "rule__XorExpressionRule__Group__0"
    // InternalDataDescriptionLanguage.g:3197:1: rule__XorExpressionRule__Group__0 : rule__XorExpressionRule__Group__0__Impl rule__XorExpressionRule__Group__1 ;
    public final void rule__XorExpressionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3201:1: ( rule__XorExpressionRule__Group__0__Impl rule__XorExpressionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:3202:2: rule__XorExpressionRule__Group__0__Impl rule__XorExpressionRule__Group__1
            {
            pushFollow(FOLLOW_26);
            rule__XorExpressionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__XorExpressionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__Group__0"


    // $ANTLR start "rule__XorExpressionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:3209:1: rule__XorExpressionRule__Group__0__Impl : ( ruleAndExpressionRule ) ;
    public final void rule__XorExpressionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3213:1: ( ( ruleAndExpressionRule ) )
            // InternalDataDescriptionLanguage.g:3214:1: ( ruleAndExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:3214:1: ( ruleAndExpressionRule )
            // InternalDataDescriptionLanguage.g:3215:2: ruleAndExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getXorExpressionRuleAccess().getAndExpressionRuleParserRuleCall_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleAndExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getXorExpressionRuleAccess().getAndExpressionRuleParserRuleCall_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__Group__0__Impl"


    // $ANTLR start "rule__XorExpressionRule__Group__1"
    // InternalDataDescriptionLanguage.g:3224:1: rule__XorExpressionRule__Group__1 : rule__XorExpressionRule__Group__1__Impl ;
    public final void rule__XorExpressionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3228:1: ( rule__XorExpressionRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:3229:2: rule__XorExpressionRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__XorExpressionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__Group__1"


    // $ANTLR start "rule__XorExpressionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:3235:1: rule__XorExpressionRule__Group__1__Impl : ( ( rule__XorExpressionRule__Group_1__0 )? ) ;
    public final void rule__XorExpressionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3239:1: ( ( ( rule__XorExpressionRule__Group_1__0 )? ) )
            // InternalDataDescriptionLanguage.g:3240:1: ( ( rule__XorExpressionRule__Group_1__0 )? )
            {
            // InternalDataDescriptionLanguage.g:3240:1: ( ( rule__XorExpressionRule__Group_1__0 )? )
            // InternalDataDescriptionLanguage.g:3241:2: ( rule__XorExpressionRule__Group_1__0 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getXorExpressionRuleAccess().getGroup_1()); 
            }
            // InternalDataDescriptionLanguage.g:3242:2: ( rule__XorExpressionRule__Group_1__0 )?
            int alt34=2;
            int LA34_0 = input.LA(1);

            if ( (LA34_0==50) ) {
                alt34=1;
            }
            switch (alt34) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3242:3: rule__XorExpressionRule__Group_1__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__XorExpressionRule__Group_1__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getXorExpressionRuleAccess().getGroup_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__Group__1__Impl"


    // $ANTLR start "rule__XorExpressionRule__Group_1__0"
    // InternalDataDescriptionLanguage.g:3251:1: rule__XorExpressionRule__Group_1__0 : rule__XorExpressionRule__Group_1__0__Impl rule__XorExpressionRule__Group_1__1 ;
    public final void rule__XorExpressionRule__Group_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3255:1: ( rule__XorExpressionRule__Group_1__0__Impl rule__XorExpressionRule__Group_1__1 )
            // InternalDataDescriptionLanguage.g:3256:2: rule__XorExpressionRule__Group_1__0__Impl rule__XorExpressionRule__Group_1__1
            {
            pushFollow(FOLLOW_26);
            rule__XorExpressionRule__Group_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__XorExpressionRule__Group_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__Group_1__0"


    // $ANTLR start "rule__XorExpressionRule__Group_1__0__Impl"
    // InternalDataDescriptionLanguage.g:3263:1: rule__XorExpressionRule__Group_1__0__Impl : ( () ) ;
    public final void rule__XorExpressionRule__Group_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3267:1: ( ( () ) )
            // InternalDataDescriptionLanguage.g:3268:1: ( () )
            {
            // InternalDataDescriptionLanguage.g:3268:1: ( () )
            // InternalDataDescriptionLanguage.g:3269:2: ()
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getXorExpressionRuleAccess().getXorExpressionSubExpressionsAction_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:3270:2: ()
            // InternalDataDescriptionLanguage.g:3270:3: 
            {
            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getXorExpressionRuleAccess().getXorExpressionSubExpressionsAction_1_0()); 
            }

            }


            }

        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__Group_1__0__Impl"


    // $ANTLR start "rule__XorExpressionRule__Group_1__1"
    // InternalDataDescriptionLanguage.g:3278:1: rule__XorExpressionRule__Group_1__1 : rule__XorExpressionRule__Group_1__1__Impl ;
    public final void rule__XorExpressionRule__Group_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3282:1: ( rule__XorExpressionRule__Group_1__1__Impl )
            // InternalDataDescriptionLanguage.g:3283:2: rule__XorExpressionRule__Group_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__XorExpressionRule__Group_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__Group_1__1"


    // $ANTLR start "rule__XorExpressionRule__Group_1__1__Impl"
    // InternalDataDescriptionLanguage.g:3289:1: rule__XorExpressionRule__Group_1__1__Impl : ( ( ( rule__XorExpressionRule__Group_1_1__0 ) ) ( ( rule__XorExpressionRule__Group_1_1__0 )* ) ) ;
    public final void rule__XorExpressionRule__Group_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3293:1: ( ( ( ( rule__XorExpressionRule__Group_1_1__0 ) ) ( ( rule__XorExpressionRule__Group_1_1__0 )* ) ) )
            // InternalDataDescriptionLanguage.g:3294:1: ( ( ( rule__XorExpressionRule__Group_1_1__0 ) ) ( ( rule__XorExpressionRule__Group_1_1__0 )* ) )
            {
            // InternalDataDescriptionLanguage.g:3294:1: ( ( ( rule__XorExpressionRule__Group_1_1__0 ) ) ( ( rule__XorExpressionRule__Group_1_1__0 )* ) )
            // InternalDataDescriptionLanguage.g:3295:2: ( ( rule__XorExpressionRule__Group_1_1__0 ) ) ( ( rule__XorExpressionRule__Group_1_1__0 )* )
            {
            // InternalDataDescriptionLanguage.g:3295:2: ( ( rule__XorExpressionRule__Group_1_1__0 ) )
            // InternalDataDescriptionLanguage.g:3296:3: ( rule__XorExpressionRule__Group_1_1__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getXorExpressionRuleAccess().getGroup_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3297:3: ( rule__XorExpressionRule__Group_1_1__0 )
            // InternalDataDescriptionLanguage.g:3297:4: rule__XorExpressionRule__Group_1_1__0
            {
            pushFollow(FOLLOW_27);
            rule__XorExpressionRule__Group_1_1__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getXorExpressionRuleAccess().getGroup_1_1()); 
            }

            }

            // InternalDataDescriptionLanguage.g:3300:2: ( ( rule__XorExpressionRule__Group_1_1__0 )* )
            // InternalDataDescriptionLanguage.g:3301:3: ( rule__XorExpressionRule__Group_1_1__0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getXorExpressionRuleAccess().getGroup_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3302:3: ( rule__XorExpressionRule__Group_1_1__0 )*
            loop35:
            do {
                int alt35=2;
                int LA35_0 = input.LA(1);

                if ( (LA35_0==50) ) {
                    alt35=1;
                }


                switch (alt35) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:3302:4: rule__XorExpressionRule__Group_1_1__0
            	    {
            	    pushFollow(FOLLOW_27);
            	    rule__XorExpressionRule__Group_1_1__0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop35;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getXorExpressionRuleAccess().getGroup_1_1()); 
            }

            }


            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__Group_1__1__Impl"


    // $ANTLR start "rule__XorExpressionRule__Group_1_1__0"
    // InternalDataDescriptionLanguage.g:3312:1: rule__XorExpressionRule__Group_1_1__0 : rule__XorExpressionRule__Group_1_1__0__Impl rule__XorExpressionRule__Group_1_1__1 ;
    public final void rule__XorExpressionRule__Group_1_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3316:1: ( rule__XorExpressionRule__Group_1_1__0__Impl rule__XorExpressionRule__Group_1_1__1 )
            // InternalDataDescriptionLanguage.g:3317:2: rule__XorExpressionRule__Group_1_1__0__Impl rule__XorExpressionRule__Group_1_1__1
            {
            pushFollow(FOLLOW_25);
            rule__XorExpressionRule__Group_1_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__XorExpressionRule__Group_1_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__Group_1_1__0"


    // $ANTLR start "rule__XorExpressionRule__Group_1_1__0__Impl"
    // InternalDataDescriptionLanguage.g:3324:1: rule__XorExpressionRule__Group_1_1__0__Impl : ( 'XOR' ) ;
    public final void rule__XorExpressionRule__Group_1_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3328:1: ( ( 'XOR' ) )
            // InternalDataDescriptionLanguage.g:3329:1: ( 'XOR' )
            {
            // InternalDataDescriptionLanguage.g:3329:1: ( 'XOR' )
            // InternalDataDescriptionLanguage.g:3330:2: 'XOR'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getXorExpressionRuleAccess().getXORKeyword_1_1_0()); 
            }
            match(input,50,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getXorExpressionRuleAccess().getXORKeyword_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__Group_1_1__0__Impl"


    // $ANTLR start "rule__XorExpressionRule__Group_1_1__1"
    // InternalDataDescriptionLanguage.g:3339:1: rule__XorExpressionRule__Group_1_1__1 : rule__XorExpressionRule__Group_1_1__1__Impl ;
    public final void rule__XorExpressionRule__Group_1_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3343:1: ( rule__XorExpressionRule__Group_1_1__1__Impl )
            // InternalDataDescriptionLanguage.g:3344:2: rule__XorExpressionRule__Group_1_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__XorExpressionRule__Group_1_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__Group_1_1__1"


    // $ANTLR start "rule__XorExpressionRule__Group_1_1__1__Impl"
    // InternalDataDescriptionLanguage.g:3350:1: rule__XorExpressionRule__Group_1_1__1__Impl : ( ( rule__XorExpressionRule__SubExpressionsAssignment_1_1_1 ) ) ;
    public final void rule__XorExpressionRule__Group_1_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3354:1: ( ( ( rule__XorExpressionRule__SubExpressionsAssignment_1_1_1 ) ) )
            // InternalDataDescriptionLanguage.g:3355:1: ( ( rule__XorExpressionRule__SubExpressionsAssignment_1_1_1 ) )
            {
            // InternalDataDescriptionLanguage.g:3355:1: ( ( rule__XorExpressionRule__SubExpressionsAssignment_1_1_1 ) )
            // InternalDataDescriptionLanguage.g:3356:2: ( rule__XorExpressionRule__SubExpressionsAssignment_1_1_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getXorExpressionRuleAccess().getSubExpressionsAssignment_1_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3357:2: ( rule__XorExpressionRule__SubExpressionsAssignment_1_1_1 )
            // InternalDataDescriptionLanguage.g:3357:3: rule__XorExpressionRule__SubExpressionsAssignment_1_1_1
            {
            pushFollow(FOLLOW_2);
            rule__XorExpressionRule__SubExpressionsAssignment_1_1_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getXorExpressionRuleAccess().getSubExpressionsAssignment_1_1_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__Group_1_1__1__Impl"


    // $ANTLR start "rule__AndExpressionRule__Group__0"
    // InternalDataDescriptionLanguage.g:3366:1: rule__AndExpressionRule__Group__0 : rule__AndExpressionRule__Group__0__Impl rule__AndExpressionRule__Group__1 ;
    public final void rule__AndExpressionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3370:1: ( rule__AndExpressionRule__Group__0__Impl rule__AndExpressionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:3371:2: rule__AndExpressionRule__Group__0__Impl rule__AndExpressionRule__Group__1
            {
            pushFollow(FOLLOW_28);
            rule__AndExpressionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AndExpressionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__Group__0"


    // $ANTLR start "rule__AndExpressionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:3378:1: rule__AndExpressionRule__Group__0__Impl : ( ruleNotExpressionRule ) ;
    public final void rule__AndExpressionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3382:1: ( ( ruleNotExpressionRule ) )
            // InternalDataDescriptionLanguage.g:3383:1: ( ruleNotExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:3383:1: ( ruleNotExpressionRule )
            // InternalDataDescriptionLanguage.g:3384:2: ruleNotExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAndExpressionRuleAccess().getNotExpressionRuleParserRuleCall_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleNotExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAndExpressionRuleAccess().getNotExpressionRuleParserRuleCall_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__Group__0__Impl"


    // $ANTLR start "rule__AndExpressionRule__Group__1"
    // InternalDataDescriptionLanguage.g:3393:1: rule__AndExpressionRule__Group__1 : rule__AndExpressionRule__Group__1__Impl ;
    public final void rule__AndExpressionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3397:1: ( rule__AndExpressionRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:3398:2: rule__AndExpressionRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__AndExpressionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__Group__1"


    // $ANTLR start "rule__AndExpressionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:3404:1: rule__AndExpressionRule__Group__1__Impl : ( ( rule__AndExpressionRule__Group_1__0 )? ) ;
    public final void rule__AndExpressionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3408:1: ( ( ( rule__AndExpressionRule__Group_1__0 )? ) )
            // InternalDataDescriptionLanguage.g:3409:1: ( ( rule__AndExpressionRule__Group_1__0 )? )
            {
            // InternalDataDescriptionLanguage.g:3409:1: ( ( rule__AndExpressionRule__Group_1__0 )? )
            // InternalDataDescriptionLanguage.g:3410:2: ( rule__AndExpressionRule__Group_1__0 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAndExpressionRuleAccess().getGroup_1()); 
            }
            // InternalDataDescriptionLanguage.g:3411:2: ( rule__AndExpressionRule__Group_1__0 )?
            int alt36=2;
            int LA36_0 = input.LA(1);

            if ( (LA36_0==51) ) {
                alt36=1;
            }
            switch (alt36) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3411:3: rule__AndExpressionRule__Group_1__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__AndExpressionRule__Group_1__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAndExpressionRuleAccess().getGroup_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__Group__1__Impl"


    // $ANTLR start "rule__AndExpressionRule__Group_1__0"
    // InternalDataDescriptionLanguage.g:3420:1: rule__AndExpressionRule__Group_1__0 : rule__AndExpressionRule__Group_1__0__Impl rule__AndExpressionRule__Group_1__1 ;
    public final void rule__AndExpressionRule__Group_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3424:1: ( rule__AndExpressionRule__Group_1__0__Impl rule__AndExpressionRule__Group_1__1 )
            // InternalDataDescriptionLanguage.g:3425:2: rule__AndExpressionRule__Group_1__0__Impl rule__AndExpressionRule__Group_1__1
            {
            pushFollow(FOLLOW_28);
            rule__AndExpressionRule__Group_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AndExpressionRule__Group_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__Group_1__0"


    // $ANTLR start "rule__AndExpressionRule__Group_1__0__Impl"
    // InternalDataDescriptionLanguage.g:3432:1: rule__AndExpressionRule__Group_1__0__Impl : ( () ) ;
    public final void rule__AndExpressionRule__Group_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3436:1: ( ( () ) )
            // InternalDataDescriptionLanguage.g:3437:1: ( () )
            {
            // InternalDataDescriptionLanguage.g:3437:1: ( () )
            // InternalDataDescriptionLanguage.g:3438:2: ()
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAndExpressionRuleAccess().getAndExpressionSubExpressionsAction_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:3439:2: ()
            // InternalDataDescriptionLanguage.g:3439:3: 
            {
            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAndExpressionRuleAccess().getAndExpressionSubExpressionsAction_1_0()); 
            }

            }


            }

        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__Group_1__0__Impl"


    // $ANTLR start "rule__AndExpressionRule__Group_1__1"
    // InternalDataDescriptionLanguage.g:3447:1: rule__AndExpressionRule__Group_1__1 : rule__AndExpressionRule__Group_1__1__Impl ;
    public final void rule__AndExpressionRule__Group_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3451:1: ( rule__AndExpressionRule__Group_1__1__Impl )
            // InternalDataDescriptionLanguage.g:3452:2: rule__AndExpressionRule__Group_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__AndExpressionRule__Group_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__Group_1__1"


    // $ANTLR start "rule__AndExpressionRule__Group_1__1__Impl"
    // InternalDataDescriptionLanguage.g:3458:1: rule__AndExpressionRule__Group_1__1__Impl : ( ( ( rule__AndExpressionRule__Group_1_1__0 ) ) ( ( rule__AndExpressionRule__Group_1_1__0 )* ) ) ;
    public final void rule__AndExpressionRule__Group_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3462:1: ( ( ( ( rule__AndExpressionRule__Group_1_1__0 ) ) ( ( rule__AndExpressionRule__Group_1_1__0 )* ) ) )
            // InternalDataDescriptionLanguage.g:3463:1: ( ( ( rule__AndExpressionRule__Group_1_1__0 ) ) ( ( rule__AndExpressionRule__Group_1_1__0 )* ) )
            {
            // InternalDataDescriptionLanguage.g:3463:1: ( ( ( rule__AndExpressionRule__Group_1_1__0 ) ) ( ( rule__AndExpressionRule__Group_1_1__0 )* ) )
            // InternalDataDescriptionLanguage.g:3464:2: ( ( rule__AndExpressionRule__Group_1_1__0 ) ) ( ( rule__AndExpressionRule__Group_1_1__0 )* )
            {
            // InternalDataDescriptionLanguage.g:3464:2: ( ( rule__AndExpressionRule__Group_1_1__0 ) )
            // InternalDataDescriptionLanguage.g:3465:3: ( rule__AndExpressionRule__Group_1_1__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAndExpressionRuleAccess().getGroup_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3466:3: ( rule__AndExpressionRule__Group_1_1__0 )
            // InternalDataDescriptionLanguage.g:3466:4: rule__AndExpressionRule__Group_1_1__0
            {
            pushFollow(FOLLOW_29);
            rule__AndExpressionRule__Group_1_1__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAndExpressionRuleAccess().getGroup_1_1()); 
            }

            }

            // InternalDataDescriptionLanguage.g:3469:2: ( ( rule__AndExpressionRule__Group_1_1__0 )* )
            // InternalDataDescriptionLanguage.g:3470:3: ( rule__AndExpressionRule__Group_1_1__0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAndExpressionRuleAccess().getGroup_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3471:3: ( rule__AndExpressionRule__Group_1_1__0 )*
            loop37:
            do {
                int alt37=2;
                int LA37_0 = input.LA(1);

                if ( (LA37_0==51) ) {
                    alt37=1;
                }


                switch (alt37) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:3471:4: rule__AndExpressionRule__Group_1_1__0
            	    {
            	    pushFollow(FOLLOW_29);
            	    rule__AndExpressionRule__Group_1_1__0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop37;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAndExpressionRuleAccess().getGroup_1_1()); 
            }

            }


            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__Group_1__1__Impl"


    // $ANTLR start "rule__AndExpressionRule__Group_1_1__0"
    // InternalDataDescriptionLanguage.g:3481:1: rule__AndExpressionRule__Group_1_1__0 : rule__AndExpressionRule__Group_1_1__0__Impl rule__AndExpressionRule__Group_1_1__1 ;
    public final void rule__AndExpressionRule__Group_1_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3485:1: ( rule__AndExpressionRule__Group_1_1__0__Impl rule__AndExpressionRule__Group_1_1__1 )
            // InternalDataDescriptionLanguage.g:3486:2: rule__AndExpressionRule__Group_1_1__0__Impl rule__AndExpressionRule__Group_1_1__1
            {
            pushFollow(FOLLOW_25);
            rule__AndExpressionRule__Group_1_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AndExpressionRule__Group_1_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__Group_1_1__0"


    // $ANTLR start "rule__AndExpressionRule__Group_1_1__0__Impl"
    // InternalDataDescriptionLanguage.g:3493:1: rule__AndExpressionRule__Group_1_1__0__Impl : ( 'AND' ) ;
    public final void rule__AndExpressionRule__Group_1_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3497:1: ( ( 'AND' ) )
            // InternalDataDescriptionLanguage.g:3498:1: ( 'AND' )
            {
            // InternalDataDescriptionLanguage.g:3498:1: ( 'AND' )
            // InternalDataDescriptionLanguage.g:3499:2: 'AND'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAndExpressionRuleAccess().getANDKeyword_1_1_0()); 
            }
            match(input,51,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAndExpressionRuleAccess().getANDKeyword_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__Group_1_1__0__Impl"


    // $ANTLR start "rule__AndExpressionRule__Group_1_1__1"
    // InternalDataDescriptionLanguage.g:3508:1: rule__AndExpressionRule__Group_1_1__1 : rule__AndExpressionRule__Group_1_1__1__Impl ;
    public final void rule__AndExpressionRule__Group_1_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3512:1: ( rule__AndExpressionRule__Group_1_1__1__Impl )
            // InternalDataDescriptionLanguage.g:3513:2: rule__AndExpressionRule__Group_1_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__AndExpressionRule__Group_1_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__Group_1_1__1"


    // $ANTLR start "rule__AndExpressionRule__Group_1_1__1__Impl"
    // InternalDataDescriptionLanguage.g:3519:1: rule__AndExpressionRule__Group_1_1__1__Impl : ( ( rule__AndExpressionRule__SubExpressionsAssignment_1_1_1 ) ) ;
    public final void rule__AndExpressionRule__Group_1_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3523:1: ( ( ( rule__AndExpressionRule__SubExpressionsAssignment_1_1_1 ) ) )
            // InternalDataDescriptionLanguage.g:3524:1: ( ( rule__AndExpressionRule__SubExpressionsAssignment_1_1_1 ) )
            {
            // InternalDataDescriptionLanguage.g:3524:1: ( ( rule__AndExpressionRule__SubExpressionsAssignment_1_1_1 ) )
            // InternalDataDescriptionLanguage.g:3525:2: ( rule__AndExpressionRule__SubExpressionsAssignment_1_1_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAndExpressionRuleAccess().getSubExpressionsAssignment_1_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3526:2: ( rule__AndExpressionRule__SubExpressionsAssignment_1_1_1 )
            // InternalDataDescriptionLanguage.g:3526:3: rule__AndExpressionRule__SubExpressionsAssignment_1_1_1
            {
            pushFollow(FOLLOW_2);
            rule__AndExpressionRule__SubExpressionsAssignment_1_1_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAndExpressionRuleAccess().getSubExpressionsAssignment_1_1_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__Group_1_1__1__Impl"


    // $ANTLR start "rule__NotExpressionRule__Group_1__0"
    // InternalDataDescriptionLanguage.g:3535:1: rule__NotExpressionRule__Group_1__0 : rule__NotExpressionRule__Group_1__0__Impl rule__NotExpressionRule__Group_1__1 ;
    public final void rule__NotExpressionRule__Group_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3539:1: ( rule__NotExpressionRule__Group_1__0__Impl rule__NotExpressionRule__Group_1__1 )
            // InternalDataDescriptionLanguage.g:3540:2: rule__NotExpressionRule__Group_1__0__Impl rule__NotExpressionRule__Group_1__1
            {
            pushFollow(FOLLOW_25);
            rule__NotExpressionRule__Group_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__NotExpressionRule__Group_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__NotExpressionRule__Group_1__0"


    // $ANTLR start "rule__NotExpressionRule__Group_1__0__Impl"
    // InternalDataDescriptionLanguage.g:3547:1: rule__NotExpressionRule__Group_1__0__Impl : ( () ) ;
    public final void rule__NotExpressionRule__Group_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3551:1: ( ( () ) )
            // InternalDataDescriptionLanguage.g:3552:1: ( () )
            {
            // InternalDataDescriptionLanguage.g:3552:1: ( () )
            // InternalDataDescriptionLanguage.g:3553:2: ()
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getNotExpressionRuleAccess().getNotExpressionAction_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:3554:2: ()
            // InternalDataDescriptionLanguage.g:3554:3: 
            {
            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getNotExpressionRuleAccess().getNotExpressionAction_1_0()); 
            }

            }


            }

        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__NotExpressionRule__Group_1__0__Impl"


    // $ANTLR start "rule__NotExpressionRule__Group_1__1"
    // InternalDataDescriptionLanguage.g:3562:1: rule__NotExpressionRule__Group_1__1 : rule__NotExpressionRule__Group_1__1__Impl rule__NotExpressionRule__Group_1__2 ;
    public final void rule__NotExpressionRule__Group_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3566:1: ( rule__NotExpressionRule__Group_1__1__Impl rule__NotExpressionRule__Group_1__2 )
            // InternalDataDescriptionLanguage.g:3567:2: rule__NotExpressionRule__Group_1__1__Impl rule__NotExpressionRule__Group_1__2
            {
            pushFollow(FOLLOW_30);
            rule__NotExpressionRule__Group_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__NotExpressionRule__Group_1__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__NotExpressionRule__Group_1__1"


    // $ANTLR start "rule__NotExpressionRule__Group_1__1__Impl"
    // InternalDataDescriptionLanguage.g:3574:1: rule__NotExpressionRule__Group_1__1__Impl : ( '!' ) ;
    public final void rule__NotExpressionRule__Group_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3578:1: ( ( '!' ) )
            // InternalDataDescriptionLanguage.g:3579:1: ( '!' )
            {
            // InternalDataDescriptionLanguage.g:3579:1: ( '!' )
            // InternalDataDescriptionLanguage.g:3580:2: '!'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getNotExpressionRuleAccess().getExclamationMarkKeyword_1_1()); 
            }
            match(input,52,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getNotExpressionRuleAccess().getExclamationMarkKeyword_1_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__NotExpressionRule__Group_1__1__Impl"


    // $ANTLR start "rule__NotExpressionRule__Group_1__2"
    // InternalDataDescriptionLanguage.g:3589:1: rule__NotExpressionRule__Group_1__2 : rule__NotExpressionRule__Group_1__2__Impl ;
    public final void rule__NotExpressionRule__Group_1__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3593:1: ( rule__NotExpressionRule__Group_1__2__Impl )
            // InternalDataDescriptionLanguage.g:3594:2: rule__NotExpressionRule__Group_1__2__Impl
            {
            pushFollow(FOLLOW_2);
            rule__NotExpressionRule__Group_1__2__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__NotExpressionRule__Group_1__2"


    // $ANTLR start "rule__NotExpressionRule__Group_1__2__Impl"
    // InternalDataDescriptionLanguage.g:3600:1: rule__NotExpressionRule__Group_1__2__Impl : ( ( rule__NotExpressionRule__OperandAssignment_1_2 ) ) ;
    public final void rule__NotExpressionRule__Group_1__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3604:1: ( ( ( rule__NotExpressionRule__OperandAssignment_1_2 ) ) )
            // InternalDataDescriptionLanguage.g:3605:1: ( ( rule__NotExpressionRule__OperandAssignment_1_2 ) )
            {
            // InternalDataDescriptionLanguage.g:3605:1: ( ( rule__NotExpressionRule__OperandAssignment_1_2 ) )
            // InternalDataDescriptionLanguage.g:3606:2: ( rule__NotExpressionRule__OperandAssignment_1_2 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getNotExpressionRuleAccess().getOperandAssignment_1_2()); 
            }
            // InternalDataDescriptionLanguage.g:3607:2: ( rule__NotExpressionRule__OperandAssignment_1_2 )
            // InternalDataDescriptionLanguage.g:3607:3: rule__NotExpressionRule__OperandAssignment_1_2
            {
            pushFollow(FOLLOW_2);
            rule__NotExpressionRule__OperandAssignment_1_2();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getNotExpressionRuleAccess().getOperandAssignment_1_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__NotExpressionRule__Group_1__2__Impl"


    // $ANTLR start "rule__ComparisonExpressionRule__Group__0"
    // InternalDataDescriptionLanguage.g:3616:1: rule__ComparisonExpressionRule__Group__0 : rule__ComparisonExpressionRule__Group__0__Impl rule__ComparisonExpressionRule__Group__1 ;
    public final void rule__ComparisonExpressionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3620:1: ( rule__ComparisonExpressionRule__Group__0__Impl rule__ComparisonExpressionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:3621:2: rule__ComparisonExpressionRule__Group__0__Impl rule__ComparisonExpressionRule__Group__1
            {
            pushFollow(FOLLOW_31);
            rule__ComparisonExpressionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__ComparisonExpressionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ComparisonExpressionRule__Group__0"


    // $ANTLR start "rule__ComparisonExpressionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:3628:1: rule__ComparisonExpressionRule__Group__0__Impl : ( ruleAddOrSubtractExpressionRule ) ;
    public final void rule__ComparisonExpressionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3632:1: ( ( ruleAddOrSubtractExpressionRule ) )
            // InternalDataDescriptionLanguage.g:3633:1: ( ruleAddOrSubtractExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:3633:1: ( ruleAddOrSubtractExpressionRule )
            // InternalDataDescriptionLanguage.g:3634:2: ruleAddOrSubtractExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getComparisonExpressionRuleAccess().getAddOrSubtractExpressionRuleParserRuleCall_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getComparisonExpressionRuleAccess().getAddOrSubtractExpressionRuleParserRuleCall_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ComparisonExpressionRule__Group__0__Impl"


    // $ANTLR start "rule__ComparisonExpressionRule__Group__1"
    // InternalDataDescriptionLanguage.g:3643:1: rule__ComparisonExpressionRule__Group__1 : rule__ComparisonExpressionRule__Group__1__Impl ;
    public final void rule__ComparisonExpressionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3647:1: ( rule__ComparisonExpressionRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:3648:2: rule__ComparisonExpressionRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__ComparisonExpressionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ComparisonExpressionRule__Group__1"


    // $ANTLR start "rule__ComparisonExpressionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:3654:1: rule__ComparisonExpressionRule__Group__1__Impl : ( ( rule__ComparisonExpressionRule__Group_1__0 )? ) ;
    public final void rule__ComparisonExpressionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3658:1: ( ( ( rule__ComparisonExpressionRule__Group_1__0 )? ) )
            // InternalDataDescriptionLanguage.g:3659:1: ( ( rule__ComparisonExpressionRule__Group_1__0 )? )
            {
            // InternalDataDescriptionLanguage.g:3659:1: ( ( rule__ComparisonExpressionRule__Group_1__0 )? )
            // InternalDataDescriptionLanguage.g:3660:2: ( rule__ComparisonExpressionRule__Group_1__0 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getComparisonExpressionRuleAccess().getGroup_1()); 
            }
            // InternalDataDescriptionLanguage.g:3661:2: ( rule__ComparisonExpressionRule__Group_1__0 )?
            int alt38=2;
            int LA38_0 = input.LA(1);

            if ( ((LA38_0>=26 && LA38_0<=31)) ) {
                alt38=1;
            }
            switch (alt38) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3661:3: rule__ComparisonExpressionRule__Group_1__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__ComparisonExpressionRule__Group_1__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getComparisonExpressionRuleAccess().getGroup_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ComparisonExpressionRule__Group__1__Impl"


    // $ANTLR start "rule__ComparisonExpressionRule__Group_1__0"
    // InternalDataDescriptionLanguage.g:3670:1: rule__ComparisonExpressionRule__Group_1__0 : rule__ComparisonExpressionRule__Group_1__0__Impl rule__ComparisonExpressionRule__Group_1__1 ;
    public final void rule__ComparisonExpressionRule__Group_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3674:1: ( rule__ComparisonExpressionRule__Group_1__0__Impl rule__ComparisonExpressionRule__Group_1__1 )
            // InternalDataDescriptionLanguage.g:3675:2: rule__ComparisonExpressionRule__Group_1__0__Impl rule__ComparisonExpressionRule__Group_1__1
            {
            pushFollow(FOLLOW_31);
            rule__ComparisonExpressionRule__Group_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__ComparisonExpressionRule__Group_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ComparisonExpressionRule__Group_1__0"


    // $ANTLR start "rule__ComparisonExpressionRule__Group_1__0__Impl"
    // InternalDataDescriptionLanguage.g:3682:1: rule__ComparisonExpressionRule__Group_1__0__Impl : ( () ) ;
    public final void rule__ComparisonExpressionRule__Group_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3686:1: ( ( () ) )
            // InternalDataDescriptionLanguage.g:3687:1: ( () )
            {
            // InternalDataDescriptionLanguage.g:3687:1: ( () )
            // InternalDataDescriptionLanguage.g:3688:2: ()
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getComparisonExpressionRuleAccess().getComparisonExpressionLeftOperandAction_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:3689:2: ()
            // InternalDataDescriptionLanguage.g:3689:3: 
            {
            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getComparisonExpressionRuleAccess().getComparisonExpressionLeftOperandAction_1_0()); 
            }

            }


            }

        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ComparisonExpressionRule__Group_1__0__Impl"


    // $ANTLR start "rule__ComparisonExpressionRule__Group_1__1"
    // InternalDataDescriptionLanguage.g:3697:1: rule__ComparisonExpressionRule__Group_1__1 : rule__ComparisonExpressionRule__Group_1__1__Impl ;
    public final void rule__ComparisonExpressionRule__Group_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3701:1: ( rule__ComparisonExpressionRule__Group_1__1__Impl )
            // InternalDataDescriptionLanguage.g:3702:2: rule__ComparisonExpressionRule__Group_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__ComparisonExpressionRule__Group_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ComparisonExpressionRule__Group_1__1"


    // $ANTLR start "rule__ComparisonExpressionRule__Group_1__1__Impl"
    // InternalDataDescriptionLanguage.g:3708:1: rule__ComparisonExpressionRule__Group_1__1__Impl : ( ( ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 ) ) ( ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 )* ) ) ;
    public final void rule__ComparisonExpressionRule__Group_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3712:1: ( ( ( ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 ) ) ( ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 )* ) ) )
            // InternalDataDescriptionLanguage.g:3713:1: ( ( ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 ) ) ( ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 )* ) )
            {
            // InternalDataDescriptionLanguage.g:3713:1: ( ( ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 ) ) ( ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 )* ) )
            // InternalDataDescriptionLanguage.g:3714:2: ( ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 ) ) ( ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 )* )
            {
            // InternalDataDescriptionLanguage.g:3714:2: ( ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 ) )
            // InternalDataDescriptionLanguage.g:3715:3: ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getComparisonExpressionRuleAccess().getComparisonAssignment_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3716:3: ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 )
            // InternalDataDescriptionLanguage.g:3716:4: rule__ComparisonExpressionRule__ComparisonAssignment_1_1
            {
            pushFollow(FOLLOW_32);
            rule__ComparisonExpressionRule__ComparisonAssignment_1_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getComparisonExpressionRuleAccess().getComparisonAssignment_1_1()); 
            }

            }

            // InternalDataDescriptionLanguage.g:3719:2: ( ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 )* )
            // InternalDataDescriptionLanguage.g:3720:3: ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getComparisonExpressionRuleAccess().getComparisonAssignment_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3721:3: ( rule__ComparisonExpressionRule__ComparisonAssignment_1_1 )*
            loop39:
            do {
                int alt39=2;
                int LA39_0 = input.LA(1);

                if ( ((LA39_0>=26 && LA39_0<=31)) ) {
                    alt39=1;
                }


                switch (alt39) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:3721:4: rule__ComparisonExpressionRule__ComparisonAssignment_1_1
            	    {
            	    pushFollow(FOLLOW_32);
            	    rule__ComparisonExpressionRule__ComparisonAssignment_1_1();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop39;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getComparisonExpressionRuleAccess().getComparisonAssignment_1_1()); 
            }

            }


            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ComparisonExpressionRule__Group_1__1__Impl"


    // $ANTLR start "rule__PartialComparisonExpressionRule__Group__0"
    // InternalDataDescriptionLanguage.g:3731:1: rule__PartialComparisonExpressionRule__Group__0 : rule__PartialComparisonExpressionRule__Group__0__Impl rule__PartialComparisonExpressionRule__Group__1 ;
    public final void rule__PartialComparisonExpressionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3735:1: ( rule__PartialComparisonExpressionRule__Group__0__Impl rule__PartialComparisonExpressionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:3736:2: rule__PartialComparisonExpressionRule__Group__0__Impl rule__PartialComparisonExpressionRule__Group__1
            {
            pushFollow(FOLLOW_30);
            rule__PartialComparisonExpressionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__PartialComparisonExpressionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PartialComparisonExpressionRule__Group__0"


    // $ANTLR start "rule__PartialComparisonExpressionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:3743:1: rule__PartialComparisonExpressionRule__Group__0__Impl : ( ( rule__PartialComparisonExpressionRule__OperatorAssignment_0 ) ) ;
    public final void rule__PartialComparisonExpressionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3747:1: ( ( ( rule__PartialComparisonExpressionRule__OperatorAssignment_0 ) ) )
            // InternalDataDescriptionLanguage.g:3748:1: ( ( rule__PartialComparisonExpressionRule__OperatorAssignment_0 ) )
            {
            // InternalDataDescriptionLanguage.g:3748:1: ( ( rule__PartialComparisonExpressionRule__OperatorAssignment_0 ) )
            // InternalDataDescriptionLanguage.g:3749:2: ( rule__PartialComparisonExpressionRule__OperatorAssignment_0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPartialComparisonExpressionRuleAccess().getOperatorAssignment_0()); 
            }
            // InternalDataDescriptionLanguage.g:3750:2: ( rule__PartialComparisonExpressionRule__OperatorAssignment_0 )
            // InternalDataDescriptionLanguage.g:3750:3: rule__PartialComparisonExpressionRule__OperatorAssignment_0
            {
            pushFollow(FOLLOW_2);
            rule__PartialComparisonExpressionRule__OperatorAssignment_0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getPartialComparisonExpressionRuleAccess().getOperatorAssignment_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PartialComparisonExpressionRule__Group__0__Impl"


    // $ANTLR start "rule__PartialComparisonExpressionRule__Group__1"
    // InternalDataDescriptionLanguage.g:3758:1: rule__PartialComparisonExpressionRule__Group__1 : rule__PartialComparisonExpressionRule__Group__1__Impl ;
    public final void rule__PartialComparisonExpressionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3762:1: ( rule__PartialComparisonExpressionRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:3763:2: rule__PartialComparisonExpressionRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__PartialComparisonExpressionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PartialComparisonExpressionRule__Group__1"


    // $ANTLR start "rule__PartialComparisonExpressionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:3769:1: rule__PartialComparisonExpressionRule__Group__1__Impl : ( ( rule__PartialComparisonExpressionRule__SubExpressionAssignment_1 ) ) ;
    public final void rule__PartialComparisonExpressionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3773:1: ( ( ( rule__PartialComparisonExpressionRule__SubExpressionAssignment_1 ) ) )
            // InternalDataDescriptionLanguage.g:3774:1: ( ( rule__PartialComparisonExpressionRule__SubExpressionAssignment_1 ) )
            {
            // InternalDataDescriptionLanguage.g:3774:1: ( ( rule__PartialComparisonExpressionRule__SubExpressionAssignment_1 ) )
            // InternalDataDescriptionLanguage.g:3775:2: ( rule__PartialComparisonExpressionRule__SubExpressionAssignment_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPartialComparisonExpressionRuleAccess().getSubExpressionAssignment_1()); 
            }
            // InternalDataDescriptionLanguage.g:3776:2: ( rule__PartialComparisonExpressionRule__SubExpressionAssignment_1 )
            // InternalDataDescriptionLanguage.g:3776:3: rule__PartialComparisonExpressionRule__SubExpressionAssignment_1
            {
            pushFollow(FOLLOW_2);
            rule__PartialComparisonExpressionRule__SubExpressionAssignment_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getPartialComparisonExpressionRuleAccess().getSubExpressionAssignment_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PartialComparisonExpressionRule__Group__1__Impl"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__Group__0"
    // InternalDataDescriptionLanguage.g:3785:1: rule__AddOrSubtractExpressionRule__Group__0 : rule__AddOrSubtractExpressionRule__Group__0__Impl rule__AddOrSubtractExpressionRule__Group__1 ;
    public final void rule__AddOrSubtractExpressionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3789:1: ( rule__AddOrSubtractExpressionRule__Group__0__Impl rule__AddOrSubtractExpressionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:3790:2: rule__AddOrSubtractExpressionRule__Group__0__Impl rule__AddOrSubtractExpressionRule__Group__1
            {
            pushFollow(FOLLOW_30);
            rule__AddOrSubtractExpressionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AddOrSubtractExpressionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__Group__0"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:3797:1: rule__AddOrSubtractExpressionRule__Group__0__Impl : ( ruleMultiplyDivideModuloExpressionRule ) ;
    public final void rule__AddOrSubtractExpressionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3801:1: ( ( ruleMultiplyDivideModuloExpressionRule ) )
            // InternalDataDescriptionLanguage.g:3802:1: ( ruleMultiplyDivideModuloExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:3802:1: ( ruleMultiplyDivideModuloExpressionRule )
            // InternalDataDescriptionLanguage.g:3803:2: ruleMultiplyDivideModuloExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAddOrSubtractExpressionRuleAccess().getMultiplyDivideModuloExpressionRuleParserRuleCall_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleMultiplyDivideModuloExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAddOrSubtractExpressionRuleAccess().getMultiplyDivideModuloExpressionRuleParserRuleCall_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__Group__0__Impl"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__Group__1"
    // InternalDataDescriptionLanguage.g:3812:1: rule__AddOrSubtractExpressionRule__Group__1 : rule__AddOrSubtractExpressionRule__Group__1__Impl ;
    public final void rule__AddOrSubtractExpressionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3816:1: ( rule__AddOrSubtractExpressionRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:3817:2: rule__AddOrSubtractExpressionRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__AddOrSubtractExpressionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__Group__1"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:3823:1: rule__AddOrSubtractExpressionRule__Group__1__Impl : ( ( rule__AddOrSubtractExpressionRule__Group_1__0 )? ) ;
    public final void rule__AddOrSubtractExpressionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3827:1: ( ( ( rule__AddOrSubtractExpressionRule__Group_1__0 )? ) )
            // InternalDataDescriptionLanguage.g:3828:1: ( ( rule__AddOrSubtractExpressionRule__Group_1__0 )? )
            {
            // InternalDataDescriptionLanguage.g:3828:1: ( ( rule__AddOrSubtractExpressionRule__Group_1__0 )? )
            // InternalDataDescriptionLanguage.g:3829:2: ( rule__AddOrSubtractExpressionRule__Group_1__0 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAddOrSubtractExpressionRuleAccess().getGroup_1()); 
            }
            // InternalDataDescriptionLanguage.g:3830:2: ( rule__AddOrSubtractExpressionRule__Group_1__0 )?
            int alt40=2;
            int LA40_0 = input.LA(1);

            if ( ((LA40_0>=32 && LA40_0<=33)) ) {
                alt40=1;
            }
            switch (alt40) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3830:3: rule__AddOrSubtractExpressionRule__Group_1__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__AddOrSubtractExpressionRule__Group_1__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAddOrSubtractExpressionRuleAccess().getGroup_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__Group__1__Impl"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__Group_1__0"
    // InternalDataDescriptionLanguage.g:3839:1: rule__AddOrSubtractExpressionRule__Group_1__0 : rule__AddOrSubtractExpressionRule__Group_1__0__Impl rule__AddOrSubtractExpressionRule__Group_1__1 ;
    public final void rule__AddOrSubtractExpressionRule__Group_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3843:1: ( rule__AddOrSubtractExpressionRule__Group_1__0__Impl rule__AddOrSubtractExpressionRule__Group_1__1 )
            // InternalDataDescriptionLanguage.g:3844:2: rule__AddOrSubtractExpressionRule__Group_1__0__Impl rule__AddOrSubtractExpressionRule__Group_1__1
            {
            pushFollow(FOLLOW_30);
            rule__AddOrSubtractExpressionRule__Group_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AddOrSubtractExpressionRule__Group_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__Group_1__0"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__Group_1__0__Impl"
    // InternalDataDescriptionLanguage.g:3851:1: rule__AddOrSubtractExpressionRule__Group_1__0__Impl : ( () ) ;
    public final void rule__AddOrSubtractExpressionRule__Group_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3855:1: ( ( () ) )
            // InternalDataDescriptionLanguage.g:3856:1: ( () )
            {
            // InternalDataDescriptionLanguage.g:3856:1: ( () )
            // InternalDataDescriptionLanguage.g:3857:2: ()
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAddOrSubtractExpressionRuleAccess().getAddOrSubtractExpressionLeftOperandAction_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:3858:2: ()
            // InternalDataDescriptionLanguage.g:3858:3: 
            {
            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAddOrSubtractExpressionRuleAccess().getAddOrSubtractExpressionLeftOperandAction_1_0()); 
            }

            }


            }

        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__Group_1__0__Impl"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__Group_1__1"
    // InternalDataDescriptionLanguage.g:3866:1: rule__AddOrSubtractExpressionRule__Group_1__1 : rule__AddOrSubtractExpressionRule__Group_1__1__Impl ;
    public final void rule__AddOrSubtractExpressionRule__Group_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3870:1: ( rule__AddOrSubtractExpressionRule__Group_1__1__Impl )
            // InternalDataDescriptionLanguage.g:3871:2: rule__AddOrSubtractExpressionRule__Group_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__AddOrSubtractExpressionRule__Group_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__Group_1__1"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__Group_1__1__Impl"
    // InternalDataDescriptionLanguage.g:3877:1: rule__AddOrSubtractExpressionRule__Group_1__1__Impl : ( ( ( rule__AddOrSubtractExpressionRule__Group_1_1__0 ) ) ( ( rule__AddOrSubtractExpressionRule__Group_1_1__0 )* ) ) ;
    public final void rule__AddOrSubtractExpressionRule__Group_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3881:1: ( ( ( ( rule__AddOrSubtractExpressionRule__Group_1_1__0 ) ) ( ( rule__AddOrSubtractExpressionRule__Group_1_1__0 )* ) ) )
            // InternalDataDescriptionLanguage.g:3882:1: ( ( ( rule__AddOrSubtractExpressionRule__Group_1_1__0 ) ) ( ( rule__AddOrSubtractExpressionRule__Group_1_1__0 )* ) )
            {
            // InternalDataDescriptionLanguage.g:3882:1: ( ( ( rule__AddOrSubtractExpressionRule__Group_1_1__0 ) ) ( ( rule__AddOrSubtractExpressionRule__Group_1_1__0 )* ) )
            // InternalDataDescriptionLanguage.g:3883:2: ( ( rule__AddOrSubtractExpressionRule__Group_1_1__0 ) ) ( ( rule__AddOrSubtractExpressionRule__Group_1_1__0 )* )
            {
            // InternalDataDescriptionLanguage.g:3883:2: ( ( rule__AddOrSubtractExpressionRule__Group_1_1__0 ) )
            // InternalDataDescriptionLanguage.g:3884:3: ( rule__AddOrSubtractExpressionRule__Group_1_1__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAddOrSubtractExpressionRuleAccess().getGroup_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3885:3: ( rule__AddOrSubtractExpressionRule__Group_1_1__0 )
            // InternalDataDescriptionLanguage.g:3885:4: rule__AddOrSubtractExpressionRule__Group_1_1__0
            {
            pushFollow(FOLLOW_33);
            rule__AddOrSubtractExpressionRule__Group_1_1__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAddOrSubtractExpressionRuleAccess().getGroup_1_1()); 
            }

            }

            // InternalDataDescriptionLanguage.g:3888:2: ( ( rule__AddOrSubtractExpressionRule__Group_1_1__0 )* )
            // InternalDataDescriptionLanguage.g:3889:3: ( rule__AddOrSubtractExpressionRule__Group_1_1__0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAddOrSubtractExpressionRuleAccess().getGroup_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3890:3: ( rule__AddOrSubtractExpressionRule__Group_1_1__0 )*
            loop41:
            do {
                int alt41=2;
                int LA41_0 = input.LA(1);

                if ( ((LA41_0>=32 && LA41_0<=33)) ) {
                    alt41=1;
                }


                switch (alt41) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:3890:4: rule__AddOrSubtractExpressionRule__Group_1_1__0
            	    {
            	    pushFollow(FOLLOW_33);
            	    rule__AddOrSubtractExpressionRule__Group_1_1__0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop41;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAddOrSubtractExpressionRuleAccess().getGroup_1_1()); 
            }

            }


            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__Group_1__1__Impl"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__Group_1_1__0"
    // InternalDataDescriptionLanguage.g:3900:1: rule__AddOrSubtractExpressionRule__Group_1_1__0 : rule__AddOrSubtractExpressionRule__Group_1_1__0__Impl rule__AddOrSubtractExpressionRule__Group_1_1__1 ;
    public final void rule__AddOrSubtractExpressionRule__Group_1_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3904:1: ( rule__AddOrSubtractExpressionRule__Group_1_1__0__Impl rule__AddOrSubtractExpressionRule__Group_1_1__1 )
            // InternalDataDescriptionLanguage.g:3905:2: rule__AddOrSubtractExpressionRule__Group_1_1__0__Impl rule__AddOrSubtractExpressionRule__Group_1_1__1
            {
            pushFollow(FOLLOW_30);
            rule__AddOrSubtractExpressionRule__Group_1_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AddOrSubtractExpressionRule__Group_1_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__Group_1_1__0"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__Group_1_1__0__Impl"
    // InternalDataDescriptionLanguage.g:3912:1: rule__AddOrSubtractExpressionRule__Group_1_1__0__Impl : ( ( rule__AddOrSubtractExpressionRule__OperatorsAssignment_1_1_0 ) ) ;
    public final void rule__AddOrSubtractExpressionRule__Group_1_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3916:1: ( ( ( rule__AddOrSubtractExpressionRule__OperatorsAssignment_1_1_0 ) ) )
            // InternalDataDescriptionLanguage.g:3917:1: ( ( rule__AddOrSubtractExpressionRule__OperatorsAssignment_1_1_0 ) )
            {
            // InternalDataDescriptionLanguage.g:3917:1: ( ( rule__AddOrSubtractExpressionRule__OperatorsAssignment_1_1_0 ) )
            // InternalDataDescriptionLanguage.g:3918:2: ( rule__AddOrSubtractExpressionRule__OperatorsAssignment_1_1_0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperatorsAssignment_1_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:3919:2: ( rule__AddOrSubtractExpressionRule__OperatorsAssignment_1_1_0 )
            // InternalDataDescriptionLanguage.g:3919:3: rule__AddOrSubtractExpressionRule__OperatorsAssignment_1_1_0
            {
            pushFollow(FOLLOW_2);
            rule__AddOrSubtractExpressionRule__OperatorsAssignment_1_1_0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperatorsAssignment_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__Group_1_1__0__Impl"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__Group_1_1__1"
    // InternalDataDescriptionLanguage.g:3927:1: rule__AddOrSubtractExpressionRule__Group_1_1__1 : rule__AddOrSubtractExpressionRule__Group_1_1__1__Impl ;
    public final void rule__AddOrSubtractExpressionRule__Group_1_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3931:1: ( rule__AddOrSubtractExpressionRule__Group_1_1__1__Impl )
            // InternalDataDescriptionLanguage.g:3932:2: rule__AddOrSubtractExpressionRule__Group_1_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__AddOrSubtractExpressionRule__Group_1_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__Group_1_1__1"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__Group_1_1__1__Impl"
    // InternalDataDescriptionLanguage.g:3938:1: rule__AddOrSubtractExpressionRule__Group_1_1__1__Impl : ( ( rule__AddOrSubtractExpressionRule__OperandsAssignment_1_1_1 ) ) ;
    public final void rule__AddOrSubtractExpressionRule__Group_1_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3942:1: ( ( ( rule__AddOrSubtractExpressionRule__OperandsAssignment_1_1_1 ) ) )
            // InternalDataDescriptionLanguage.g:3943:1: ( ( rule__AddOrSubtractExpressionRule__OperandsAssignment_1_1_1 ) )
            {
            // InternalDataDescriptionLanguage.g:3943:1: ( ( rule__AddOrSubtractExpressionRule__OperandsAssignment_1_1_1 ) )
            // InternalDataDescriptionLanguage.g:3944:2: ( rule__AddOrSubtractExpressionRule__OperandsAssignment_1_1_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperandsAssignment_1_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:3945:2: ( rule__AddOrSubtractExpressionRule__OperandsAssignment_1_1_1 )
            // InternalDataDescriptionLanguage.g:3945:3: rule__AddOrSubtractExpressionRule__OperandsAssignment_1_1_1
            {
            pushFollow(FOLLOW_2);
            rule__AddOrSubtractExpressionRule__OperandsAssignment_1_1_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperandsAssignment_1_1_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__Group_1_1__1__Impl"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__Group__0"
    // InternalDataDescriptionLanguage.g:3954:1: rule__MultiplyDivideModuloExpressionRule__Group__0 : rule__MultiplyDivideModuloExpressionRule__Group__0__Impl rule__MultiplyDivideModuloExpressionRule__Group__1 ;
    public final void rule__MultiplyDivideModuloExpressionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3958:1: ( rule__MultiplyDivideModuloExpressionRule__Group__0__Impl rule__MultiplyDivideModuloExpressionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:3959:2: rule__MultiplyDivideModuloExpressionRule__Group__0__Impl rule__MultiplyDivideModuloExpressionRule__Group__1
            {
            pushFollow(FOLLOW_34);
            rule__MultiplyDivideModuloExpressionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__MultiplyDivideModuloExpressionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__Group__0"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:3966:1: rule__MultiplyDivideModuloExpressionRule__Group__0__Impl : ( rulePowerOfExpressionRule ) ;
    public final void rule__MultiplyDivideModuloExpressionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3970:1: ( ( rulePowerOfExpressionRule ) )
            // InternalDataDescriptionLanguage.g:3971:1: ( rulePowerOfExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:3971:1: ( rulePowerOfExpressionRule )
            // InternalDataDescriptionLanguage.g:3972:2: rulePowerOfExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getPowerOfExpressionRuleParserRuleCall_0()); 
            }
            pushFollow(FOLLOW_2);
            rulePowerOfExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getPowerOfExpressionRuleParserRuleCall_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__Group__0__Impl"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__Group__1"
    // InternalDataDescriptionLanguage.g:3981:1: rule__MultiplyDivideModuloExpressionRule__Group__1 : rule__MultiplyDivideModuloExpressionRule__Group__1__Impl ;
    public final void rule__MultiplyDivideModuloExpressionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3985:1: ( rule__MultiplyDivideModuloExpressionRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:3986:2: rule__MultiplyDivideModuloExpressionRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__MultiplyDivideModuloExpressionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__Group__1"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:3992:1: rule__MultiplyDivideModuloExpressionRule__Group__1__Impl : ( ( rule__MultiplyDivideModuloExpressionRule__Group_1__0 )? ) ;
    public final void rule__MultiplyDivideModuloExpressionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:3996:1: ( ( ( rule__MultiplyDivideModuloExpressionRule__Group_1__0 )? ) )
            // InternalDataDescriptionLanguage.g:3997:1: ( ( rule__MultiplyDivideModuloExpressionRule__Group_1__0 )? )
            {
            // InternalDataDescriptionLanguage.g:3997:1: ( ( rule__MultiplyDivideModuloExpressionRule__Group_1__0 )? )
            // InternalDataDescriptionLanguage.g:3998:2: ( rule__MultiplyDivideModuloExpressionRule__Group_1__0 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getGroup_1()); 
            }
            // InternalDataDescriptionLanguage.g:3999:2: ( rule__MultiplyDivideModuloExpressionRule__Group_1__0 )?
            int alt42=2;
            int LA42_0 = input.LA(1);

            if ( ((LA42_0>=34 && LA42_0<=36)) ) {
                alt42=1;
            }
            switch (alt42) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3999:3: rule__MultiplyDivideModuloExpressionRule__Group_1__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__MultiplyDivideModuloExpressionRule__Group_1__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getGroup_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__Group__1__Impl"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__Group_1__0"
    // InternalDataDescriptionLanguage.g:4008:1: rule__MultiplyDivideModuloExpressionRule__Group_1__0 : rule__MultiplyDivideModuloExpressionRule__Group_1__0__Impl rule__MultiplyDivideModuloExpressionRule__Group_1__1 ;
    public final void rule__MultiplyDivideModuloExpressionRule__Group_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4012:1: ( rule__MultiplyDivideModuloExpressionRule__Group_1__0__Impl rule__MultiplyDivideModuloExpressionRule__Group_1__1 )
            // InternalDataDescriptionLanguage.g:4013:2: rule__MultiplyDivideModuloExpressionRule__Group_1__0__Impl rule__MultiplyDivideModuloExpressionRule__Group_1__1
            {
            pushFollow(FOLLOW_34);
            rule__MultiplyDivideModuloExpressionRule__Group_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__MultiplyDivideModuloExpressionRule__Group_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__Group_1__0"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__Group_1__0__Impl"
    // InternalDataDescriptionLanguage.g:4020:1: rule__MultiplyDivideModuloExpressionRule__Group_1__0__Impl : ( () ) ;
    public final void rule__MultiplyDivideModuloExpressionRule__Group_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4024:1: ( ( () ) )
            // InternalDataDescriptionLanguage.g:4025:1: ( () )
            {
            // InternalDataDescriptionLanguage.g:4025:1: ( () )
            // InternalDataDescriptionLanguage.g:4026:2: ()
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getMultiplyDivideModuloExpressionLeftOperandAction_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:4027:2: ()
            // InternalDataDescriptionLanguage.g:4027:3: 
            {
            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getMultiplyDivideModuloExpressionLeftOperandAction_1_0()); 
            }

            }


            }

        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__Group_1__0__Impl"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__Group_1__1"
    // InternalDataDescriptionLanguage.g:4035:1: rule__MultiplyDivideModuloExpressionRule__Group_1__1 : rule__MultiplyDivideModuloExpressionRule__Group_1__1__Impl ;
    public final void rule__MultiplyDivideModuloExpressionRule__Group_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4039:1: ( rule__MultiplyDivideModuloExpressionRule__Group_1__1__Impl )
            // InternalDataDescriptionLanguage.g:4040:2: rule__MultiplyDivideModuloExpressionRule__Group_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__MultiplyDivideModuloExpressionRule__Group_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__Group_1__1"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__Group_1__1__Impl"
    // InternalDataDescriptionLanguage.g:4046:1: rule__MultiplyDivideModuloExpressionRule__Group_1__1__Impl : ( ( ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 ) ) ( ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 )* ) ) ;
    public final void rule__MultiplyDivideModuloExpressionRule__Group_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4050:1: ( ( ( ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 ) ) ( ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 )* ) ) )
            // InternalDataDescriptionLanguage.g:4051:1: ( ( ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 ) ) ( ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 )* ) )
            {
            // InternalDataDescriptionLanguage.g:4051:1: ( ( ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 ) ) ( ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 )* ) )
            // InternalDataDescriptionLanguage.g:4052:2: ( ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 ) ) ( ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 )* )
            {
            // InternalDataDescriptionLanguage.g:4052:2: ( ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 ) )
            // InternalDataDescriptionLanguage.g:4053:3: ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getGroup_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:4054:3: ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 )
            // InternalDataDescriptionLanguage.g:4054:4: rule__MultiplyDivideModuloExpressionRule__Group_1_1__0
            {
            pushFollow(FOLLOW_35);
            rule__MultiplyDivideModuloExpressionRule__Group_1_1__0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getGroup_1_1()); 
            }

            }

            // InternalDataDescriptionLanguage.g:4057:2: ( ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 )* )
            // InternalDataDescriptionLanguage.g:4058:3: ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getGroup_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:4059:3: ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 )*
            loop43:
            do {
                int alt43=2;
                int LA43_0 = input.LA(1);

                if ( ((LA43_0>=34 && LA43_0<=36)) ) {
                    alt43=1;
                }


                switch (alt43) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:4059:4: rule__MultiplyDivideModuloExpressionRule__Group_1_1__0
            	    {
            	    pushFollow(FOLLOW_35);
            	    rule__MultiplyDivideModuloExpressionRule__Group_1_1__0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop43;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getGroup_1_1()); 
            }

            }


            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__Group_1__1__Impl"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__Group_1_1__0"
    // InternalDataDescriptionLanguage.g:4069:1: rule__MultiplyDivideModuloExpressionRule__Group_1_1__0 : rule__MultiplyDivideModuloExpressionRule__Group_1_1__0__Impl rule__MultiplyDivideModuloExpressionRule__Group_1_1__1 ;
    public final void rule__MultiplyDivideModuloExpressionRule__Group_1_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4073:1: ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__0__Impl rule__MultiplyDivideModuloExpressionRule__Group_1_1__1 )
            // InternalDataDescriptionLanguage.g:4074:2: rule__MultiplyDivideModuloExpressionRule__Group_1_1__0__Impl rule__MultiplyDivideModuloExpressionRule__Group_1_1__1
            {
            pushFollow(FOLLOW_30);
            rule__MultiplyDivideModuloExpressionRule__Group_1_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__MultiplyDivideModuloExpressionRule__Group_1_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__Group_1_1__0"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__Group_1_1__0__Impl"
    // InternalDataDescriptionLanguage.g:4081:1: rule__MultiplyDivideModuloExpressionRule__Group_1_1__0__Impl : ( ( rule__MultiplyDivideModuloExpressionRule__OperatorsAssignment_1_1_0 ) ) ;
    public final void rule__MultiplyDivideModuloExpressionRule__Group_1_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4085:1: ( ( ( rule__MultiplyDivideModuloExpressionRule__OperatorsAssignment_1_1_0 ) ) )
            // InternalDataDescriptionLanguage.g:4086:1: ( ( rule__MultiplyDivideModuloExpressionRule__OperatorsAssignment_1_1_0 ) )
            {
            // InternalDataDescriptionLanguage.g:4086:1: ( ( rule__MultiplyDivideModuloExpressionRule__OperatorsAssignment_1_1_0 ) )
            // InternalDataDescriptionLanguage.g:4087:2: ( rule__MultiplyDivideModuloExpressionRule__OperatorsAssignment_1_1_0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperatorsAssignment_1_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:4088:2: ( rule__MultiplyDivideModuloExpressionRule__OperatorsAssignment_1_1_0 )
            // InternalDataDescriptionLanguage.g:4088:3: rule__MultiplyDivideModuloExpressionRule__OperatorsAssignment_1_1_0
            {
            pushFollow(FOLLOW_2);
            rule__MultiplyDivideModuloExpressionRule__OperatorsAssignment_1_1_0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperatorsAssignment_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__Group_1_1__0__Impl"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__Group_1_1__1"
    // InternalDataDescriptionLanguage.g:4096:1: rule__MultiplyDivideModuloExpressionRule__Group_1_1__1 : rule__MultiplyDivideModuloExpressionRule__Group_1_1__1__Impl ;
    public final void rule__MultiplyDivideModuloExpressionRule__Group_1_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4100:1: ( rule__MultiplyDivideModuloExpressionRule__Group_1_1__1__Impl )
            // InternalDataDescriptionLanguage.g:4101:2: rule__MultiplyDivideModuloExpressionRule__Group_1_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__MultiplyDivideModuloExpressionRule__Group_1_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__Group_1_1__1"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__Group_1_1__1__Impl"
    // InternalDataDescriptionLanguage.g:4107:1: rule__MultiplyDivideModuloExpressionRule__Group_1_1__1__Impl : ( ( rule__MultiplyDivideModuloExpressionRule__OperandsAssignment_1_1_1 ) ) ;
    public final void rule__MultiplyDivideModuloExpressionRule__Group_1_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4111:1: ( ( ( rule__MultiplyDivideModuloExpressionRule__OperandsAssignment_1_1_1 ) ) )
            // InternalDataDescriptionLanguage.g:4112:1: ( ( rule__MultiplyDivideModuloExpressionRule__OperandsAssignment_1_1_1 ) )
            {
            // InternalDataDescriptionLanguage.g:4112:1: ( ( rule__MultiplyDivideModuloExpressionRule__OperandsAssignment_1_1_1 ) )
            // InternalDataDescriptionLanguage.g:4113:2: ( rule__MultiplyDivideModuloExpressionRule__OperandsAssignment_1_1_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperandsAssignment_1_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:4114:2: ( rule__MultiplyDivideModuloExpressionRule__OperandsAssignment_1_1_1 )
            // InternalDataDescriptionLanguage.g:4114:3: rule__MultiplyDivideModuloExpressionRule__OperandsAssignment_1_1_1
            {
            pushFollow(FOLLOW_2);
            rule__MultiplyDivideModuloExpressionRule__OperandsAssignment_1_1_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperandsAssignment_1_1_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__Group_1_1__1__Impl"


    // $ANTLR start "rule__PowerOfExpressionRule__Group__0"
    // InternalDataDescriptionLanguage.g:4123:1: rule__PowerOfExpressionRule__Group__0 : rule__PowerOfExpressionRule__Group__0__Impl rule__PowerOfExpressionRule__Group__1 ;
    public final void rule__PowerOfExpressionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4127:1: ( rule__PowerOfExpressionRule__Group__0__Impl rule__PowerOfExpressionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:4128:2: rule__PowerOfExpressionRule__Group__0__Impl rule__PowerOfExpressionRule__Group__1
            {
            pushFollow(FOLLOW_36);
            rule__PowerOfExpressionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__PowerOfExpressionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PowerOfExpressionRule__Group__0"


    // $ANTLR start "rule__PowerOfExpressionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:4135:1: rule__PowerOfExpressionRule__Group__0__Impl : ( ruleUnaryAddOrSubtractExpressionRule ) ;
    public final void rule__PowerOfExpressionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4139:1: ( ( ruleUnaryAddOrSubtractExpressionRule ) )
            // InternalDataDescriptionLanguage.g:4140:1: ( ruleUnaryAddOrSubtractExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:4140:1: ( ruleUnaryAddOrSubtractExpressionRule )
            // InternalDataDescriptionLanguage.g:4141:2: ruleUnaryAddOrSubtractExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPowerOfExpressionRuleAccess().getUnaryAddOrSubtractExpressionRuleParserRuleCall_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleUnaryAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPowerOfExpressionRuleAccess().getUnaryAddOrSubtractExpressionRuleParserRuleCall_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PowerOfExpressionRule__Group__0__Impl"


    // $ANTLR start "rule__PowerOfExpressionRule__Group__1"
    // InternalDataDescriptionLanguage.g:4150:1: rule__PowerOfExpressionRule__Group__1 : rule__PowerOfExpressionRule__Group__1__Impl ;
    public final void rule__PowerOfExpressionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4154:1: ( rule__PowerOfExpressionRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:4155:2: rule__PowerOfExpressionRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__PowerOfExpressionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PowerOfExpressionRule__Group__1"


    // $ANTLR start "rule__PowerOfExpressionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:4161:1: rule__PowerOfExpressionRule__Group__1__Impl : ( ( rule__PowerOfExpressionRule__Group_1__0 )? ) ;
    public final void rule__PowerOfExpressionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4165:1: ( ( ( rule__PowerOfExpressionRule__Group_1__0 )? ) )
            // InternalDataDescriptionLanguage.g:4166:1: ( ( rule__PowerOfExpressionRule__Group_1__0 )? )
            {
            // InternalDataDescriptionLanguage.g:4166:1: ( ( rule__PowerOfExpressionRule__Group_1__0 )? )
            // InternalDataDescriptionLanguage.g:4167:2: ( rule__PowerOfExpressionRule__Group_1__0 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPowerOfExpressionRuleAccess().getGroup_1()); 
            }
            // InternalDataDescriptionLanguage.g:4168:2: ( rule__PowerOfExpressionRule__Group_1__0 )?
            int alt44=2;
            int LA44_0 = input.LA(1);

            if ( (LA44_0==53) ) {
                alt44=1;
            }
            switch (alt44) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:4168:3: rule__PowerOfExpressionRule__Group_1__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__PowerOfExpressionRule__Group_1__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getPowerOfExpressionRuleAccess().getGroup_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PowerOfExpressionRule__Group__1__Impl"


    // $ANTLR start "rule__PowerOfExpressionRule__Group_1__0"
    // InternalDataDescriptionLanguage.g:4177:1: rule__PowerOfExpressionRule__Group_1__0 : rule__PowerOfExpressionRule__Group_1__0__Impl rule__PowerOfExpressionRule__Group_1__1 ;
    public final void rule__PowerOfExpressionRule__Group_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4181:1: ( rule__PowerOfExpressionRule__Group_1__0__Impl rule__PowerOfExpressionRule__Group_1__1 )
            // InternalDataDescriptionLanguage.g:4182:2: rule__PowerOfExpressionRule__Group_1__0__Impl rule__PowerOfExpressionRule__Group_1__1
            {
            pushFollow(FOLLOW_36);
            rule__PowerOfExpressionRule__Group_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__PowerOfExpressionRule__Group_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PowerOfExpressionRule__Group_1__0"


    // $ANTLR start "rule__PowerOfExpressionRule__Group_1__0__Impl"
    // InternalDataDescriptionLanguage.g:4189:1: rule__PowerOfExpressionRule__Group_1__0__Impl : ( () ) ;
    public final void rule__PowerOfExpressionRule__Group_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4193:1: ( ( () ) )
            // InternalDataDescriptionLanguage.g:4194:1: ( () )
            {
            // InternalDataDescriptionLanguage.g:4194:1: ( () )
            // InternalDataDescriptionLanguage.g:4195:2: ()
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPowerOfExpressionRuleAccess().getPowerOfExpressionLeftOperandAction_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:4196:2: ()
            // InternalDataDescriptionLanguage.g:4196:3: 
            {
            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getPowerOfExpressionRuleAccess().getPowerOfExpressionLeftOperandAction_1_0()); 
            }

            }


            }

        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PowerOfExpressionRule__Group_1__0__Impl"


    // $ANTLR start "rule__PowerOfExpressionRule__Group_1__1"
    // InternalDataDescriptionLanguage.g:4204:1: rule__PowerOfExpressionRule__Group_1__1 : rule__PowerOfExpressionRule__Group_1__1__Impl rule__PowerOfExpressionRule__Group_1__2 ;
    public final void rule__PowerOfExpressionRule__Group_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4208:1: ( rule__PowerOfExpressionRule__Group_1__1__Impl rule__PowerOfExpressionRule__Group_1__2 )
            // InternalDataDescriptionLanguage.g:4209:2: rule__PowerOfExpressionRule__Group_1__1__Impl rule__PowerOfExpressionRule__Group_1__2
            {
            pushFollow(FOLLOW_30);
            rule__PowerOfExpressionRule__Group_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__PowerOfExpressionRule__Group_1__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PowerOfExpressionRule__Group_1__1"


    // $ANTLR start "rule__PowerOfExpressionRule__Group_1__1__Impl"
    // InternalDataDescriptionLanguage.g:4216:1: rule__PowerOfExpressionRule__Group_1__1__Impl : ( '^' ) ;
    public final void rule__PowerOfExpressionRule__Group_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4220:1: ( ( '^' ) )
            // InternalDataDescriptionLanguage.g:4221:1: ( '^' )
            {
            // InternalDataDescriptionLanguage.g:4221:1: ( '^' )
            // InternalDataDescriptionLanguage.g:4222:2: '^'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPowerOfExpressionRuleAccess().getCircumflexAccentKeyword_1_1()); 
            }
            match(input,53,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPowerOfExpressionRuleAccess().getCircumflexAccentKeyword_1_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PowerOfExpressionRule__Group_1__1__Impl"


    // $ANTLR start "rule__PowerOfExpressionRule__Group_1__2"
    // InternalDataDescriptionLanguage.g:4231:1: rule__PowerOfExpressionRule__Group_1__2 : rule__PowerOfExpressionRule__Group_1__2__Impl ;
    public final void rule__PowerOfExpressionRule__Group_1__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4235:1: ( rule__PowerOfExpressionRule__Group_1__2__Impl )
            // InternalDataDescriptionLanguage.g:4236:2: rule__PowerOfExpressionRule__Group_1__2__Impl
            {
            pushFollow(FOLLOW_2);
            rule__PowerOfExpressionRule__Group_1__2__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PowerOfExpressionRule__Group_1__2"


    // $ANTLR start "rule__PowerOfExpressionRule__Group_1__2__Impl"
    // InternalDataDescriptionLanguage.g:4242:1: rule__PowerOfExpressionRule__Group_1__2__Impl : ( ( rule__PowerOfExpressionRule__RightOperandAssignment_1_2 ) ) ;
    public final void rule__PowerOfExpressionRule__Group_1__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4246:1: ( ( ( rule__PowerOfExpressionRule__RightOperandAssignment_1_2 ) ) )
            // InternalDataDescriptionLanguage.g:4247:1: ( ( rule__PowerOfExpressionRule__RightOperandAssignment_1_2 ) )
            {
            // InternalDataDescriptionLanguage.g:4247:1: ( ( rule__PowerOfExpressionRule__RightOperandAssignment_1_2 ) )
            // InternalDataDescriptionLanguage.g:4248:2: ( rule__PowerOfExpressionRule__RightOperandAssignment_1_2 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPowerOfExpressionRuleAccess().getRightOperandAssignment_1_2()); 
            }
            // InternalDataDescriptionLanguage.g:4249:2: ( rule__PowerOfExpressionRule__RightOperandAssignment_1_2 )
            // InternalDataDescriptionLanguage.g:4249:3: rule__PowerOfExpressionRule__RightOperandAssignment_1_2
            {
            pushFollow(FOLLOW_2);
            rule__PowerOfExpressionRule__RightOperandAssignment_1_2();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getPowerOfExpressionRuleAccess().getRightOperandAssignment_1_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PowerOfExpressionRule__Group_1__2__Impl"


    // $ANTLR start "rule__UnaryAddOrSubtractExpressionRule__Group_1__0"
    // InternalDataDescriptionLanguage.g:4258:1: rule__UnaryAddOrSubtractExpressionRule__Group_1__0 : rule__UnaryAddOrSubtractExpressionRule__Group_1__0__Impl rule__UnaryAddOrSubtractExpressionRule__Group_1__1 ;
    public final void rule__UnaryAddOrSubtractExpressionRule__Group_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4262:1: ( rule__UnaryAddOrSubtractExpressionRule__Group_1__0__Impl rule__UnaryAddOrSubtractExpressionRule__Group_1__1 )
            // InternalDataDescriptionLanguage.g:4263:2: rule__UnaryAddOrSubtractExpressionRule__Group_1__0__Impl rule__UnaryAddOrSubtractExpressionRule__Group_1__1
            {
            pushFollow(FOLLOW_30);
            rule__UnaryAddOrSubtractExpressionRule__Group_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__UnaryAddOrSubtractExpressionRule__Group_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UnaryAddOrSubtractExpressionRule__Group_1__0"


    // $ANTLR start "rule__UnaryAddOrSubtractExpressionRule__Group_1__0__Impl"
    // InternalDataDescriptionLanguage.g:4270:1: rule__UnaryAddOrSubtractExpressionRule__Group_1__0__Impl : ( () ) ;
    public final void rule__UnaryAddOrSubtractExpressionRule__Group_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4274:1: ( ( () ) )
            // InternalDataDescriptionLanguage.g:4275:1: ( () )
            {
            // InternalDataDescriptionLanguage.g:4275:1: ( () )
            // InternalDataDescriptionLanguage.g:4276:2: ()
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getUnaryAddOrSubtractExpressionAction_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:4277:2: ()
            // InternalDataDescriptionLanguage.g:4277:3: 
            {
            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getUnaryAddOrSubtractExpressionAction_1_0()); 
            }

            }


            }

        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UnaryAddOrSubtractExpressionRule__Group_1__0__Impl"


    // $ANTLR start "rule__UnaryAddOrSubtractExpressionRule__Group_1__1"
    // InternalDataDescriptionLanguage.g:4285:1: rule__UnaryAddOrSubtractExpressionRule__Group_1__1 : rule__UnaryAddOrSubtractExpressionRule__Group_1__1__Impl rule__UnaryAddOrSubtractExpressionRule__Group_1__2 ;
    public final void rule__UnaryAddOrSubtractExpressionRule__Group_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4289:1: ( rule__UnaryAddOrSubtractExpressionRule__Group_1__1__Impl rule__UnaryAddOrSubtractExpressionRule__Group_1__2 )
            // InternalDataDescriptionLanguage.g:4290:2: rule__UnaryAddOrSubtractExpressionRule__Group_1__1__Impl rule__UnaryAddOrSubtractExpressionRule__Group_1__2
            {
            pushFollow(FOLLOW_37);
            rule__UnaryAddOrSubtractExpressionRule__Group_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__UnaryAddOrSubtractExpressionRule__Group_1__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UnaryAddOrSubtractExpressionRule__Group_1__1"


    // $ANTLR start "rule__UnaryAddOrSubtractExpressionRule__Group_1__1__Impl"
    // InternalDataDescriptionLanguage.g:4297:1: rule__UnaryAddOrSubtractExpressionRule__Group_1__1__Impl : ( ( ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 ) ) ( ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 )* ) ) ;
    public final void rule__UnaryAddOrSubtractExpressionRule__Group_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4301:1: ( ( ( ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 ) ) ( ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 )* ) ) )
            // InternalDataDescriptionLanguage.g:4302:1: ( ( ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 ) ) ( ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 )* ) )
            {
            // InternalDataDescriptionLanguage.g:4302:1: ( ( ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 ) ) ( ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 )* ) )
            // InternalDataDescriptionLanguage.g:4303:2: ( ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 ) ) ( ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 )* )
            {
            // InternalDataDescriptionLanguage.g:4303:2: ( ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 ) )
            // InternalDataDescriptionLanguage.g:4304:3: ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getOperatorsAssignment_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:4305:3: ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 )
            // InternalDataDescriptionLanguage.g:4305:4: rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1
            {
            pushFollow(FOLLOW_33);
            rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getOperatorsAssignment_1_1()); 
            }

            }

            // InternalDataDescriptionLanguage.g:4308:2: ( ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 )* )
            // InternalDataDescriptionLanguage.g:4309:3: ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getOperatorsAssignment_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:4310:3: ( rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 )*
            loop45:
            do {
                int alt45=2;
                int LA45_0 = input.LA(1);

                if ( ((LA45_0>=32 && LA45_0<=33)) ) {
                    alt45=1;
                }


                switch (alt45) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:4310:4: rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1
            	    {
            	    pushFollow(FOLLOW_33);
            	    rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop45;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getOperatorsAssignment_1_1()); 
            }

            }


            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UnaryAddOrSubtractExpressionRule__Group_1__1__Impl"


    // $ANTLR start "rule__UnaryAddOrSubtractExpressionRule__Group_1__2"
    // InternalDataDescriptionLanguage.g:4319:1: rule__UnaryAddOrSubtractExpressionRule__Group_1__2 : rule__UnaryAddOrSubtractExpressionRule__Group_1__2__Impl ;
    public final void rule__UnaryAddOrSubtractExpressionRule__Group_1__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4323:1: ( rule__UnaryAddOrSubtractExpressionRule__Group_1__2__Impl )
            // InternalDataDescriptionLanguage.g:4324:2: rule__UnaryAddOrSubtractExpressionRule__Group_1__2__Impl
            {
            pushFollow(FOLLOW_2);
            rule__UnaryAddOrSubtractExpressionRule__Group_1__2__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UnaryAddOrSubtractExpressionRule__Group_1__2"


    // $ANTLR start "rule__UnaryAddOrSubtractExpressionRule__Group_1__2__Impl"
    // InternalDataDescriptionLanguage.g:4330:1: rule__UnaryAddOrSubtractExpressionRule__Group_1__2__Impl : ( ( rule__UnaryAddOrSubtractExpressionRule__SubExpressionAssignment_1_2 ) ) ;
    public final void rule__UnaryAddOrSubtractExpressionRule__Group_1__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4334:1: ( ( ( rule__UnaryAddOrSubtractExpressionRule__SubExpressionAssignment_1_2 ) ) )
            // InternalDataDescriptionLanguage.g:4335:1: ( ( rule__UnaryAddOrSubtractExpressionRule__SubExpressionAssignment_1_2 ) )
            {
            // InternalDataDescriptionLanguage.g:4335:1: ( ( rule__UnaryAddOrSubtractExpressionRule__SubExpressionAssignment_1_2 ) )
            // InternalDataDescriptionLanguage.g:4336:2: ( rule__UnaryAddOrSubtractExpressionRule__SubExpressionAssignment_1_2 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getSubExpressionAssignment_1_2()); 
            }
            // InternalDataDescriptionLanguage.g:4337:2: ( rule__UnaryAddOrSubtractExpressionRule__SubExpressionAssignment_1_2 )
            // InternalDataDescriptionLanguage.g:4337:3: rule__UnaryAddOrSubtractExpressionRule__SubExpressionAssignment_1_2
            {
            pushFollow(FOLLOW_2);
            rule__UnaryAddOrSubtractExpressionRule__SubExpressionAssignment_1_2();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getSubExpressionAssignment_1_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UnaryAddOrSubtractExpressionRule__Group_1__2__Impl"


    // $ANTLR start "rule__PrimaryExpressionRule__Group_3__0"
    // InternalDataDescriptionLanguage.g:4346:1: rule__PrimaryExpressionRule__Group_3__0 : rule__PrimaryExpressionRule__Group_3__0__Impl rule__PrimaryExpressionRule__Group_3__1 ;
    public final void rule__PrimaryExpressionRule__Group_3__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4350:1: ( rule__PrimaryExpressionRule__Group_3__0__Impl rule__PrimaryExpressionRule__Group_3__1 )
            // InternalDataDescriptionLanguage.g:4351:2: rule__PrimaryExpressionRule__Group_3__0__Impl rule__PrimaryExpressionRule__Group_3__1
            {
            pushFollow(FOLLOW_25);
            rule__PrimaryExpressionRule__Group_3__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__PrimaryExpressionRule__Group_3__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PrimaryExpressionRule__Group_3__0"


    // $ANTLR start "rule__PrimaryExpressionRule__Group_3__0__Impl"
    // InternalDataDescriptionLanguage.g:4358:1: rule__PrimaryExpressionRule__Group_3__0__Impl : ( '(' ) ;
    public final void rule__PrimaryExpressionRule__Group_3__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4362:1: ( ( '(' ) )
            // InternalDataDescriptionLanguage.g:4363:1: ( '(' )
            {
            // InternalDataDescriptionLanguage.g:4363:1: ( '(' )
            // InternalDataDescriptionLanguage.g:4364:2: '('
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPrimaryExpressionRuleAccess().getLeftParenthesisKeyword_3_0()); 
            }
            match(input,54,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPrimaryExpressionRuleAccess().getLeftParenthesisKeyword_3_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PrimaryExpressionRule__Group_3__0__Impl"


    // $ANTLR start "rule__PrimaryExpressionRule__Group_3__1"
    // InternalDataDescriptionLanguage.g:4373:1: rule__PrimaryExpressionRule__Group_3__1 : rule__PrimaryExpressionRule__Group_3__1__Impl rule__PrimaryExpressionRule__Group_3__2 ;
    public final void rule__PrimaryExpressionRule__Group_3__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4377:1: ( rule__PrimaryExpressionRule__Group_3__1__Impl rule__PrimaryExpressionRule__Group_3__2 )
            // InternalDataDescriptionLanguage.g:4378:2: rule__PrimaryExpressionRule__Group_3__1__Impl rule__PrimaryExpressionRule__Group_3__2
            {
            pushFollow(FOLLOW_38);
            rule__PrimaryExpressionRule__Group_3__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__PrimaryExpressionRule__Group_3__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PrimaryExpressionRule__Group_3__1"


    // $ANTLR start "rule__PrimaryExpressionRule__Group_3__1__Impl"
    // InternalDataDescriptionLanguage.g:4385:1: rule__PrimaryExpressionRule__Group_3__1__Impl : ( ruleExpressionRule ) ;
    public final void rule__PrimaryExpressionRule__Group_3__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4389:1: ( ( ruleExpressionRule ) )
            // InternalDataDescriptionLanguage.g:4390:1: ( ruleExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:4390:1: ( ruleExpressionRule )
            // InternalDataDescriptionLanguage.g:4391:2: ruleExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPrimaryExpressionRuleAccess().getExpressionRuleParserRuleCall_3_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPrimaryExpressionRuleAccess().getExpressionRuleParserRuleCall_3_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PrimaryExpressionRule__Group_3__1__Impl"


    // $ANTLR start "rule__PrimaryExpressionRule__Group_3__2"
    // InternalDataDescriptionLanguage.g:4400:1: rule__PrimaryExpressionRule__Group_3__2 : rule__PrimaryExpressionRule__Group_3__2__Impl ;
    public final void rule__PrimaryExpressionRule__Group_3__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4404:1: ( rule__PrimaryExpressionRule__Group_3__2__Impl )
            // InternalDataDescriptionLanguage.g:4405:2: rule__PrimaryExpressionRule__Group_3__2__Impl
            {
            pushFollow(FOLLOW_2);
            rule__PrimaryExpressionRule__Group_3__2__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PrimaryExpressionRule__Group_3__2"


    // $ANTLR start "rule__PrimaryExpressionRule__Group_3__2__Impl"
    // InternalDataDescriptionLanguage.g:4411:1: rule__PrimaryExpressionRule__Group_3__2__Impl : ( ')' ) ;
    public final void rule__PrimaryExpressionRule__Group_3__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4415:1: ( ( ')' ) )
            // InternalDataDescriptionLanguage.g:4416:1: ( ')' )
            {
            // InternalDataDescriptionLanguage.g:4416:1: ( ')' )
            // InternalDataDescriptionLanguage.g:4417:2: ')'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPrimaryExpressionRuleAccess().getRightParenthesisKeyword_3_2()); 
            }
            match(input,55,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPrimaryExpressionRuleAccess().getRightParenthesisKeyword_3_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PrimaryExpressionRule__Group_3__2__Impl"


    // $ANTLR start "rule__ArrayRule__Group__0"
    // InternalDataDescriptionLanguage.g:4427:1: rule__ArrayRule__Group__0 : rule__ArrayRule__Group__0__Impl rule__ArrayRule__Group__1 ;
    public final void rule__ArrayRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4431:1: ( rule__ArrayRule__Group__0__Impl rule__ArrayRule__Group__1 )
            // InternalDataDescriptionLanguage.g:4432:2: rule__ArrayRule__Group__0__Impl rule__ArrayRule__Group__1
            {
            pushFollow(FOLLOW_39);
            rule__ArrayRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__ArrayRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group__0"


    // $ANTLR start "rule__ArrayRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:4439:1: rule__ArrayRule__Group__0__Impl : ( () ) ;
    public final void rule__ArrayRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4443:1: ( ( () ) )
            // InternalDataDescriptionLanguage.g:4444:1: ( () )
            {
            // InternalDataDescriptionLanguage.g:4444:1: ( () )
            // InternalDataDescriptionLanguage.g:4445:2: ()
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getArrayRuleAccess().getArrayAction_0()); 
            }
            // InternalDataDescriptionLanguage.g:4446:2: ()
            // InternalDataDescriptionLanguage.g:4446:3: 
            {
            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getArrayRuleAccess().getArrayAction_0()); 
            }

            }


            }

        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group__0__Impl"


    // $ANTLR start "rule__ArrayRule__Group__1"
    // InternalDataDescriptionLanguage.g:4454:1: rule__ArrayRule__Group__1 : rule__ArrayRule__Group__1__Impl rule__ArrayRule__Group__2 ;
    public final void rule__ArrayRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4458:1: ( rule__ArrayRule__Group__1__Impl rule__ArrayRule__Group__2 )
            // InternalDataDescriptionLanguage.g:4459:2: rule__ArrayRule__Group__1__Impl rule__ArrayRule__Group__2
            {
            pushFollow(FOLLOW_40);
            rule__ArrayRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__ArrayRule__Group__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group__1"


    // $ANTLR start "rule__ArrayRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:4466:1: rule__ArrayRule__Group__1__Impl : ( '[' ) ;
    public final void rule__ArrayRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4470:1: ( ( '[' ) )
            // InternalDataDescriptionLanguage.g:4471:1: ( '[' )
            {
            // InternalDataDescriptionLanguage.g:4471:1: ( '[' )
            // InternalDataDescriptionLanguage.g:4472:2: '['
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getArrayRuleAccess().getLeftSquareBracketKeyword_1()); 
            }
            match(input,56,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getArrayRuleAccess().getLeftSquareBracketKeyword_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group__1__Impl"


    // $ANTLR start "rule__ArrayRule__Group__2"
    // InternalDataDescriptionLanguage.g:4481:1: rule__ArrayRule__Group__2 : rule__ArrayRule__Group__2__Impl rule__ArrayRule__Group__3 ;
    public final void rule__ArrayRule__Group__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4485:1: ( rule__ArrayRule__Group__2__Impl rule__ArrayRule__Group__3 )
            // InternalDataDescriptionLanguage.g:4486:2: rule__ArrayRule__Group__2__Impl rule__ArrayRule__Group__3
            {
            pushFollow(FOLLOW_40);
            rule__ArrayRule__Group__2__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__ArrayRule__Group__3();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group__2"


    // $ANTLR start "rule__ArrayRule__Group__2__Impl"
    // InternalDataDescriptionLanguage.g:4493:1: rule__ArrayRule__Group__2__Impl : ( ( rule__ArrayRule__Group_2__0 )? ) ;
    public final void rule__ArrayRule__Group__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4497:1: ( ( ( rule__ArrayRule__Group_2__0 )? ) )
            // InternalDataDescriptionLanguage.g:4498:1: ( ( rule__ArrayRule__Group_2__0 )? )
            {
            // InternalDataDescriptionLanguage.g:4498:1: ( ( rule__ArrayRule__Group_2__0 )? )
            // InternalDataDescriptionLanguage.g:4499:2: ( rule__ArrayRule__Group_2__0 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getArrayRuleAccess().getGroup_2()); 
            }
            // InternalDataDescriptionLanguage.g:4500:2: ( rule__ArrayRule__Group_2__0 )?
            int alt46=2;
            int LA46_0 = input.LA(1);

            if ( ((LA46_0>=RULE_ID && LA46_0<=RULE_INT)||LA46_0==17||(LA46_0>=32 && LA46_0<=33)||LA46_0==42||LA46_0==48||LA46_0==52||LA46_0==54||LA46_0==56||(LA46_0>=59 && LA46_0<=60)||LA46_0==66) ) {
                alt46=1;
            }
            switch (alt46) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:4500:3: rule__ArrayRule__Group_2__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__ArrayRule__Group_2__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getArrayRuleAccess().getGroup_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group__2__Impl"


    // $ANTLR start "rule__ArrayRule__Group__3"
    // InternalDataDescriptionLanguage.g:4508:1: rule__ArrayRule__Group__3 : rule__ArrayRule__Group__3__Impl ;
    public final void rule__ArrayRule__Group__3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4512:1: ( rule__ArrayRule__Group__3__Impl )
            // InternalDataDescriptionLanguage.g:4513:2: rule__ArrayRule__Group__3__Impl
            {
            pushFollow(FOLLOW_2);
            rule__ArrayRule__Group__3__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group__3"


    // $ANTLR start "rule__ArrayRule__Group__3__Impl"
    // InternalDataDescriptionLanguage.g:4519:1: rule__ArrayRule__Group__3__Impl : ( ']' ) ;
    public final void rule__ArrayRule__Group__3__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4523:1: ( ( ']' ) )
            // InternalDataDescriptionLanguage.g:4524:1: ( ']' )
            {
            // InternalDataDescriptionLanguage.g:4524:1: ( ']' )
            // InternalDataDescriptionLanguage.g:4525:2: ']'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getArrayRuleAccess().getRightSquareBracketKeyword_3()); 
            }
            match(input,57,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getArrayRuleAccess().getRightSquareBracketKeyword_3()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group__3__Impl"


    // $ANTLR start "rule__ArrayRule__Group_2__0"
    // InternalDataDescriptionLanguage.g:4535:1: rule__ArrayRule__Group_2__0 : rule__ArrayRule__Group_2__0__Impl rule__ArrayRule__Group_2__1 ;
    public final void rule__ArrayRule__Group_2__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4539:1: ( rule__ArrayRule__Group_2__0__Impl rule__ArrayRule__Group_2__1 )
            // InternalDataDescriptionLanguage.g:4540:2: rule__ArrayRule__Group_2__0__Impl rule__ArrayRule__Group_2__1
            {
            pushFollow(FOLLOW_41);
            rule__ArrayRule__Group_2__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__ArrayRule__Group_2__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group_2__0"


    // $ANTLR start "rule__ArrayRule__Group_2__0__Impl"
    // InternalDataDescriptionLanguage.g:4547:1: rule__ArrayRule__Group_2__0__Impl : ( ( rule__ArrayRule__ValuesAssignment_2_0 ) ) ;
    public final void rule__ArrayRule__Group_2__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4551:1: ( ( ( rule__ArrayRule__ValuesAssignment_2_0 ) ) )
            // InternalDataDescriptionLanguage.g:4552:1: ( ( rule__ArrayRule__ValuesAssignment_2_0 ) )
            {
            // InternalDataDescriptionLanguage.g:4552:1: ( ( rule__ArrayRule__ValuesAssignment_2_0 ) )
            // InternalDataDescriptionLanguage.g:4553:2: ( rule__ArrayRule__ValuesAssignment_2_0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getArrayRuleAccess().getValuesAssignment_2_0()); 
            }
            // InternalDataDescriptionLanguage.g:4554:2: ( rule__ArrayRule__ValuesAssignment_2_0 )
            // InternalDataDescriptionLanguage.g:4554:3: rule__ArrayRule__ValuesAssignment_2_0
            {
            pushFollow(FOLLOW_2);
            rule__ArrayRule__ValuesAssignment_2_0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getArrayRuleAccess().getValuesAssignment_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group_2__0__Impl"


    // $ANTLR start "rule__ArrayRule__Group_2__1"
    // InternalDataDescriptionLanguage.g:4562:1: rule__ArrayRule__Group_2__1 : rule__ArrayRule__Group_2__1__Impl ;
    public final void rule__ArrayRule__Group_2__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4566:1: ( rule__ArrayRule__Group_2__1__Impl )
            // InternalDataDescriptionLanguage.g:4567:2: rule__ArrayRule__Group_2__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__ArrayRule__Group_2__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group_2__1"


    // $ANTLR start "rule__ArrayRule__Group_2__1__Impl"
    // InternalDataDescriptionLanguage.g:4573:1: rule__ArrayRule__Group_2__1__Impl : ( ( rule__ArrayRule__Group_2_1__0 )* ) ;
    public final void rule__ArrayRule__Group_2__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4577:1: ( ( ( rule__ArrayRule__Group_2_1__0 )* ) )
            // InternalDataDescriptionLanguage.g:4578:1: ( ( rule__ArrayRule__Group_2_1__0 )* )
            {
            // InternalDataDescriptionLanguage.g:4578:1: ( ( rule__ArrayRule__Group_2_1__0 )* )
            // InternalDataDescriptionLanguage.g:4579:2: ( rule__ArrayRule__Group_2_1__0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getArrayRuleAccess().getGroup_2_1()); 
            }
            // InternalDataDescriptionLanguage.g:4580:2: ( rule__ArrayRule__Group_2_1__0 )*
            loop47:
            do {
                int alt47=2;
                int LA47_0 = input.LA(1);

                if ( (LA47_0==58) ) {
                    alt47=1;
                }


                switch (alt47) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:4580:3: rule__ArrayRule__Group_2_1__0
            	    {
            	    pushFollow(FOLLOW_42);
            	    rule__ArrayRule__Group_2_1__0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop47;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getArrayRuleAccess().getGroup_2_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group_2__1__Impl"


    // $ANTLR start "rule__ArrayRule__Group_2_1__0"
    // InternalDataDescriptionLanguage.g:4589:1: rule__ArrayRule__Group_2_1__0 : rule__ArrayRule__Group_2_1__0__Impl rule__ArrayRule__Group_2_1__1 ;
    public final void rule__ArrayRule__Group_2_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4593:1: ( rule__ArrayRule__Group_2_1__0__Impl rule__ArrayRule__Group_2_1__1 )
            // InternalDataDescriptionLanguage.g:4594:2: rule__ArrayRule__Group_2_1__0__Impl rule__ArrayRule__Group_2_1__1
            {
            pushFollow(FOLLOW_25);
            rule__ArrayRule__Group_2_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__ArrayRule__Group_2_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group_2_1__0"


    // $ANTLR start "rule__ArrayRule__Group_2_1__0__Impl"
    // InternalDataDescriptionLanguage.g:4601:1: rule__ArrayRule__Group_2_1__0__Impl : ( ',' ) ;
    public final void rule__ArrayRule__Group_2_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4605:1: ( ( ',' ) )
            // InternalDataDescriptionLanguage.g:4606:1: ( ',' )
            {
            // InternalDataDescriptionLanguage.g:4606:1: ( ',' )
            // InternalDataDescriptionLanguage.g:4607:2: ','
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getArrayRuleAccess().getCommaKeyword_2_1_0()); 
            }
            match(input,58,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getArrayRuleAccess().getCommaKeyword_2_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group_2_1__0__Impl"


    // $ANTLR start "rule__ArrayRule__Group_2_1__1"
    // InternalDataDescriptionLanguage.g:4616:1: rule__ArrayRule__Group_2_1__1 : rule__ArrayRule__Group_2_1__1__Impl ;
    public final void rule__ArrayRule__Group_2_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4620:1: ( rule__ArrayRule__Group_2_1__1__Impl )
            // InternalDataDescriptionLanguage.g:4621:2: rule__ArrayRule__Group_2_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__ArrayRule__Group_2_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group_2_1__1"


    // $ANTLR start "rule__ArrayRule__Group_2_1__1__Impl"
    // InternalDataDescriptionLanguage.g:4627:1: rule__ArrayRule__Group_2_1__1__Impl : ( ( rule__ArrayRule__ValuesAssignment_2_1_1 ) ) ;
    public final void rule__ArrayRule__Group_2_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4631:1: ( ( ( rule__ArrayRule__ValuesAssignment_2_1_1 ) ) )
            // InternalDataDescriptionLanguage.g:4632:1: ( ( rule__ArrayRule__ValuesAssignment_2_1_1 ) )
            {
            // InternalDataDescriptionLanguage.g:4632:1: ( ( rule__ArrayRule__ValuesAssignment_2_1_1 ) )
            // InternalDataDescriptionLanguage.g:4633:2: ( rule__ArrayRule__ValuesAssignment_2_1_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getArrayRuleAccess().getValuesAssignment_2_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:4634:2: ( rule__ArrayRule__ValuesAssignment_2_1_1 )
            // InternalDataDescriptionLanguage.g:4634:3: rule__ArrayRule__ValuesAssignment_2_1_1
            {
            pushFollow(FOLLOW_2);
            rule__ArrayRule__ValuesAssignment_2_1_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getArrayRuleAccess().getValuesAssignment_2_1_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__Group_2_1__1__Impl"


    // $ANTLR start "rule__PathExpressionRule__Group__0"
    // InternalDataDescriptionLanguage.g:4643:1: rule__PathExpressionRule__Group__0 : rule__PathExpressionRule__Group__0__Impl rule__PathExpressionRule__Group__1 ;
    public final void rule__PathExpressionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4647:1: ( rule__PathExpressionRule__Group__0__Impl rule__PathExpressionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:4648:2: rule__PathExpressionRule__Group__0__Impl rule__PathExpressionRule__Group__1
            {
            pushFollow(FOLLOW_43);
            rule__PathExpressionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__PathExpressionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PathExpressionRule__Group__0"


    // $ANTLR start "rule__PathExpressionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:4655:1: rule__PathExpressionRule__Group__0__Impl : ( 'path' ) ;
    public final void rule__PathExpressionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4659:1: ( ( 'path' ) )
            // InternalDataDescriptionLanguage.g:4660:1: ( 'path' )
            {
            // InternalDataDescriptionLanguage.g:4660:1: ( 'path' )
            // InternalDataDescriptionLanguage.g:4661:2: 'path'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPathExpressionRuleAccess().getPathKeyword_0()); 
            }
            match(input,59,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPathExpressionRuleAccess().getPathKeyword_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PathExpressionRule__Group__0__Impl"


    // $ANTLR start "rule__PathExpressionRule__Group__1"
    // InternalDataDescriptionLanguage.g:4670:1: rule__PathExpressionRule__Group__1 : rule__PathExpressionRule__Group__1__Impl ;
    public final void rule__PathExpressionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4674:1: ( rule__PathExpressionRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:4675:2: rule__PathExpressionRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__PathExpressionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PathExpressionRule__Group__1"


    // $ANTLR start "rule__PathExpressionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:4681:1: rule__PathExpressionRule__Group__1__Impl : ( ( rule__PathExpressionRule__PathAssignment_1 ) ) ;
    public final void rule__PathExpressionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4685:1: ( ( ( rule__PathExpressionRule__PathAssignment_1 ) ) )
            // InternalDataDescriptionLanguage.g:4686:1: ( ( rule__PathExpressionRule__PathAssignment_1 ) )
            {
            // InternalDataDescriptionLanguage.g:4686:1: ( ( rule__PathExpressionRule__PathAssignment_1 ) )
            // InternalDataDescriptionLanguage.g:4687:2: ( rule__PathExpressionRule__PathAssignment_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPathExpressionRuleAccess().getPathAssignment_1()); 
            }
            // InternalDataDescriptionLanguage.g:4688:2: ( rule__PathExpressionRule__PathAssignment_1 )
            // InternalDataDescriptionLanguage.g:4688:3: rule__PathExpressionRule__PathAssignment_1
            {
            pushFollow(FOLLOW_2);
            rule__PathExpressionRule__PathAssignment_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getPathExpressionRuleAccess().getPathAssignment_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PathExpressionRule__Group__1__Impl"


    // $ANTLR start "rule__CallRule__Group__0"
    // InternalDataDescriptionLanguage.g:4697:1: rule__CallRule__Group__0 : rule__CallRule__Group__0__Impl rule__CallRule__Group__1 ;
    public final void rule__CallRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4701:1: ( rule__CallRule__Group__0__Impl rule__CallRule__Group__1 )
            // InternalDataDescriptionLanguage.g:4702:2: rule__CallRule__Group__0__Impl rule__CallRule__Group__1
            {
            pushFollow(FOLLOW_44);
            rule__CallRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__CallRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group__0"


    // $ANTLR start "rule__CallRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:4709:1: rule__CallRule__Group__0__Impl : ( ( rule__CallRule__FunctionAssignment_0 ) ) ;
    public final void rule__CallRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4713:1: ( ( ( rule__CallRule__FunctionAssignment_0 ) ) )
            // InternalDataDescriptionLanguage.g:4714:1: ( ( rule__CallRule__FunctionAssignment_0 ) )
            {
            // InternalDataDescriptionLanguage.g:4714:1: ( ( rule__CallRule__FunctionAssignment_0 ) )
            // InternalDataDescriptionLanguage.g:4715:2: ( rule__CallRule__FunctionAssignment_0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getFunctionAssignment_0()); 
            }
            // InternalDataDescriptionLanguage.g:4716:2: ( rule__CallRule__FunctionAssignment_0 )
            // InternalDataDescriptionLanguage.g:4716:3: rule__CallRule__FunctionAssignment_0
            {
            pushFollow(FOLLOW_2);
            rule__CallRule__FunctionAssignment_0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getFunctionAssignment_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group__0__Impl"


    // $ANTLR start "rule__CallRule__Group__1"
    // InternalDataDescriptionLanguage.g:4724:1: rule__CallRule__Group__1 : rule__CallRule__Group__1__Impl rule__CallRule__Group__2 ;
    public final void rule__CallRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4728:1: ( rule__CallRule__Group__1__Impl rule__CallRule__Group__2 )
            // InternalDataDescriptionLanguage.g:4729:2: rule__CallRule__Group__1__Impl rule__CallRule__Group__2
            {
            pushFollow(FOLLOW_45);
            rule__CallRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__CallRule__Group__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group__1"


    // $ANTLR start "rule__CallRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:4736:1: rule__CallRule__Group__1__Impl : ( '(' ) ;
    public final void rule__CallRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4740:1: ( ( '(' ) )
            // InternalDataDescriptionLanguage.g:4741:1: ( '(' )
            {
            // InternalDataDescriptionLanguage.g:4741:1: ( '(' )
            // InternalDataDescriptionLanguage.g:4742:2: '('
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getLeftParenthesisKeyword_1()); 
            }
            match(input,54,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getLeftParenthesisKeyword_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group__1__Impl"


    // $ANTLR start "rule__CallRule__Group__2"
    // InternalDataDescriptionLanguage.g:4751:1: rule__CallRule__Group__2 : rule__CallRule__Group__2__Impl rule__CallRule__Group__3 ;
    public final void rule__CallRule__Group__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4755:1: ( rule__CallRule__Group__2__Impl rule__CallRule__Group__3 )
            // InternalDataDescriptionLanguage.g:4756:2: rule__CallRule__Group__2__Impl rule__CallRule__Group__3
            {
            pushFollow(FOLLOW_45);
            rule__CallRule__Group__2__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__CallRule__Group__3();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group__2"


    // $ANTLR start "rule__CallRule__Group__2__Impl"
    // InternalDataDescriptionLanguage.g:4763:1: rule__CallRule__Group__2__Impl : ( ( rule__CallRule__Group_2__0 )? ) ;
    public final void rule__CallRule__Group__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4767:1: ( ( ( rule__CallRule__Group_2__0 )? ) )
            // InternalDataDescriptionLanguage.g:4768:1: ( ( rule__CallRule__Group_2__0 )? )
            {
            // InternalDataDescriptionLanguage.g:4768:1: ( ( rule__CallRule__Group_2__0 )? )
            // InternalDataDescriptionLanguage.g:4769:2: ( rule__CallRule__Group_2__0 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getGroup_2()); 
            }
            // InternalDataDescriptionLanguage.g:4770:2: ( rule__CallRule__Group_2__0 )?
            int alt48=2;
            int LA48_0 = input.LA(1);

            if ( ((LA48_0>=RULE_ID && LA48_0<=RULE_INT)||LA48_0==17||(LA48_0>=32 && LA48_0<=33)||LA48_0==42||LA48_0==48||LA48_0==52||LA48_0==54||LA48_0==56||(LA48_0>=59 && LA48_0<=60)||LA48_0==66) ) {
                alt48=1;
            }
            switch (alt48) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:4770:3: rule__CallRule__Group_2__0
                    {
                    pushFollow(FOLLOW_2);
                    rule__CallRule__Group_2__0();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getGroup_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group__2__Impl"


    // $ANTLR start "rule__CallRule__Group__3"
    // InternalDataDescriptionLanguage.g:4778:1: rule__CallRule__Group__3 : rule__CallRule__Group__3__Impl ;
    public final void rule__CallRule__Group__3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4782:1: ( rule__CallRule__Group__3__Impl )
            // InternalDataDescriptionLanguage.g:4783:2: rule__CallRule__Group__3__Impl
            {
            pushFollow(FOLLOW_2);
            rule__CallRule__Group__3__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group__3"


    // $ANTLR start "rule__CallRule__Group__3__Impl"
    // InternalDataDescriptionLanguage.g:4789:1: rule__CallRule__Group__3__Impl : ( ')' ) ;
    public final void rule__CallRule__Group__3__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4793:1: ( ( ')' ) )
            // InternalDataDescriptionLanguage.g:4794:1: ( ')' )
            {
            // InternalDataDescriptionLanguage.g:4794:1: ( ')' )
            // InternalDataDescriptionLanguage.g:4795:2: ')'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getRightParenthesisKeyword_3()); 
            }
            match(input,55,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getRightParenthesisKeyword_3()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group__3__Impl"


    // $ANTLR start "rule__CallRule__Group_2__0"
    // InternalDataDescriptionLanguage.g:4805:1: rule__CallRule__Group_2__0 : rule__CallRule__Group_2__0__Impl rule__CallRule__Group_2__1 ;
    public final void rule__CallRule__Group_2__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4809:1: ( rule__CallRule__Group_2__0__Impl rule__CallRule__Group_2__1 )
            // InternalDataDescriptionLanguage.g:4810:2: rule__CallRule__Group_2__0__Impl rule__CallRule__Group_2__1
            {
            pushFollow(FOLLOW_41);
            rule__CallRule__Group_2__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__CallRule__Group_2__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group_2__0"


    // $ANTLR start "rule__CallRule__Group_2__0__Impl"
    // InternalDataDescriptionLanguage.g:4817:1: rule__CallRule__Group_2__0__Impl : ( ( rule__CallRule__ParametersAssignment_2_0 ) ) ;
    public final void rule__CallRule__Group_2__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4821:1: ( ( ( rule__CallRule__ParametersAssignment_2_0 ) ) )
            // InternalDataDescriptionLanguage.g:4822:1: ( ( rule__CallRule__ParametersAssignment_2_0 ) )
            {
            // InternalDataDescriptionLanguage.g:4822:1: ( ( rule__CallRule__ParametersAssignment_2_0 ) )
            // InternalDataDescriptionLanguage.g:4823:2: ( rule__CallRule__ParametersAssignment_2_0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getParametersAssignment_2_0()); 
            }
            // InternalDataDescriptionLanguage.g:4824:2: ( rule__CallRule__ParametersAssignment_2_0 )
            // InternalDataDescriptionLanguage.g:4824:3: rule__CallRule__ParametersAssignment_2_0
            {
            pushFollow(FOLLOW_2);
            rule__CallRule__ParametersAssignment_2_0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getParametersAssignment_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group_2__0__Impl"


    // $ANTLR start "rule__CallRule__Group_2__1"
    // InternalDataDescriptionLanguage.g:4832:1: rule__CallRule__Group_2__1 : rule__CallRule__Group_2__1__Impl ;
    public final void rule__CallRule__Group_2__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4836:1: ( rule__CallRule__Group_2__1__Impl )
            // InternalDataDescriptionLanguage.g:4837:2: rule__CallRule__Group_2__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__CallRule__Group_2__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group_2__1"


    // $ANTLR start "rule__CallRule__Group_2__1__Impl"
    // InternalDataDescriptionLanguage.g:4843:1: rule__CallRule__Group_2__1__Impl : ( ( rule__CallRule__Group_2_1__0 )* ) ;
    public final void rule__CallRule__Group_2__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4847:1: ( ( ( rule__CallRule__Group_2_1__0 )* ) )
            // InternalDataDescriptionLanguage.g:4848:1: ( ( rule__CallRule__Group_2_1__0 )* )
            {
            // InternalDataDescriptionLanguage.g:4848:1: ( ( rule__CallRule__Group_2_1__0 )* )
            // InternalDataDescriptionLanguage.g:4849:2: ( rule__CallRule__Group_2_1__0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getGroup_2_1()); 
            }
            // InternalDataDescriptionLanguage.g:4850:2: ( rule__CallRule__Group_2_1__0 )*
            loop49:
            do {
                int alt49=2;
                int LA49_0 = input.LA(1);

                if ( (LA49_0==58) ) {
                    alt49=1;
                }


                switch (alt49) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:4850:3: rule__CallRule__Group_2_1__0
            	    {
            	    pushFollow(FOLLOW_42);
            	    rule__CallRule__Group_2_1__0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop49;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getGroup_2_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group_2__1__Impl"


    // $ANTLR start "rule__CallRule__Group_2_1__0"
    // InternalDataDescriptionLanguage.g:4859:1: rule__CallRule__Group_2_1__0 : rule__CallRule__Group_2_1__0__Impl rule__CallRule__Group_2_1__1 ;
    public final void rule__CallRule__Group_2_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4863:1: ( rule__CallRule__Group_2_1__0__Impl rule__CallRule__Group_2_1__1 )
            // InternalDataDescriptionLanguage.g:4864:2: rule__CallRule__Group_2_1__0__Impl rule__CallRule__Group_2_1__1
            {
            pushFollow(FOLLOW_25);
            rule__CallRule__Group_2_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__CallRule__Group_2_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group_2_1__0"


    // $ANTLR start "rule__CallRule__Group_2_1__0__Impl"
    // InternalDataDescriptionLanguage.g:4871:1: rule__CallRule__Group_2_1__0__Impl : ( ',' ) ;
    public final void rule__CallRule__Group_2_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4875:1: ( ( ',' ) )
            // InternalDataDescriptionLanguage.g:4876:1: ( ',' )
            {
            // InternalDataDescriptionLanguage.g:4876:1: ( ',' )
            // InternalDataDescriptionLanguage.g:4877:2: ','
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getCommaKeyword_2_1_0()); 
            }
            match(input,58,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getCommaKeyword_2_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group_2_1__0__Impl"


    // $ANTLR start "rule__CallRule__Group_2_1__1"
    // InternalDataDescriptionLanguage.g:4886:1: rule__CallRule__Group_2_1__1 : rule__CallRule__Group_2_1__1__Impl ;
    public final void rule__CallRule__Group_2_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4890:1: ( rule__CallRule__Group_2_1__1__Impl )
            // InternalDataDescriptionLanguage.g:4891:2: rule__CallRule__Group_2_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__CallRule__Group_2_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group_2_1__1"


    // $ANTLR start "rule__CallRule__Group_2_1__1__Impl"
    // InternalDataDescriptionLanguage.g:4897:1: rule__CallRule__Group_2_1__1__Impl : ( ( rule__CallRule__ParametersAssignment_2_1_1 ) ) ;
    public final void rule__CallRule__Group_2_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4901:1: ( ( ( rule__CallRule__ParametersAssignment_2_1_1 ) ) )
            // InternalDataDescriptionLanguage.g:4902:1: ( ( rule__CallRule__ParametersAssignment_2_1_1 ) )
            {
            // InternalDataDescriptionLanguage.g:4902:1: ( ( rule__CallRule__ParametersAssignment_2_1_1 ) )
            // InternalDataDescriptionLanguage.g:4903:2: ( rule__CallRule__ParametersAssignment_2_1_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getParametersAssignment_2_1_1()); 
            }
            // InternalDataDescriptionLanguage.g:4904:2: ( rule__CallRule__ParametersAssignment_2_1_1 )
            // InternalDataDescriptionLanguage.g:4904:3: rule__CallRule__ParametersAssignment_2_1_1
            {
            pushFollow(FOLLOW_2);
            rule__CallRule__ParametersAssignment_2_1_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getParametersAssignment_2_1_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__Group_2_1__1__Impl"


    // $ANTLR start "rule__AttributeReferenceRule__Group__0"
    // InternalDataDescriptionLanguage.g:4913:1: rule__AttributeReferenceRule__Group__0 : rule__AttributeReferenceRule__Group__0__Impl rule__AttributeReferenceRule__Group__1 ;
    public final void rule__AttributeReferenceRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4917:1: ( rule__AttributeReferenceRule__Group__0__Impl rule__AttributeReferenceRule__Group__1 )
            // InternalDataDescriptionLanguage.g:4918:2: rule__AttributeReferenceRule__Group__0__Impl rule__AttributeReferenceRule__Group__1
            {
            pushFollow(FOLLOW_46);
            rule__AttributeReferenceRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AttributeReferenceRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group__0"


    // $ANTLR start "rule__AttributeReferenceRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:4925:1: rule__AttributeReferenceRule__Group__0__Impl : ( 'self' ) ;
    public final void rule__AttributeReferenceRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4929:1: ( ( 'self' ) )
            // InternalDataDescriptionLanguage.g:4930:1: ( 'self' )
            {
            // InternalDataDescriptionLanguage.g:4930:1: ( 'self' )
            // InternalDataDescriptionLanguage.g:4931:2: 'self'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleAccess().getSelfKeyword_0()); 
            }
            match(input,60,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleAccess().getSelfKeyword_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group__0__Impl"


    // $ANTLR start "rule__AttributeReferenceRule__Group__1"
    // InternalDataDescriptionLanguage.g:4940:1: rule__AttributeReferenceRule__Group__1 : rule__AttributeReferenceRule__Group__1__Impl rule__AttributeReferenceRule__Group__2 ;
    public final void rule__AttributeReferenceRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4944:1: ( rule__AttributeReferenceRule__Group__1__Impl rule__AttributeReferenceRule__Group__2 )
            // InternalDataDescriptionLanguage.g:4945:2: rule__AttributeReferenceRule__Group__1__Impl rule__AttributeReferenceRule__Group__2
            {
            pushFollow(FOLLOW_5);
            rule__AttributeReferenceRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AttributeReferenceRule__Group__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group__1"


    // $ANTLR start "rule__AttributeReferenceRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:4952:1: rule__AttributeReferenceRule__Group__1__Impl : ( '.' ) ;
    public final void rule__AttributeReferenceRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4956:1: ( ( '.' ) )
            // InternalDataDescriptionLanguage.g:4957:1: ( '.' )
            {
            // InternalDataDescriptionLanguage.g:4957:1: ( '.' )
            // InternalDataDescriptionLanguage.g:4958:2: '.'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleAccess().getFullStopKeyword_1()); 
            }
            match(input,61,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleAccess().getFullStopKeyword_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group__1__Impl"


    // $ANTLR start "rule__AttributeReferenceRule__Group__2"
    // InternalDataDescriptionLanguage.g:4967:1: rule__AttributeReferenceRule__Group__2 : rule__AttributeReferenceRule__Group__2__Impl rule__AttributeReferenceRule__Group__3 ;
    public final void rule__AttributeReferenceRule__Group__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4971:1: ( rule__AttributeReferenceRule__Group__2__Impl rule__AttributeReferenceRule__Group__3 )
            // InternalDataDescriptionLanguage.g:4972:2: rule__AttributeReferenceRule__Group__2__Impl rule__AttributeReferenceRule__Group__3
            {
            pushFollow(FOLLOW_46);
            rule__AttributeReferenceRule__Group__2__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AttributeReferenceRule__Group__3();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group__2"


    // $ANTLR start "rule__AttributeReferenceRule__Group__2__Impl"
    // InternalDataDescriptionLanguage.g:4979:1: rule__AttributeReferenceRule__Group__2__Impl : ( ( rule__AttributeReferenceRule__AttributeAssignment_2 ) ) ;
    public final void rule__AttributeReferenceRule__Group__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4983:1: ( ( ( rule__AttributeReferenceRule__AttributeAssignment_2 ) ) )
            // InternalDataDescriptionLanguage.g:4984:1: ( ( rule__AttributeReferenceRule__AttributeAssignment_2 ) )
            {
            // InternalDataDescriptionLanguage.g:4984:1: ( ( rule__AttributeReferenceRule__AttributeAssignment_2 ) )
            // InternalDataDescriptionLanguage.g:4985:2: ( rule__AttributeReferenceRule__AttributeAssignment_2 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAssignment_2()); 
            }
            // InternalDataDescriptionLanguage.g:4986:2: ( rule__AttributeReferenceRule__AttributeAssignment_2 )
            // InternalDataDescriptionLanguage.g:4986:3: rule__AttributeReferenceRule__AttributeAssignment_2
            {
            pushFollow(FOLLOW_2);
            rule__AttributeReferenceRule__AttributeAssignment_2();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAssignment_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group__2__Impl"


    // $ANTLR start "rule__AttributeReferenceRule__Group__3"
    // InternalDataDescriptionLanguage.g:4994:1: rule__AttributeReferenceRule__Group__3 : rule__AttributeReferenceRule__Group__3__Impl ;
    public final void rule__AttributeReferenceRule__Group__3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:4998:1: ( rule__AttributeReferenceRule__Group__3__Impl )
            // InternalDataDescriptionLanguage.g:4999:2: rule__AttributeReferenceRule__Group__3__Impl
            {
            pushFollow(FOLLOW_2);
            rule__AttributeReferenceRule__Group__3__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group__3"


    // $ANTLR start "rule__AttributeReferenceRule__Group__3__Impl"
    // InternalDataDescriptionLanguage.g:5005:1: rule__AttributeReferenceRule__Group__3__Impl : ( ( rule__AttributeReferenceRule__Group_3__0 )* ) ;
    public final void rule__AttributeReferenceRule__Group__3__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5009:1: ( ( ( rule__AttributeReferenceRule__Group_3__0 )* ) )
            // InternalDataDescriptionLanguage.g:5010:1: ( ( rule__AttributeReferenceRule__Group_3__0 )* )
            {
            // InternalDataDescriptionLanguage.g:5010:1: ( ( rule__AttributeReferenceRule__Group_3__0 )* )
            // InternalDataDescriptionLanguage.g:5011:2: ( rule__AttributeReferenceRule__Group_3__0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleAccess().getGroup_3()); 
            }
            // InternalDataDescriptionLanguage.g:5012:2: ( rule__AttributeReferenceRule__Group_3__0 )*
            loop50:
            do {
                int alt50=2;
                int LA50_0 = input.LA(1);

                if ( (LA50_0==61) ) {
                    alt50=1;
                }


                switch (alt50) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:5012:3: rule__AttributeReferenceRule__Group_3__0
            	    {
            	    pushFollow(FOLLOW_47);
            	    rule__AttributeReferenceRule__Group_3__0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop50;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleAccess().getGroup_3()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group__3__Impl"


    // $ANTLR start "rule__AttributeReferenceRule__Group_3__0"
    // InternalDataDescriptionLanguage.g:5021:1: rule__AttributeReferenceRule__Group_3__0 : rule__AttributeReferenceRule__Group_3__0__Impl rule__AttributeReferenceRule__Group_3__1 ;
    public final void rule__AttributeReferenceRule__Group_3__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5025:1: ( rule__AttributeReferenceRule__Group_3__0__Impl rule__AttributeReferenceRule__Group_3__1 )
            // InternalDataDescriptionLanguage.g:5026:2: rule__AttributeReferenceRule__Group_3__0__Impl rule__AttributeReferenceRule__Group_3__1
            {
            pushFollow(FOLLOW_46);
            rule__AttributeReferenceRule__Group_3__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AttributeReferenceRule__Group_3__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group_3__0"


    // $ANTLR start "rule__AttributeReferenceRule__Group_3__0__Impl"
    // InternalDataDescriptionLanguage.g:5033:1: rule__AttributeReferenceRule__Group_3__0__Impl : ( () ) ;
    public final void rule__AttributeReferenceRule__Group_3__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5037:1: ( ( () ) )
            // InternalDataDescriptionLanguage.g:5038:1: ( () )
            {
            // InternalDataDescriptionLanguage.g:5038:1: ( () )
            // InternalDataDescriptionLanguage.g:5039:2: ()
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleAccess().getAttributeReferenceTargetAction_3_0()); 
            }
            // InternalDataDescriptionLanguage.g:5040:2: ()
            // InternalDataDescriptionLanguage.g:5040:3: 
            {
            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleAccess().getAttributeReferenceTargetAction_3_0()); 
            }

            }


            }

        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group_3__0__Impl"


    // $ANTLR start "rule__AttributeReferenceRule__Group_3__1"
    // InternalDataDescriptionLanguage.g:5048:1: rule__AttributeReferenceRule__Group_3__1 : rule__AttributeReferenceRule__Group_3__1__Impl rule__AttributeReferenceRule__Group_3__2 ;
    public final void rule__AttributeReferenceRule__Group_3__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5052:1: ( rule__AttributeReferenceRule__Group_3__1__Impl rule__AttributeReferenceRule__Group_3__2 )
            // InternalDataDescriptionLanguage.g:5053:2: rule__AttributeReferenceRule__Group_3__1__Impl rule__AttributeReferenceRule__Group_3__2
            {
            pushFollow(FOLLOW_5);
            rule__AttributeReferenceRule__Group_3__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AttributeReferenceRule__Group_3__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group_3__1"


    // $ANTLR start "rule__AttributeReferenceRule__Group_3__1__Impl"
    // InternalDataDescriptionLanguage.g:5060:1: rule__AttributeReferenceRule__Group_3__1__Impl : ( '.' ) ;
    public final void rule__AttributeReferenceRule__Group_3__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5064:1: ( ( '.' ) )
            // InternalDataDescriptionLanguage.g:5065:1: ( '.' )
            {
            // InternalDataDescriptionLanguage.g:5065:1: ( '.' )
            // InternalDataDescriptionLanguage.g:5066:2: '.'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleAccess().getFullStopKeyword_3_1()); 
            }
            match(input,61,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleAccess().getFullStopKeyword_3_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group_3__1__Impl"


    // $ANTLR start "rule__AttributeReferenceRule__Group_3__2"
    // InternalDataDescriptionLanguage.g:5075:1: rule__AttributeReferenceRule__Group_3__2 : rule__AttributeReferenceRule__Group_3__2__Impl ;
    public final void rule__AttributeReferenceRule__Group_3__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5079:1: ( rule__AttributeReferenceRule__Group_3__2__Impl )
            // InternalDataDescriptionLanguage.g:5080:2: rule__AttributeReferenceRule__Group_3__2__Impl
            {
            pushFollow(FOLLOW_2);
            rule__AttributeReferenceRule__Group_3__2__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group_3__2"


    // $ANTLR start "rule__AttributeReferenceRule__Group_3__2__Impl"
    // InternalDataDescriptionLanguage.g:5086:1: rule__AttributeReferenceRule__Group_3__2__Impl : ( ( rule__AttributeReferenceRule__AttributeAssignment_3_2 ) ) ;
    public final void rule__AttributeReferenceRule__Group_3__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5090:1: ( ( ( rule__AttributeReferenceRule__AttributeAssignment_3_2 ) ) )
            // InternalDataDescriptionLanguage.g:5091:1: ( ( rule__AttributeReferenceRule__AttributeAssignment_3_2 ) )
            {
            // InternalDataDescriptionLanguage.g:5091:1: ( ( rule__AttributeReferenceRule__AttributeAssignment_3_2 ) )
            // InternalDataDescriptionLanguage.g:5092:2: ( rule__AttributeReferenceRule__AttributeAssignment_3_2 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAssignment_3_2()); 
            }
            // InternalDataDescriptionLanguage.g:5093:2: ( rule__AttributeReferenceRule__AttributeAssignment_3_2 )
            // InternalDataDescriptionLanguage.g:5093:3: rule__AttributeReferenceRule__AttributeAssignment_3_2
            {
            pushFollow(FOLLOW_2);
            rule__AttributeReferenceRule__AttributeAssignment_3_2();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAssignment_3_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__Group_3__2__Impl"


    // $ANTLR start "rule__BaseDataReferenceRule__Group__0"
    // InternalDataDescriptionLanguage.g:5102:1: rule__BaseDataReferenceRule__Group__0 : rule__BaseDataReferenceRule__Group__0__Impl rule__BaseDataReferenceRule__Group__1 ;
    public final void rule__BaseDataReferenceRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5106:1: ( rule__BaseDataReferenceRule__Group__0__Impl rule__BaseDataReferenceRule__Group__1 )
            // InternalDataDescriptionLanguage.g:5107:2: rule__BaseDataReferenceRule__Group__0__Impl rule__BaseDataReferenceRule__Group__1
            {
            pushFollow(FOLLOW_5);
            rule__BaseDataReferenceRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__BaseDataReferenceRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataReferenceRule__Group__0"


    // $ANTLR start "rule__BaseDataReferenceRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:5114:1: rule__BaseDataReferenceRule__Group__0__Impl : ( 'data' ) ;
    public final void rule__BaseDataReferenceRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5118:1: ( ( 'data' ) )
            // InternalDataDescriptionLanguage.g:5119:1: ( 'data' )
            {
            // InternalDataDescriptionLanguage.g:5119:1: ( 'data' )
            // InternalDataDescriptionLanguage.g:5120:2: 'data'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataReferenceRuleAccess().getDataKeyword_0()); 
            }
            match(input,42,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataReferenceRuleAccess().getDataKeyword_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataReferenceRule__Group__0__Impl"


    // $ANTLR start "rule__BaseDataReferenceRule__Group__1"
    // InternalDataDescriptionLanguage.g:5129:1: rule__BaseDataReferenceRule__Group__1 : rule__BaseDataReferenceRule__Group__1__Impl ;
    public final void rule__BaseDataReferenceRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5133:1: ( rule__BaseDataReferenceRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:5134:2: rule__BaseDataReferenceRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__BaseDataReferenceRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataReferenceRule__Group__1"


    // $ANTLR start "rule__BaseDataReferenceRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:5140:1: rule__BaseDataReferenceRule__Group__1__Impl : ( ( rule__BaseDataReferenceRule__DefinitionAssignment_1 ) ) ;
    public final void rule__BaseDataReferenceRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5144:1: ( ( ( rule__BaseDataReferenceRule__DefinitionAssignment_1 ) ) )
            // InternalDataDescriptionLanguage.g:5145:1: ( ( rule__BaseDataReferenceRule__DefinitionAssignment_1 ) )
            {
            // InternalDataDescriptionLanguage.g:5145:1: ( ( rule__BaseDataReferenceRule__DefinitionAssignment_1 ) )
            // InternalDataDescriptionLanguage.g:5146:2: ( rule__BaseDataReferenceRule__DefinitionAssignment_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataReferenceRuleAccess().getDefinitionAssignment_1()); 
            }
            // InternalDataDescriptionLanguage.g:5147:2: ( rule__BaseDataReferenceRule__DefinitionAssignment_1 )
            // InternalDataDescriptionLanguage.g:5147:3: rule__BaseDataReferenceRule__DefinitionAssignment_1
            {
            pushFollow(FOLLOW_2);
            rule__BaseDataReferenceRule__DefinitionAssignment_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataReferenceRuleAccess().getDefinitionAssignment_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataReferenceRule__Group__1__Impl"


    // $ANTLR start "rule__StructuredDataDescriptionReferenceRule__Group__0"
    // InternalDataDescriptionLanguage.g:5156:1: rule__StructuredDataDescriptionReferenceRule__Group__0 : rule__StructuredDataDescriptionReferenceRule__Group__0__Impl rule__StructuredDataDescriptionReferenceRule__Group__1 ;
    public final void rule__StructuredDataDescriptionReferenceRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5160:1: ( rule__StructuredDataDescriptionReferenceRule__Group__0__Impl rule__StructuredDataDescriptionReferenceRule__Group__1 )
            // InternalDataDescriptionLanguage.g:5161:2: rule__StructuredDataDescriptionReferenceRule__Group__0__Impl rule__StructuredDataDescriptionReferenceRule__Group__1
            {
            pushFollow(FOLLOW_5);
            rule__StructuredDataDescriptionReferenceRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionReferenceRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionReferenceRule__Group__0"


    // $ANTLR start "rule__StructuredDataDescriptionReferenceRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:5168:1: rule__StructuredDataDescriptionReferenceRule__Group__0__Impl : ( 'instance' ) ;
    public final void rule__StructuredDataDescriptionReferenceRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5172:1: ( ( 'instance' ) )
            // InternalDataDescriptionLanguage.g:5173:1: ( 'instance' )
            {
            // InternalDataDescriptionLanguage.g:5173:1: ( 'instance' )
            // InternalDataDescriptionLanguage.g:5174:2: 'instance'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getInstanceKeyword_0()); 
            }
            match(input,48,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getInstanceKeyword_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionReferenceRule__Group__0__Impl"


    // $ANTLR start "rule__StructuredDataDescriptionReferenceRule__Group__1"
    // InternalDataDescriptionLanguage.g:5183:1: rule__StructuredDataDescriptionReferenceRule__Group__1 : rule__StructuredDataDescriptionReferenceRule__Group__1__Impl ;
    public final void rule__StructuredDataDescriptionReferenceRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5187:1: ( rule__StructuredDataDescriptionReferenceRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:5188:2: rule__StructuredDataDescriptionReferenceRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionReferenceRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionReferenceRule__Group__1"


    // $ANTLR start "rule__StructuredDataDescriptionReferenceRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:5194:1: rule__StructuredDataDescriptionReferenceRule__Group__1__Impl : ( ( rule__StructuredDataDescriptionReferenceRule__DefinitionAssignment_1 ) ) ;
    public final void rule__StructuredDataDescriptionReferenceRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5198:1: ( ( ( rule__StructuredDataDescriptionReferenceRule__DefinitionAssignment_1 ) ) )
            // InternalDataDescriptionLanguage.g:5199:1: ( ( rule__StructuredDataDescriptionReferenceRule__DefinitionAssignment_1 ) )
            {
            // InternalDataDescriptionLanguage.g:5199:1: ( ( rule__StructuredDataDescriptionReferenceRule__DefinitionAssignment_1 ) )
            // InternalDataDescriptionLanguage.g:5200:2: ( rule__StructuredDataDescriptionReferenceRule__DefinitionAssignment_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getDefinitionAssignment_1()); 
            }
            // InternalDataDescriptionLanguage.g:5201:2: ( rule__StructuredDataDescriptionReferenceRule__DefinitionAssignment_1 )
            // InternalDataDescriptionLanguage.g:5201:3: rule__StructuredDataDescriptionReferenceRule__DefinitionAssignment_1
            {
            pushFollow(FOLLOW_2);
            rule__StructuredDataDescriptionReferenceRule__DefinitionAssignment_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getDefinitionAssignment_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionReferenceRule__Group__1__Impl"


    // $ANTLR start "rule__InstanceLiteralRule__Group__0"
    // InternalDataDescriptionLanguage.g:5210:1: rule__InstanceLiteralRule__Group__0 : rule__InstanceLiteralRule__Group__0__Impl rule__InstanceLiteralRule__Group__1 ;
    public final void rule__InstanceLiteralRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5214:1: ( rule__InstanceLiteralRule__Group__0__Impl rule__InstanceLiteralRule__Group__1 )
            // InternalDataDescriptionLanguage.g:5215:2: rule__InstanceLiteralRule__Group__0__Impl rule__InstanceLiteralRule__Group__1
            {
            pushFollow(FOLLOW_6);
            rule__InstanceLiteralRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__InstanceLiteralRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__InstanceLiteralRule__Group__0"


    // $ANTLR start "rule__InstanceLiteralRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:5222:1: rule__InstanceLiteralRule__Group__0__Impl : ( ( rule__InstanceLiteralRule__DefinitionAssignment_0 ) ) ;
    public final void rule__InstanceLiteralRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5226:1: ( ( ( rule__InstanceLiteralRule__DefinitionAssignment_0 ) ) )
            // InternalDataDescriptionLanguage.g:5227:1: ( ( rule__InstanceLiteralRule__DefinitionAssignment_0 ) )
            {
            // InternalDataDescriptionLanguage.g:5227:1: ( ( rule__InstanceLiteralRule__DefinitionAssignment_0 ) )
            // InternalDataDescriptionLanguage.g:5228:2: ( rule__InstanceLiteralRule__DefinitionAssignment_0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getInstanceLiteralRuleAccess().getDefinitionAssignment_0()); 
            }
            // InternalDataDescriptionLanguage.g:5229:2: ( rule__InstanceLiteralRule__DefinitionAssignment_0 )
            // InternalDataDescriptionLanguage.g:5229:3: rule__InstanceLiteralRule__DefinitionAssignment_0
            {
            pushFollow(FOLLOW_2);
            rule__InstanceLiteralRule__DefinitionAssignment_0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getInstanceLiteralRuleAccess().getDefinitionAssignment_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__InstanceLiteralRule__Group__0__Impl"


    // $ANTLR start "rule__InstanceLiteralRule__Group__1"
    // InternalDataDescriptionLanguage.g:5237:1: rule__InstanceLiteralRule__Group__1 : rule__InstanceLiteralRule__Group__1__Impl rule__InstanceLiteralRule__Group__2 ;
    public final void rule__InstanceLiteralRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5241:1: ( rule__InstanceLiteralRule__Group__1__Impl rule__InstanceLiteralRule__Group__2 )
            // InternalDataDescriptionLanguage.g:5242:2: rule__InstanceLiteralRule__Group__1__Impl rule__InstanceLiteralRule__Group__2
            {
            pushFollow(FOLLOW_48);
            rule__InstanceLiteralRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__InstanceLiteralRule__Group__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__InstanceLiteralRule__Group__1"


    // $ANTLR start "rule__InstanceLiteralRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:5249:1: rule__InstanceLiteralRule__Group__1__Impl : ( '{' ) ;
    public final void rule__InstanceLiteralRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5253:1: ( ( '{' ) )
            // InternalDataDescriptionLanguage.g:5254:1: ( '{' )
            {
            // InternalDataDescriptionLanguage.g:5254:1: ( '{' )
            // InternalDataDescriptionLanguage.g:5255:2: '{'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getInstanceLiteralRuleAccess().getLeftCurlyBracketKeyword_1()); 
            }
            match(input,38,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getInstanceLiteralRuleAccess().getLeftCurlyBracketKeyword_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__InstanceLiteralRule__Group__1__Impl"


    // $ANTLR start "rule__InstanceLiteralRule__Group__2"
    // InternalDataDescriptionLanguage.g:5264:1: rule__InstanceLiteralRule__Group__2 : rule__InstanceLiteralRule__Group__2__Impl rule__InstanceLiteralRule__Group__3 ;
    public final void rule__InstanceLiteralRule__Group__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5268:1: ( rule__InstanceLiteralRule__Group__2__Impl rule__InstanceLiteralRule__Group__3 )
            // InternalDataDescriptionLanguage.g:5269:2: rule__InstanceLiteralRule__Group__2__Impl rule__InstanceLiteralRule__Group__3
            {
            pushFollow(FOLLOW_48);
            rule__InstanceLiteralRule__Group__2__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__InstanceLiteralRule__Group__3();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__InstanceLiteralRule__Group__2"


    // $ANTLR start "rule__InstanceLiteralRule__Group__2__Impl"
    // InternalDataDescriptionLanguage.g:5276:1: rule__InstanceLiteralRule__Group__2__Impl : ( ( rule__InstanceLiteralRule__AttributesAssignment_2 )* ) ;
    public final void rule__InstanceLiteralRule__Group__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5280:1: ( ( ( rule__InstanceLiteralRule__AttributesAssignment_2 )* ) )
            // InternalDataDescriptionLanguage.g:5281:1: ( ( rule__InstanceLiteralRule__AttributesAssignment_2 )* )
            {
            // InternalDataDescriptionLanguage.g:5281:1: ( ( rule__InstanceLiteralRule__AttributesAssignment_2 )* )
            // InternalDataDescriptionLanguage.g:5282:2: ( rule__InstanceLiteralRule__AttributesAssignment_2 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getInstanceLiteralRuleAccess().getAttributesAssignment_2()); 
            }
            // InternalDataDescriptionLanguage.g:5283:2: ( rule__InstanceLiteralRule__AttributesAssignment_2 )*
            loop51:
            do {
                int alt51=2;
                int LA51_0 = input.LA(1);

                if ( ((LA51_0>=RULE_ID && LA51_0<=RULE_QUOTED_ID)) ) {
                    alt51=1;
                }


                switch (alt51) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:5283:3: rule__InstanceLiteralRule__AttributesAssignment_2
            	    {
            	    pushFollow(FOLLOW_13);
            	    rule__InstanceLiteralRule__AttributesAssignment_2();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop51;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getInstanceLiteralRuleAccess().getAttributesAssignment_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__InstanceLiteralRule__Group__2__Impl"


    // $ANTLR start "rule__InstanceLiteralRule__Group__3"
    // InternalDataDescriptionLanguage.g:5291:1: rule__InstanceLiteralRule__Group__3 : rule__InstanceLiteralRule__Group__3__Impl ;
    public final void rule__InstanceLiteralRule__Group__3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5295:1: ( rule__InstanceLiteralRule__Group__3__Impl )
            // InternalDataDescriptionLanguage.g:5296:2: rule__InstanceLiteralRule__Group__3__Impl
            {
            pushFollow(FOLLOW_2);
            rule__InstanceLiteralRule__Group__3__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__InstanceLiteralRule__Group__3"


    // $ANTLR start "rule__InstanceLiteralRule__Group__3__Impl"
    // InternalDataDescriptionLanguage.g:5302:1: rule__InstanceLiteralRule__Group__3__Impl : ( '}' ) ;
    public final void rule__InstanceLiteralRule__Group__3__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5306:1: ( ( '}' ) )
            // InternalDataDescriptionLanguage.g:5307:1: ( '}' )
            {
            // InternalDataDescriptionLanguage.g:5307:1: ( '}' )
            // InternalDataDescriptionLanguage.g:5308:2: '}'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getInstanceLiteralRuleAccess().getRightCurlyBracketKeyword_3()); 
            }
            match(input,39,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getInstanceLiteralRuleAccess().getRightCurlyBracketKeyword_3()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__InstanceLiteralRule__Group__3__Impl"


    // $ANTLR start "rule__AttributeRule__Group__0"
    // InternalDataDescriptionLanguage.g:5318:1: rule__AttributeRule__Group__0 : rule__AttributeRule__Group__0__Impl rule__AttributeRule__Group__1 ;
    public final void rule__AttributeRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5322:1: ( rule__AttributeRule__Group__0__Impl rule__AttributeRule__Group__1 )
            // InternalDataDescriptionLanguage.g:5323:2: rule__AttributeRule__Group__0__Impl rule__AttributeRule__Group__1
            {
            pushFollow(FOLLOW_49);
            rule__AttributeRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AttributeRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeRule__Group__0"


    // $ANTLR start "rule__AttributeRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:5330:1: rule__AttributeRule__Group__0__Impl : ( ( rule__AttributeRule__DefinitionAssignment_0 ) ) ;
    public final void rule__AttributeRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5334:1: ( ( ( rule__AttributeRule__DefinitionAssignment_0 ) ) )
            // InternalDataDescriptionLanguage.g:5335:1: ( ( rule__AttributeRule__DefinitionAssignment_0 ) )
            {
            // InternalDataDescriptionLanguage.g:5335:1: ( ( rule__AttributeRule__DefinitionAssignment_0 ) )
            // InternalDataDescriptionLanguage.g:5336:2: ( rule__AttributeRule__DefinitionAssignment_0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeRuleAccess().getDefinitionAssignment_0()); 
            }
            // InternalDataDescriptionLanguage.g:5337:2: ( rule__AttributeRule__DefinitionAssignment_0 )
            // InternalDataDescriptionLanguage.g:5337:3: rule__AttributeRule__DefinitionAssignment_0
            {
            pushFollow(FOLLOW_2);
            rule__AttributeRule__DefinitionAssignment_0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeRuleAccess().getDefinitionAssignment_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeRule__Group__0__Impl"


    // $ANTLR start "rule__AttributeRule__Group__1"
    // InternalDataDescriptionLanguage.g:5345:1: rule__AttributeRule__Group__1 : rule__AttributeRule__Group__1__Impl rule__AttributeRule__Group__2 ;
    public final void rule__AttributeRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5349:1: ( rule__AttributeRule__Group__1__Impl rule__AttributeRule__Group__2 )
            // InternalDataDescriptionLanguage.g:5350:2: rule__AttributeRule__Group__1__Impl rule__AttributeRule__Group__2
            {
            pushFollow(FOLLOW_25);
            rule__AttributeRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AttributeRule__Group__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeRule__Group__1"


    // $ANTLR start "rule__AttributeRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:5357:1: rule__AttributeRule__Group__1__Impl : ( ':=' ) ;
    public final void rule__AttributeRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5361:1: ( ( ':=' ) )
            // InternalDataDescriptionLanguage.g:5362:1: ( ':=' )
            {
            // InternalDataDescriptionLanguage.g:5362:1: ( ':=' )
            // InternalDataDescriptionLanguage.g:5363:2: ':='
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeRuleAccess().getColonEqualsSignKeyword_1()); 
            }
            match(input,62,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeRuleAccess().getColonEqualsSignKeyword_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeRule__Group__1__Impl"


    // $ANTLR start "rule__AttributeRule__Group__2"
    // InternalDataDescriptionLanguage.g:5372:1: rule__AttributeRule__Group__2 : rule__AttributeRule__Group__2__Impl rule__AttributeRule__Group__3 ;
    public final void rule__AttributeRule__Group__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5376:1: ( rule__AttributeRule__Group__2__Impl rule__AttributeRule__Group__3 )
            // InternalDataDescriptionLanguage.g:5377:2: rule__AttributeRule__Group__2__Impl rule__AttributeRule__Group__3
            {
            pushFollow(FOLLOW_14);
            rule__AttributeRule__Group__2__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__AttributeRule__Group__3();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeRule__Group__2"


    // $ANTLR start "rule__AttributeRule__Group__2__Impl"
    // InternalDataDescriptionLanguage.g:5384:1: rule__AttributeRule__Group__2__Impl : ( ( rule__AttributeRule__ValueAssignment_2 ) ) ;
    public final void rule__AttributeRule__Group__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5388:1: ( ( ( rule__AttributeRule__ValueAssignment_2 ) ) )
            // InternalDataDescriptionLanguage.g:5389:1: ( ( rule__AttributeRule__ValueAssignment_2 ) )
            {
            // InternalDataDescriptionLanguage.g:5389:1: ( ( rule__AttributeRule__ValueAssignment_2 ) )
            // InternalDataDescriptionLanguage.g:5390:2: ( rule__AttributeRule__ValueAssignment_2 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeRuleAccess().getValueAssignment_2()); 
            }
            // InternalDataDescriptionLanguage.g:5391:2: ( rule__AttributeRule__ValueAssignment_2 )
            // InternalDataDescriptionLanguage.g:5391:3: rule__AttributeRule__ValueAssignment_2
            {
            pushFollow(FOLLOW_2);
            rule__AttributeRule__ValueAssignment_2();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeRuleAccess().getValueAssignment_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeRule__Group__2__Impl"


    // $ANTLR start "rule__AttributeRule__Group__3"
    // InternalDataDescriptionLanguage.g:5399:1: rule__AttributeRule__Group__3 : rule__AttributeRule__Group__3__Impl ;
    public final void rule__AttributeRule__Group__3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5403:1: ( rule__AttributeRule__Group__3__Impl )
            // InternalDataDescriptionLanguage.g:5404:2: rule__AttributeRule__Group__3__Impl
            {
            pushFollow(FOLLOW_2);
            rule__AttributeRule__Group__3__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeRule__Group__3"


    // $ANTLR start "rule__AttributeRule__Group__3__Impl"
    // InternalDataDescriptionLanguage.g:5410:1: rule__AttributeRule__Group__3__Impl : ( ';' ) ;
    public final void rule__AttributeRule__Group__3__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5414:1: ( ( ';' ) )
            // InternalDataDescriptionLanguage.g:5415:1: ( ';' )
            {
            // InternalDataDescriptionLanguage.g:5415:1: ( ';' )
            // InternalDataDescriptionLanguage.g:5416:2: ';'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeRuleAccess().getSemicolonKeyword_3()); 
            }
            match(input,44,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeRuleAccess().getSemicolonKeyword_3()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeRule__Group__3__Impl"


    // $ANTLR start "rule__RealLiteralRule__Group__0"
    // InternalDataDescriptionLanguage.g:5426:1: rule__RealLiteralRule__Group__0 : rule__RealLiteralRule__Group__0__Impl rule__RealLiteralRule__Group__1 ;
    public final void rule__RealLiteralRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5430:1: ( rule__RealLiteralRule__Group__0__Impl rule__RealLiteralRule__Group__1 )
            // InternalDataDescriptionLanguage.g:5431:2: rule__RealLiteralRule__Group__0__Impl rule__RealLiteralRule__Group__1
            {
            pushFollow(FOLLOW_50);
            rule__RealLiteralRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__RealLiteralRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__RealLiteralRule__Group__0"


    // $ANTLR start "rule__RealLiteralRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:5438:1: rule__RealLiteralRule__Group__0__Impl : ( ( rule__RealLiteralRule__LiteralAssignment_0 ) ) ;
    public final void rule__RealLiteralRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5442:1: ( ( ( rule__RealLiteralRule__LiteralAssignment_0 ) ) )
            // InternalDataDescriptionLanguage.g:5443:1: ( ( rule__RealLiteralRule__LiteralAssignment_0 ) )
            {
            // InternalDataDescriptionLanguage.g:5443:1: ( ( rule__RealLiteralRule__LiteralAssignment_0 ) )
            // InternalDataDescriptionLanguage.g:5444:2: ( rule__RealLiteralRule__LiteralAssignment_0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getRealLiteralRuleAccess().getLiteralAssignment_0()); 
            }
            // InternalDataDescriptionLanguage.g:5445:2: ( rule__RealLiteralRule__LiteralAssignment_0 )
            // InternalDataDescriptionLanguage.g:5445:3: rule__RealLiteralRule__LiteralAssignment_0
            {
            pushFollow(FOLLOW_2);
            rule__RealLiteralRule__LiteralAssignment_0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getRealLiteralRuleAccess().getLiteralAssignment_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__RealLiteralRule__Group__0__Impl"


    // $ANTLR start "rule__RealLiteralRule__Group__1"
    // InternalDataDescriptionLanguage.g:5453:1: rule__RealLiteralRule__Group__1 : rule__RealLiteralRule__Group__1__Impl ;
    public final void rule__RealLiteralRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5457:1: ( rule__RealLiteralRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:5458:2: rule__RealLiteralRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__RealLiteralRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__RealLiteralRule__Group__1"


    // $ANTLR start "rule__RealLiteralRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:5464:1: rule__RealLiteralRule__Group__1__Impl : ( ( rule__RealLiteralRule__PrefixAssignment_1 )? ) ;
    public final void rule__RealLiteralRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5468:1: ( ( ( rule__RealLiteralRule__PrefixAssignment_1 )? ) )
            // InternalDataDescriptionLanguage.g:5469:1: ( ( rule__RealLiteralRule__PrefixAssignment_1 )? )
            {
            // InternalDataDescriptionLanguage.g:5469:1: ( ( rule__RealLiteralRule__PrefixAssignment_1 )? )
            // InternalDataDescriptionLanguage.g:5470:2: ( rule__RealLiteralRule__PrefixAssignment_1 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getRealLiteralRuleAccess().getPrefixAssignment_1()); 
            }
            // InternalDataDescriptionLanguage.g:5471:2: ( rule__RealLiteralRule__PrefixAssignment_1 )?
            int alt52=2;
            int LA52_0 = input.LA(1);

            if ( (LA52_0==RULE_ID||(LA52_0>=15 && LA52_0<=16)) ) {
                alt52=1;
            }
            switch (alt52) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:5471:3: rule__RealLiteralRule__PrefixAssignment_1
                    {
                    pushFollow(FOLLOW_2);
                    rule__RealLiteralRule__PrefixAssignment_1();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getRealLiteralRuleAccess().getPrefixAssignment_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__RealLiteralRule__Group__1__Impl"


    // $ANTLR start "rule__IntegerLiteralRule__Group__0"
    // InternalDataDescriptionLanguage.g:5480:1: rule__IntegerLiteralRule__Group__0 : rule__IntegerLiteralRule__Group__0__Impl rule__IntegerLiteralRule__Group__1 ;
    public final void rule__IntegerLiteralRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5484:1: ( rule__IntegerLiteralRule__Group__0__Impl rule__IntegerLiteralRule__Group__1 )
            // InternalDataDescriptionLanguage.g:5485:2: rule__IntegerLiteralRule__Group__0__Impl rule__IntegerLiteralRule__Group__1
            {
            pushFollow(FOLLOW_50);
            rule__IntegerLiteralRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__IntegerLiteralRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__IntegerLiteralRule__Group__0"


    // $ANTLR start "rule__IntegerLiteralRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:5492:1: rule__IntegerLiteralRule__Group__0__Impl : ( ( rule__IntegerLiteralRule__LiteralAssignment_0 ) ) ;
    public final void rule__IntegerLiteralRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5496:1: ( ( ( rule__IntegerLiteralRule__LiteralAssignment_0 ) ) )
            // InternalDataDescriptionLanguage.g:5497:1: ( ( rule__IntegerLiteralRule__LiteralAssignment_0 ) )
            {
            // InternalDataDescriptionLanguage.g:5497:1: ( ( rule__IntegerLiteralRule__LiteralAssignment_0 ) )
            // InternalDataDescriptionLanguage.g:5498:2: ( rule__IntegerLiteralRule__LiteralAssignment_0 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getIntegerLiteralRuleAccess().getLiteralAssignment_0()); 
            }
            // InternalDataDescriptionLanguage.g:5499:2: ( rule__IntegerLiteralRule__LiteralAssignment_0 )
            // InternalDataDescriptionLanguage.g:5499:3: rule__IntegerLiteralRule__LiteralAssignment_0
            {
            pushFollow(FOLLOW_2);
            rule__IntegerLiteralRule__LiteralAssignment_0();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getIntegerLiteralRuleAccess().getLiteralAssignment_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__IntegerLiteralRule__Group__0__Impl"


    // $ANTLR start "rule__IntegerLiteralRule__Group__1"
    // InternalDataDescriptionLanguage.g:5507:1: rule__IntegerLiteralRule__Group__1 : rule__IntegerLiteralRule__Group__1__Impl ;
    public final void rule__IntegerLiteralRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5511:1: ( rule__IntegerLiteralRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:5512:2: rule__IntegerLiteralRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__IntegerLiteralRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__IntegerLiteralRule__Group__1"


    // $ANTLR start "rule__IntegerLiteralRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:5518:1: rule__IntegerLiteralRule__Group__1__Impl : ( ( rule__IntegerLiteralRule__PrefixAssignment_1 )? ) ;
    public final void rule__IntegerLiteralRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5522:1: ( ( ( rule__IntegerLiteralRule__PrefixAssignment_1 )? ) )
            // InternalDataDescriptionLanguage.g:5523:1: ( ( rule__IntegerLiteralRule__PrefixAssignment_1 )? )
            {
            // InternalDataDescriptionLanguage.g:5523:1: ( ( rule__IntegerLiteralRule__PrefixAssignment_1 )? )
            // InternalDataDescriptionLanguage.g:5524:2: ( rule__IntegerLiteralRule__PrefixAssignment_1 )?
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getIntegerLiteralRuleAccess().getPrefixAssignment_1()); 
            }
            // InternalDataDescriptionLanguage.g:5525:2: ( rule__IntegerLiteralRule__PrefixAssignment_1 )?
            int alt53=2;
            int LA53_0 = input.LA(1);

            if ( (LA53_0==RULE_ID||(LA53_0>=15 && LA53_0<=16)) ) {
                alt53=1;
            }
            switch (alt53) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:5525:3: rule__IntegerLiteralRule__PrefixAssignment_1
                    {
                    pushFollow(FOLLOW_2);
                    rule__IntegerLiteralRule__PrefixAssignment_1();

                    state._fsp--;
                    if (state.failed) return ;

                    }
                    break;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getIntegerLiteralRuleAccess().getPrefixAssignment_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__IntegerLiteralRule__Group__1__Impl"


    // $ANTLR start "rule__BooleanLiteralRule__Group__0"
    // InternalDataDescriptionLanguage.g:5534:1: rule__BooleanLiteralRule__Group__0 : rule__BooleanLiteralRule__Group__0__Impl rule__BooleanLiteralRule__Group__1 ;
    public final void rule__BooleanLiteralRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5538:1: ( rule__BooleanLiteralRule__Group__0__Impl rule__BooleanLiteralRule__Group__1 )
            // InternalDataDescriptionLanguage.g:5539:2: rule__BooleanLiteralRule__Group__0__Impl rule__BooleanLiteralRule__Group__1
            {
            pushFollow(FOLLOW_51);
            rule__BooleanLiteralRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__BooleanLiteralRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BooleanLiteralRule__Group__0"


    // $ANTLR start "rule__BooleanLiteralRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:5546:1: rule__BooleanLiteralRule__Group__0__Impl : ( () ) ;
    public final void rule__BooleanLiteralRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5550:1: ( ( () ) )
            // InternalDataDescriptionLanguage.g:5551:1: ( () )
            {
            // InternalDataDescriptionLanguage.g:5551:1: ( () )
            // InternalDataDescriptionLanguage.g:5552:2: ()
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBooleanLiteralRuleAccess().getBooleanLiteralAction_0()); 
            }
            // InternalDataDescriptionLanguage.g:5553:2: ()
            // InternalDataDescriptionLanguage.g:5553:3: 
            {
            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getBooleanLiteralRuleAccess().getBooleanLiteralAction_0()); 
            }

            }


            }

        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BooleanLiteralRule__Group__0__Impl"


    // $ANTLR start "rule__BooleanLiteralRule__Group__1"
    // InternalDataDescriptionLanguage.g:5561:1: rule__BooleanLiteralRule__Group__1 : rule__BooleanLiteralRule__Group__1__Impl ;
    public final void rule__BooleanLiteralRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5565:1: ( rule__BooleanLiteralRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:5566:2: rule__BooleanLiteralRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__BooleanLiteralRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BooleanLiteralRule__Group__1"


    // $ANTLR start "rule__BooleanLiteralRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:5572:1: rule__BooleanLiteralRule__Group__1__Impl : ( ( rule__BooleanLiteralRule__Alternatives_1 ) ) ;
    public final void rule__BooleanLiteralRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5576:1: ( ( ( rule__BooleanLiteralRule__Alternatives_1 ) ) )
            // InternalDataDescriptionLanguage.g:5577:1: ( ( rule__BooleanLiteralRule__Alternatives_1 ) )
            {
            // InternalDataDescriptionLanguage.g:5577:1: ( ( rule__BooleanLiteralRule__Alternatives_1 ) )
            // InternalDataDescriptionLanguage.g:5578:2: ( rule__BooleanLiteralRule__Alternatives_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBooleanLiteralRuleAccess().getAlternatives_1()); 
            }
            // InternalDataDescriptionLanguage.g:5579:2: ( rule__BooleanLiteralRule__Alternatives_1 )
            // InternalDataDescriptionLanguage.g:5579:3: rule__BooleanLiteralRule__Alternatives_1
            {
            pushFollow(FOLLOW_2);
            rule__BooleanLiteralRule__Alternatives_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getBooleanLiteralRuleAccess().getAlternatives_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BooleanLiteralRule__Group__1__Impl"


    // $ANTLR start "rule__ConstraintRule__Group__0"
    // InternalDataDescriptionLanguage.g:5588:1: rule__ConstraintRule__Group__0 : rule__ConstraintRule__Group__0__Impl rule__ConstraintRule__Group__1 ;
    public final void rule__ConstraintRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5592:1: ( rule__ConstraintRule__Group__0__Impl rule__ConstraintRule__Group__1 )
            // InternalDataDescriptionLanguage.g:5593:2: rule__ConstraintRule__Group__0__Impl rule__ConstraintRule__Group__1
            {
            pushFollow(FOLLOW_52);
            rule__ConstraintRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__ConstraintRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ConstraintRule__Group__0"


    // $ANTLR start "rule__ConstraintRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:5600:1: rule__ConstraintRule__Group__0__Impl : ( '@' ) ;
    public final void rule__ConstraintRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5604:1: ( ( '@' ) )
            // InternalDataDescriptionLanguage.g:5605:1: ( '@' )
            {
            // InternalDataDescriptionLanguage.g:5605:1: ( '@' )
            // InternalDataDescriptionLanguage.g:5606:2: '@'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getConstraintRuleAccess().getCommercialAtKeyword_0()); 
            }
            match(input,63,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getConstraintRuleAccess().getCommercialAtKeyword_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ConstraintRule__Group__0__Impl"


    // $ANTLR start "rule__ConstraintRule__Group__1"
    // InternalDataDescriptionLanguage.g:5615:1: rule__ConstraintRule__Group__1 : rule__ConstraintRule__Group__1__Impl ;
    public final void rule__ConstraintRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5619:1: ( rule__ConstraintRule__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:5620:2: rule__ConstraintRule__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__ConstraintRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ConstraintRule__Group__1"


    // $ANTLR start "rule__ConstraintRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:5626:1: rule__ConstraintRule__Group__1__Impl : ( ruleInstanceLiteralRule ) ;
    public final void rule__ConstraintRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5630:1: ( ( ruleInstanceLiteralRule ) )
            // InternalDataDescriptionLanguage.g:5631:1: ( ruleInstanceLiteralRule )
            {
            // InternalDataDescriptionLanguage.g:5631:1: ( ruleInstanceLiteralRule )
            // InternalDataDescriptionLanguage.g:5632:2: ruleInstanceLiteralRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getConstraintRuleAccess().getInstanceLiteralRuleParserRuleCall_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleInstanceLiteralRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getConstraintRuleAccess().getInstanceLiteralRuleParserRuleCall_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ConstraintRule__Group__1__Impl"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__0"
    // InternalDataDescriptionLanguage.g:5642:1: rule__EnumTypeDefinitionRule__Group__0 : rule__EnumTypeDefinitionRule__Group__0__Impl rule__EnumTypeDefinitionRule__Group__1 ;
    public final void rule__EnumTypeDefinitionRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5646:1: ( rule__EnumTypeDefinitionRule__Group__0__Impl rule__EnumTypeDefinitionRule__Group__1 )
            // InternalDataDescriptionLanguage.g:5647:2: rule__EnumTypeDefinitionRule__Group__0__Impl rule__EnumTypeDefinitionRule__Group__1
            {
            pushFollow(FOLLOW_9);
            rule__EnumTypeDefinitionRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__0"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:5654:1: rule__EnumTypeDefinitionRule__Group__0__Impl : ( ( rule__EnumTypeDefinitionRule__ConstraintsAssignment_0 )* ) ;
    public final void rule__EnumTypeDefinitionRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5658:1: ( ( ( rule__EnumTypeDefinitionRule__ConstraintsAssignment_0 )* ) )
            // InternalDataDescriptionLanguage.g:5659:1: ( ( rule__EnumTypeDefinitionRule__ConstraintsAssignment_0 )* )
            {
            // InternalDataDescriptionLanguage.g:5659:1: ( ( rule__EnumTypeDefinitionRule__ConstraintsAssignment_0 )* )
            // InternalDataDescriptionLanguage.g:5660:2: ( rule__EnumTypeDefinitionRule__ConstraintsAssignment_0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getConstraintsAssignment_0()); 
            }
            // InternalDataDescriptionLanguage.g:5661:2: ( rule__EnumTypeDefinitionRule__ConstraintsAssignment_0 )*
            loop54:
            do {
                int alt54=2;
                int LA54_0 = input.LA(1);

                if ( (LA54_0==63) ) {
                    alt54=1;
                }


                switch (alt54) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:5661:3: rule__EnumTypeDefinitionRule__ConstraintsAssignment_0
            	    {
            	    pushFollow(FOLLOW_15);
            	    rule__EnumTypeDefinitionRule__ConstraintsAssignment_0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop54;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getConstraintsAssignment_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__0__Impl"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__1"
    // InternalDataDescriptionLanguage.g:5669:1: rule__EnumTypeDefinitionRule__Group__1 : rule__EnumTypeDefinitionRule__Group__1__Impl rule__EnumTypeDefinitionRule__Group__2 ;
    public final void rule__EnumTypeDefinitionRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5673:1: ( rule__EnumTypeDefinitionRule__Group__1__Impl rule__EnumTypeDefinitionRule__Group__2 )
            // InternalDataDescriptionLanguage.g:5674:2: rule__EnumTypeDefinitionRule__Group__1__Impl rule__EnumTypeDefinitionRule__Group__2
            {
            pushFollow(FOLLOW_53);
            rule__EnumTypeDefinitionRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__Group__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__1"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:5681:1: rule__EnumTypeDefinitionRule__Group__1__Impl : ( ( rule__EnumTypeDefinitionRule__ScaleAssignment_1 ) ) ;
    public final void rule__EnumTypeDefinitionRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5685:1: ( ( ( rule__EnumTypeDefinitionRule__ScaleAssignment_1 ) ) )
            // InternalDataDescriptionLanguage.g:5686:1: ( ( rule__EnumTypeDefinitionRule__ScaleAssignment_1 ) )
            {
            // InternalDataDescriptionLanguage.g:5686:1: ( ( rule__EnumTypeDefinitionRule__ScaleAssignment_1 ) )
            // InternalDataDescriptionLanguage.g:5687:2: ( rule__EnumTypeDefinitionRule__ScaleAssignment_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getScaleAssignment_1()); 
            }
            // InternalDataDescriptionLanguage.g:5688:2: ( rule__EnumTypeDefinitionRule__ScaleAssignment_1 )
            // InternalDataDescriptionLanguage.g:5688:3: rule__EnumTypeDefinitionRule__ScaleAssignment_1
            {
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__ScaleAssignment_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getScaleAssignment_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__1__Impl"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__2"
    // InternalDataDescriptionLanguage.g:5696:1: rule__EnumTypeDefinitionRule__Group__2 : rule__EnumTypeDefinitionRule__Group__2__Impl rule__EnumTypeDefinitionRule__Group__3 ;
    public final void rule__EnumTypeDefinitionRule__Group__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5700:1: ( rule__EnumTypeDefinitionRule__Group__2__Impl rule__EnumTypeDefinitionRule__Group__3 )
            // InternalDataDescriptionLanguage.g:5701:2: rule__EnumTypeDefinitionRule__Group__2__Impl rule__EnumTypeDefinitionRule__Group__3
            {
            pushFollow(FOLLOW_5);
            rule__EnumTypeDefinitionRule__Group__2__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__Group__3();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__2"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__2__Impl"
    // InternalDataDescriptionLanguage.g:5708:1: rule__EnumTypeDefinitionRule__Group__2__Impl : ( 'enum' ) ;
    public final void rule__EnumTypeDefinitionRule__Group__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5712:1: ( ( 'enum' ) )
            // InternalDataDescriptionLanguage.g:5713:1: ( 'enum' )
            {
            // InternalDataDescriptionLanguage.g:5713:1: ( 'enum' )
            // InternalDataDescriptionLanguage.g:5714:2: 'enum'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getEnumKeyword_2()); 
            }
            match(input,47,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getEnumKeyword_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__2__Impl"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__3"
    // InternalDataDescriptionLanguage.g:5723:1: rule__EnumTypeDefinitionRule__Group__3 : rule__EnumTypeDefinitionRule__Group__3__Impl rule__EnumTypeDefinitionRule__Group__4 ;
    public final void rule__EnumTypeDefinitionRule__Group__3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5727:1: ( rule__EnumTypeDefinitionRule__Group__3__Impl rule__EnumTypeDefinitionRule__Group__4 )
            // InternalDataDescriptionLanguage.g:5728:2: rule__EnumTypeDefinitionRule__Group__3__Impl rule__EnumTypeDefinitionRule__Group__4
            {
            pushFollow(FOLLOW_44);
            rule__EnumTypeDefinitionRule__Group__3__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__Group__4();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__3"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__3__Impl"
    // InternalDataDescriptionLanguage.g:5735:1: rule__EnumTypeDefinitionRule__Group__3__Impl : ( ( rule__EnumTypeDefinitionRule__NameAssignment_3 ) ) ;
    public final void rule__EnumTypeDefinitionRule__Group__3__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5739:1: ( ( ( rule__EnumTypeDefinitionRule__NameAssignment_3 ) ) )
            // InternalDataDescriptionLanguage.g:5740:1: ( ( rule__EnumTypeDefinitionRule__NameAssignment_3 ) )
            {
            // InternalDataDescriptionLanguage.g:5740:1: ( ( rule__EnumTypeDefinitionRule__NameAssignment_3 ) )
            // InternalDataDescriptionLanguage.g:5741:2: ( rule__EnumTypeDefinitionRule__NameAssignment_3 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getNameAssignment_3()); 
            }
            // InternalDataDescriptionLanguage.g:5742:2: ( rule__EnumTypeDefinitionRule__NameAssignment_3 )
            // InternalDataDescriptionLanguage.g:5742:3: rule__EnumTypeDefinitionRule__NameAssignment_3
            {
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__NameAssignment_3();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getNameAssignment_3()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__3__Impl"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__4"
    // InternalDataDescriptionLanguage.g:5750:1: rule__EnumTypeDefinitionRule__Group__4 : rule__EnumTypeDefinitionRule__Group__4__Impl rule__EnumTypeDefinitionRule__Group__5 ;
    public final void rule__EnumTypeDefinitionRule__Group__4() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5754:1: ( rule__EnumTypeDefinitionRule__Group__4__Impl rule__EnumTypeDefinitionRule__Group__5 )
            // InternalDataDescriptionLanguage.g:5755:2: rule__EnumTypeDefinitionRule__Group__4__Impl rule__EnumTypeDefinitionRule__Group__5
            {
            pushFollow(FOLLOW_5);
            rule__EnumTypeDefinitionRule__Group__4__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__Group__5();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__4"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__4__Impl"
    // InternalDataDescriptionLanguage.g:5762:1: rule__EnumTypeDefinitionRule__Group__4__Impl : ( '(' ) ;
    public final void rule__EnumTypeDefinitionRule__Group__4__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5766:1: ( ( '(' ) )
            // InternalDataDescriptionLanguage.g:5767:1: ( '(' )
            {
            // InternalDataDescriptionLanguage.g:5767:1: ( '(' )
            // InternalDataDescriptionLanguage.g:5768:2: '('
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getLeftParenthesisKeyword_4()); 
            }
            match(input,54,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getLeftParenthesisKeyword_4()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__4__Impl"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__5"
    // InternalDataDescriptionLanguage.g:5777:1: rule__EnumTypeDefinitionRule__Group__5 : rule__EnumTypeDefinitionRule__Group__5__Impl rule__EnumTypeDefinitionRule__Group__6 ;
    public final void rule__EnumTypeDefinitionRule__Group__5() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5781:1: ( rule__EnumTypeDefinitionRule__Group__5__Impl rule__EnumTypeDefinitionRule__Group__6 )
            // InternalDataDescriptionLanguage.g:5782:2: rule__EnumTypeDefinitionRule__Group__5__Impl rule__EnumTypeDefinitionRule__Group__6
            {
            pushFollow(FOLLOW_54);
            rule__EnumTypeDefinitionRule__Group__5__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__Group__6();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__5"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__5__Impl"
    // InternalDataDescriptionLanguage.g:5789:1: rule__EnumTypeDefinitionRule__Group__5__Impl : ( ( rule__EnumTypeDefinitionRule__LiteralsAssignment_5 ) ) ;
    public final void rule__EnumTypeDefinitionRule__Group__5__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5793:1: ( ( ( rule__EnumTypeDefinitionRule__LiteralsAssignment_5 ) ) )
            // InternalDataDescriptionLanguage.g:5794:1: ( ( rule__EnumTypeDefinitionRule__LiteralsAssignment_5 ) )
            {
            // InternalDataDescriptionLanguage.g:5794:1: ( ( rule__EnumTypeDefinitionRule__LiteralsAssignment_5 ) )
            // InternalDataDescriptionLanguage.g:5795:2: ( rule__EnumTypeDefinitionRule__LiteralsAssignment_5 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getLiteralsAssignment_5()); 
            }
            // InternalDataDescriptionLanguage.g:5796:2: ( rule__EnumTypeDefinitionRule__LiteralsAssignment_5 )
            // InternalDataDescriptionLanguage.g:5796:3: rule__EnumTypeDefinitionRule__LiteralsAssignment_5
            {
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__LiteralsAssignment_5();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getLiteralsAssignment_5()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__5__Impl"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__6"
    // InternalDataDescriptionLanguage.g:5804:1: rule__EnumTypeDefinitionRule__Group__6 : rule__EnumTypeDefinitionRule__Group__6__Impl rule__EnumTypeDefinitionRule__Group__7 ;
    public final void rule__EnumTypeDefinitionRule__Group__6() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5808:1: ( rule__EnumTypeDefinitionRule__Group__6__Impl rule__EnumTypeDefinitionRule__Group__7 )
            // InternalDataDescriptionLanguage.g:5809:2: rule__EnumTypeDefinitionRule__Group__6__Impl rule__EnumTypeDefinitionRule__Group__7
            {
            pushFollow(FOLLOW_54);
            rule__EnumTypeDefinitionRule__Group__6__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__Group__7();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__6"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__6__Impl"
    // InternalDataDescriptionLanguage.g:5816:1: rule__EnumTypeDefinitionRule__Group__6__Impl : ( ( rule__EnumTypeDefinitionRule__Group_6__0 )* ) ;
    public final void rule__EnumTypeDefinitionRule__Group__6__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5820:1: ( ( ( rule__EnumTypeDefinitionRule__Group_6__0 )* ) )
            // InternalDataDescriptionLanguage.g:5821:1: ( ( rule__EnumTypeDefinitionRule__Group_6__0 )* )
            {
            // InternalDataDescriptionLanguage.g:5821:1: ( ( rule__EnumTypeDefinitionRule__Group_6__0 )* )
            // InternalDataDescriptionLanguage.g:5822:2: ( rule__EnumTypeDefinitionRule__Group_6__0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getGroup_6()); 
            }
            // InternalDataDescriptionLanguage.g:5823:2: ( rule__EnumTypeDefinitionRule__Group_6__0 )*
            loop55:
            do {
                int alt55=2;
                int LA55_0 = input.LA(1);

                if ( (LA55_0==58) ) {
                    alt55=1;
                }


                switch (alt55) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:5823:3: rule__EnumTypeDefinitionRule__Group_6__0
            	    {
            	    pushFollow(FOLLOW_42);
            	    rule__EnumTypeDefinitionRule__Group_6__0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop55;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getGroup_6()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__6__Impl"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__7"
    // InternalDataDescriptionLanguage.g:5831:1: rule__EnumTypeDefinitionRule__Group__7 : rule__EnumTypeDefinitionRule__Group__7__Impl rule__EnumTypeDefinitionRule__Group__8 ;
    public final void rule__EnumTypeDefinitionRule__Group__7() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5835:1: ( rule__EnumTypeDefinitionRule__Group__7__Impl rule__EnumTypeDefinitionRule__Group__8 )
            // InternalDataDescriptionLanguage.g:5836:2: rule__EnumTypeDefinitionRule__Group__7__Impl rule__EnumTypeDefinitionRule__Group__8
            {
            pushFollow(FOLLOW_14);
            rule__EnumTypeDefinitionRule__Group__7__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__Group__8();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__7"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__7__Impl"
    // InternalDataDescriptionLanguage.g:5843:1: rule__EnumTypeDefinitionRule__Group__7__Impl : ( ')' ) ;
    public final void rule__EnumTypeDefinitionRule__Group__7__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5847:1: ( ( ')' ) )
            // InternalDataDescriptionLanguage.g:5848:1: ( ')' )
            {
            // InternalDataDescriptionLanguage.g:5848:1: ( ')' )
            // InternalDataDescriptionLanguage.g:5849:2: ')'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getRightParenthesisKeyword_7()); 
            }
            match(input,55,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getRightParenthesisKeyword_7()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__7__Impl"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__8"
    // InternalDataDescriptionLanguage.g:5858:1: rule__EnumTypeDefinitionRule__Group__8 : rule__EnumTypeDefinitionRule__Group__8__Impl ;
    public final void rule__EnumTypeDefinitionRule__Group__8() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5862:1: ( rule__EnumTypeDefinitionRule__Group__8__Impl )
            // InternalDataDescriptionLanguage.g:5863:2: rule__EnumTypeDefinitionRule__Group__8__Impl
            {
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__Group__8__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__8"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group__8__Impl"
    // InternalDataDescriptionLanguage.g:5869:1: rule__EnumTypeDefinitionRule__Group__8__Impl : ( ';' ) ;
    public final void rule__EnumTypeDefinitionRule__Group__8__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5873:1: ( ( ';' ) )
            // InternalDataDescriptionLanguage.g:5874:1: ( ';' )
            {
            // InternalDataDescriptionLanguage.g:5874:1: ( ';' )
            // InternalDataDescriptionLanguage.g:5875:2: ';'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getSemicolonKeyword_8()); 
            }
            match(input,44,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getSemicolonKeyword_8()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group__8__Impl"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group_6__0"
    // InternalDataDescriptionLanguage.g:5885:1: rule__EnumTypeDefinitionRule__Group_6__0 : rule__EnumTypeDefinitionRule__Group_6__0__Impl rule__EnumTypeDefinitionRule__Group_6__1 ;
    public final void rule__EnumTypeDefinitionRule__Group_6__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5889:1: ( rule__EnumTypeDefinitionRule__Group_6__0__Impl rule__EnumTypeDefinitionRule__Group_6__1 )
            // InternalDataDescriptionLanguage.g:5890:2: rule__EnumTypeDefinitionRule__Group_6__0__Impl rule__EnumTypeDefinitionRule__Group_6__1
            {
            pushFollow(FOLLOW_5);
            rule__EnumTypeDefinitionRule__Group_6__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__Group_6__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group_6__0"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group_6__0__Impl"
    // InternalDataDescriptionLanguage.g:5897:1: rule__EnumTypeDefinitionRule__Group_6__0__Impl : ( ',' ) ;
    public final void rule__EnumTypeDefinitionRule__Group_6__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5901:1: ( ( ',' ) )
            // InternalDataDescriptionLanguage.g:5902:1: ( ',' )
            {
            // InternalDataDescriptionLanguage.g:5902:1: ( ',' )
            // InternalDataDescriptionLanguage.g:5903:2: ','
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getCommaKeyword_6_0()); 
            }
            match(input,58,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getCommaKeyword_6_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group_6__0__Impl"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group_6__1"
    // InternalDataDescriptionLanguage.g:5912:1: rule__EnumTypeDefinitionRule__Group_6__1 : rule__EnumTypeDefinitionRule__Group_6__1__Impl ;
    public final void rule__EnumTypeDefinitionRule__Group_6__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5916:1: ( rule__EnumTypeDefinitionRule__Group_6__1__Impl )
            // InternalDataDescriptionLanguage.g:5917:2: rule__EnumTypeDefinitionRule__Group_6__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__Group_6__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group_6__1"


    // $ANTLR start "rule__EnumTypeDefinitionRule__Group_6__1__Impl"
    // InternalDataDescriptionLanguage.g:5923:1: rule__EnumTypeDefinitionRule__Group_6__1__Impl : ( ( rule__EnumTypeDefinitionRule__LiteralsAssignment_6_1 ) ) ;
    public final void rule__EnumTypeDefinitionRule__Group_6__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5927:1: ( ( ( rule__EnumTypeDefinitionRule__LiteralsAssignment_6_1 ) ) )
            // InternalDataDescriptionLanguage.g:5928:1: ( ( rule__EnumTypeDefinitionRule__LiteralsAssignment_6_1 ) )
            {
            // InternalDataDescriptionLanguage.g:5928:1: ( ( rule__EnumTypeDefinitionRule__LiteralsAssignment_6_1 ) )
            // InternalDataDescriptionLanguage.g:5929:2: ( rule__EnumTypeDefinitionRule__LiteralsAssignment_6_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getLiteralsAssignment_6_1()); 
            }
            // InternalDataDescriptionLanguage.g:5930:2: ( rule__EnumTypeDefinitionRule__LiteralsAssignment_6_1 )
            // InternalDataDescriptionLanguage.g:5930:3: rule__EnumTypeDefinitionRule__LiteralsAssignment_6_1
            {
            pushFollow(FOLLOW_2);
            rule__EnumTypeDefinitionRule__LiteralsAssignment_6_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getLiteralsAssignment_6_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__Group_6__1__Impl"


    // $ANTLR start "rule__ImportRule__Group__0"
    // InternalDataDescriptionLanguage.g:5939:1: rule__ImportRule__Group__0 : rule__ImportRule__Group__0__Impl rule__ImportRule__Group__1 ;
    public final void rule__ImportRule__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5943:1: ( rule__ImportRule__Group__0__Impl rule__ImportRule__Group__1 )
            // InternalDataDescriptionLanguage.g:5944:2: rule__ImportRule__Group__0__Impl rule__ImportRule__Group__1
            {
            pushFollow(FOLLOW_43);
            rule__ImportRule__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__ImportRule__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ImportRule__Group__0"


    // $ANTLR start "rule__ImportRule__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:5951:1: rule__ImportRule__Group__0__Impl : ( 'import' ) ;
    public final void rule__ImportRule__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5955:1: ( ( 'import' ) )
            // InternalDataDescriptionLanguage.g:5956:1: ( 'import' )
            {
            // InternalDataDescriptionLanguage.g:5956:1: ( 'import' )
            // InternalDataDescriptionLanguage.g:5957:2: 'import'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getImportRuleAccess().getImportKeyword_0()); 
            }
            match(input,64,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getImportRuleAccess().getImportKeyword_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ImportRule__Group__0__Impl"


    // $ANTLR start "rule__ImportRule__Group__1"
    // InternalDataDescriptionLanguage.g:5966:1: rule__ImportRule__Group__1 : rule__ImportRule__Group__1__Impl rule__ImportRule__Group__2 ;
    public final void rule__ImportRule__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5970:1: ( rule__ImportRule__Group__1__Impl rule__ImportRule__Group__2 )
            // InternalDataDescriptionLanguage.g:5971:2: rule__ImportRule__Group__1__Impl rule__ImportRule__Group__2
            {
            pushFollow(FOLLOW_55);
            rule__ImportRule__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__ImportRule__Group__2();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ImportRule__Group__1"


    // $ANTLR start "rule__ImportRule__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:5978:1: rule__ImportRule__Group__1__Impl : ( ( rule__ImportRule__LanguageAssignment_1 ) ) ;
    public final void rule__ImportRule__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5982:1: ( ( ( rule__ImportRule__LanguageAssignment_1 ) ) )
            // InternalDataDescriptionLanguage.g:5983:1: ( ( rule__ImportRule__LanguageAssignment_1 ) )
            {
            // InternalDataDescriptionLanguage.g:5983:1: ( ( rule__ImportRule__LanguageAssignment_1 ) )
            // InternalDataDescriptionLanguage.g:5984:2: ( rule__ImportRule__LanguageAssignment_1 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getImportRuleAccess().getLanguageAssignment_1()); 
            }
            // InternalDataDescriptionLanguage.g:5985:2: ( rule__ImportRule__LanguageAssignment_1 )
            // InternalDataDescriptionLanguage.g:5985:3: rule__ImportRule__LanguageAssignment_1
            {
            pushFollow(FOLLOW_2);
            rule__ImportRule__LanguageAssignment_1();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getImportRuleAccess().getLanguageAssignment_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ImportRule__Group__1__Impl"


    // $ANTLR start "rule__ImportRule__Group__2"
    // InternalDataDescriptionLanguage.g:5993:1: rule__ImportRule__Group__2 : rule__ImportRule__Group__2__Impl rule__ImportRule__Group__3 ;
    public final void rule__ImportRule__Group__2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:5997:1: ( rule__ImportRule__Group__2__Impl rule__ImportRule__Group__3 )
            // InternalDataDescriptionLanguage.g:5998:2: rule__ImportRule__Group__2__Impl rule__ImportRule__Group__3
            {
            pushFollow(FOLLOW_5);
            rule__ImportRule__Group__2__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__ImportRule__Group__3();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ImportRule__Group__2"


    // $ANTLR start "rule__ImportRule__Group__2__Impl"
    // InternalDataDescriptionLanguage.g:6005:1: rule__ImportRule__Group__2__Impl : ( 'from' ) ;
    public final void rule__ImportRule__Group__2__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6009:1: ( ( 'from' ) )
            // InternalDataDescriptionLanguage.g:6010:1: ( 'from' )
            {
            // InternalDataDescriptionLanguage.g:6010:1: ( 'from' )
            // InternalDataDescriptionLanguage.g:6011:2: 'from'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getImportRuleAccess().getFromKeyword_2()); 
            }
            match(input,65,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getImportRuleAccess().getFromKeyword_2()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ImportRule__Group__2__Impl"


    // $ANTLR start "rule__ImportRule__Group__3"
    // InternalDataDescriptionLanguage.g:6020:1: rule__ImportRule__Group__3 : rule__ImportRule__Group__3__Impl rule__ImportRule__Group__4 ;
    public final void rule__ImportRule__Group__3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6024:1: ( rule__ImportRule__Group__3__Impl rule__ImportRule__Group__4 )
            // InternalDataDescriptionLanguage.g:6025:2: rule__ImportRule__Group__3__Impl rule__ImportRule__Group__4
            {
            pushFollow(FOLLOW_14);
            rule__ImportRule__Group__3__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__ImportRule__Group__4();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ImportRule__Group__3"


    // $ANTLR start "rule__ImportRule__Group__3__Impl"
    // InternalDataDescriptionLanguage.g:6032:1: rule__ImportRule__Group__3__Impl : ( ( rule__ImportRule__ImportedNamespaceAssignment_3 ) ) ;
    public final void rule__ImportRule__Group__3__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6036:1: ( ( ( rule__ImportRule__ImportedNamespaceAssignment_3 ) ) )
            // InternalDataDescriptionLanguage.g:6037:1: ( ( rule__ImportRule__ImportedNamespaceAssignment_3 ) )
            {
            // InternalDataDescriptionLanguage.g:6037:1: ( ( rule__ImportRule__ImportedNamespaceAssignment_3 ) )
            // InternalDataDescriptionLanguage.g:6038:2: ( rule__ImportRule__ImportedNamespaceAssignment_3 )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getImportRuleAccess().getImportedNamespaceAssignment_3()); 
            }
            // InternalDataDescriptionLanguage.g:6039:2: ( rule__ImportRule__ImportedNamespaceAssignment_3 )
            // InternalDataDescriptionLanguage.g:6039:3: rule__ImportRule__ImportedNamespaceAssignment_3
            {
            pushFollow(FOLLOW_2);
            rule__ImportRule__ImportedNamespaceAssignment_3();

            state._fsp--;
            if (state.failed) return ;

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getImportRuleAccess().getImportedNamespaceAssignment_3()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ImportRule__Group__3__Impl"


    // $ANTLR start "rule__ImportRule__Group__4"
    // InternalDataDescriptionLanguage.g:6047:1: rule__ImportRule__Group__4 : rule__ImportRule__Group__4__Impl ;
    public final void rule__ImportRule__Group__4() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6051:1: ( rule__ImportRule__Group__4__Impl )
            // InternalDataDescriptionLanguage.g:6052:2: rule__ImportRule__Group__4__Impl
            {
            pushFollow(FOLLOW_2);
            rule__ImportRule__Group__4__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ImportRule__Group__4"


    // $ANTLR start "rule__ImportRule__Group__4__Impl"
    // InternalDataDescriptionLanguage.g:6058:1: rule__ImportRule__Group__4__Impl : ( ';' ) ;
    public final void rule__ImportRule__Group__4__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6062:1: ( ( ';' ) )
            // InternalDataDescriptionLanguage.g:6063:1: ( ';' )
            {
            // InternalDataDescriptionLanguage.g:6063:1: ( ';' )
            // InternalDataDescriptionLanguage.g:6064:2: ';'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getImportRuleAccess().getSemicolonKeyword_4()); 
            }
            match(input,44,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getImportRuleAccess().getSemicolonKeyword_4()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ImportRule__Group__4__Impl"


    // $ANTLR start "rule__QualifiedName__Group__0"
    // InternalDataDescriptionLanguage.g:6074:1: rule__QualifiedName__Group__0 : rule__QualifiedName__Group__0__Impl rule__QualifiedName__Group__1 ;
    public final void rule__QualifiedName__Group__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6078:1: ( rule__QualifiedName__Group__0__Impl rule__QualifiedName__Group__1 )
            // InternalDataDescriptionLanguage.g:6079:2: rule__QualifiedName__Group__0__Impl rule__QualifiedName__Group__1
            {
            pushFollow(FOLLOW_46);
            rule__QualifiedName__Group__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__QualifiedName__Group__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__QualifiedName__Group__0"


    // $ANTLR start "rule__QualifiedName__Group__0__Impl"
    // InternalDataDescriptionLanguage.g:6086:1: rule__QualifiedName__Group__0__Impl : ( ruleStringOrId ) ;
    public final void rule__QualifiedName__Group__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6090:1: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:6091:1: ( ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:6091:1: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:6092:2: ruleStringOrId
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getQualifiedNameAccess().getStringOrIdParserRuleCall_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getQualifiedNameAccess().getStringOrIdParserRuleCall_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__QualifiedName__Group__0__Impl"


    // $ANTLR start "rule__QualifiedName__Group__1"
    // InternalDataDescriptionLanguage.g:6101:1: rule__QualifiedName__Group__1 : rule__QualifiedName__Group__1__Impl ;
    public final void rule__QualifiedName__Group__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6105:1: ( rule__QualifiedName__Group__1__Impl )
            // InternalDataDescriptionLanguage.g:6106:2: rule__QualifiedName__Group__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__QualifiedName__Group__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__QualifiedName__Group__1"


    // $ANTLR start "rule__QualifiedName__Group__1__Impl"
    // InternalDataDescriptionLanguage.g:6112:1: rule__QualifiedName__Group__1__Impl : ( ( rule__QualifiedName__Group_1__0 )* ) ;
    public final void rule__QualifiedName__Group__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6116:1: ( ( ( rule__QualifiedName__Group_1__0 )* ) )
            // InternalDataDescriptionLanguage.g:6117:1: ( ( rule__QualifiedName__Group_1__0 )* )
            {
            // InternalDataDescriptionLanguage.g:6117:1: ( ( rule__QualifiedName__Group_1__0 )* )
            // InternalDataDescriptionLanguage.g:6118:2: ( rule__QualifiedName__Group_1__0 )*
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getQualifiedNameAccess().getGroup_1()); 
            }
            // InternalDataDescriptionLanguage.g:6119:2: ( rule__QualifiedName__Group_1__0 )*
            loop56:
            do {
                int alt56=2;
                int LA56_0 = input.LA(1);

                if ( (LA56_0==61) ) {
                    alt56=1;
                }


                switch (alt56) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:6119:3: rule__QualifiedName__Group_1__0
            	    {
            	    pushFollow(FOLLOW_47);
            	    rule__QualifiedName__Group_1__0();

            	    state._fsp--;
            	    if (state.failed) return ;

            	    }
            	    break;

            	default :
            	    break loop56;
                }
            } while (true);

            if ( state.backtracking==0 ) {
               after(grammarAccess.getQualifiedNameAccess().getGroup_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__QualifiedName__Group__1__Impl"


    // $ANTLR start "rule__QualifiedName__Group_1__0"
    // InternalDataDescriptionLanguage.g:6128:1: rule__QualifiedName__Group_1__0 : rule__QualifiedName__Group_1__0__Impl rule__QualifiedName__Group_1__1 ;
    public final void rule__QualifiedName__Group_1__0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6132:1: ( rule__QualifiedName__Group_1__0__Impl rule__QualifiedName__Group_1__1 )
            // InternalDataDescriptionLanguage.g:6133:2: rule__QualifiedName__Group_1__0__Impl rule__QualifiedName__Group_1__1
            {
            pushFollow(FOLLOW_5);
            rule__QualifiedName__Group_1__0__Impl();

            state._fsp--;
            if (state.failed) return ;
            pushFollow(FOLLOW_2);
            rule__QualifiedName__Group_1__1();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__QualifiedName__Group_1__0"


    // $ANTLR start "rule__QualifiedName__Group_1__0__Impl"
    // InternalDataDescriptionLanguage.g:6140:1: rule__QualifiedName__Group_1__0__Impl : ( '.' ) ;
    public final void rule__QualifiedName__Group_1__0__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6144:1: ( ( '.' ) )
            // InternalDataDescriptionLanguage.g:6145:1: ( '.' )
            {
            // InternalDataDescriptionLanguage.g:6145:1: ( '.' )
            // InternalDataDescriptionLanguage.g:6146:2: '.'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getQualifiedNameAccess().getFullStopKeyword_1_0()); 
            }
            match(input,61,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getQualifiedNameAccess().getFullStopKeyword_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__QualifiedName__Group_1__0__Impl"


    // $ANTLR start "rule__QualifiedName__Group_1__1"
    // InternalDataDescriptionLanguage.g:6155:1: rule__QualifiedName__Group_1__1 : rule__QualifiedName__Group_1__1__Impl ;
    public final void rule__QualifiedName__Group_1__1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6159:1: ( rule__QualifiedName__Group_1__1__Impl )
            // InternalDataDescriptionLanguage.g:6160:2: rule__QualifiedName__Group_1__1__Impl
            {
            pushFollow(FOLLOW_2);
            rule__QualifiedName__Group_1__1__Impl();

            state._fsp--;
            if (state.failed) return ;

            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__QualifiedName__Group_1__1"


    // $ANTLR start "rule__QualifiedName__Group_1__1__Impl"
    // InternalDataDescriptionLanguage.g:6166:1: rule__QualifiedName__Group_1__1__Impl : ( ruleStringOrId ) ;
    public final void rule__QualifiedName__Group_1__1__Impl() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6170:1: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:6171:1: ( ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:6171:1: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:6172:2: ruleStringOrId
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getQualifiedNameAccess().getStringOrIdParserRuleCall_1_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getQualifiedNameAccess().getStringOrIdParserRuleCall_1_1()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__QualifiedName__Group_1__1__Impl"


    // $ANTLR start "rule__DataDescriptionModelRule__ImportsAssignment_0"
    // InternalDataDescriptionLanguage.g:6182:1: rule__DataDescriptionModelRule__ImportsAssignment_0 : ( ruleImportRule ) ;
    public final void rule__DataDescriptionModelRule__ImportsAssignment_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6186:1: ( ( ruleImportRule ) )
            // InternalDataDescriptionLanguage.g:6187:2: ( ruleImportRule )
            {
            // InternalDataDescriptionLanguage.g:6187:2: ( ruleImportRule )
            // InternalDataDescriptionLanguage.g:6188:3: ruleImportRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getImportsImportRuleParserRuleCall_0_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleImportRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getImportsImportRuleParserRuleCall_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__ImportsAssignment_0"


    // $ANTLR start "rule__DataDescriptionModelRule__NameAssignment_2"
    // InternalDataDescriptionLanguage.g:6197:1: rule__DataDescriptionModelRule__NameAssignment_2 : ( ruleQualifiedName ) ;
    public final void rule__DataDescriptionModelRule__NameAssignment_2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6201:1: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:6202:2: ( ruleQualifiedName )
            {
            // InternalDataDescriptionLanguage.g:6202:2: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:6203:3: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getNameQualifiedNameParserRuleCall_2_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getNameQualifiedNameParserRuleCall_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__NameAssignment_2"


    // $ANTLR start "rule__DataDescriptionModelRule__TypesAssignment_4_2"
    // InternalDataDescriptionLanguage.g:6212:1: rule__DataDescriptionModelRule__TypesAssignment_4_2 : ( ruleDataTypeDefinitionRule ) ;
    public final void rule__DataDescriptionModelRule__TypesAssignment_4_2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6216:1: ( ( ruleDataTypeDefinitionRule ) )
            // InternalDataDescriptionLanguage.g:6217:2: ( ruleDataTypeDefinitionRule )
            {
            // InternalDataDescriptionLanguage.g:6217:2: ( ruleDataTypeDefinitionRule )
            // InternalDataDescriptionLanguage.g:6218:3: ruleDataTypeDefinitionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getTypesDataTypeDefinitionRuleParserRuleCall_4_2_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleDataTypeDefinitionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getTypesDataTypeDefinitionRuleParserRuleCall_4_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__TypesAssignment_4_2"


    // $ANTLR start "rule__DataDescriptionModelRule__DescriptionsAssignment_5_2"
    // InternalDataDescriptionLanguage.g:6227:1: rule__DataDescriptionModelRule__DescriptionsAssignment_5_2 : ( ruleDataDescriptionRule ) ;
    public final void rule__DataDescriptionModelRule__DescriptionsAssignment_5_2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6231:1: ( ( ruleDataDescriptionRule ) )
            // InternalDataDescriptionLanguage.g:6232:2: ( ruleDataDescriptionRule )
            {
            // InternalDataDescriptionLanguage.g:6232:2: ( ruleDataDescriptionRule )
            // InternalDataDescriptionLanguage.g:6233:3: ruleDataDescriptionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getDescriptionsDataDescriptionRuleParserRuleCall_5_2_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleDataDescriptionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getDescriptionsDataDescriptionRuleParserRuleCall_5_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__DescriptionsAssignment_5_2"


    // $ANTLR start "rule__DataDescriptionModelRule__ConstraintsAssignment_6_2_0"
    // InternalDataDescriptionLanguage.g:6242:1: rule__DataDescriptionModelRule__ConstraintsAssignment_6_2_0 : ( ruleCallRule ) ;
    public final void rule__DataDescriptionModelRule__ConstraintsAssignment_6_2_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6246:1: ( ( ruleCallRule ) )
            // InternalDataDescriptionLanguage.g:6247:2: ( ruleCallRule )
            {
            // InternalDataDescriptionLanguage.g:6247:2: ( ruleCallRule )
            // InternalDataDescriptionLanguage.g:6248:3: ruleCallRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getDataDescriptionModelRuleAccess().getConstraintsCallRuleParserRuleCall_6_2_0_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleCallRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getDataDescriptionModelRuleAccess().getConstraintsCallRuleParserRuleCall_6_2_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__DataDescriptionModelRule__ConstraintsAssignment_6_2_0"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__ConstraintsAssignment_0"
    // InternalDataDescriptionLanguage.g:6257:1: rule__BaseDataTypeTypeDefinitionRule__ConstraintsAssignment_0 : ( ruleConstraintRule ) ;
    public final void rule__BaseDataTypeTypeDefinitionRule__ConstraintsAssignment_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6261:1: ( ( ruleConstraintRule ) )
            // InternalDataDescriptionLanguage.g:6262:2: ( ruleConstraintRule )
            {
            // InternalDataDescriptionLanguage.g:6262:2: ( ruleConstraintRule )
            // InternalDataDescriptionLanguage.g:6263:3: ruleConstraintRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleConstraintRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__ConstraintsAssignment_0"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__ScaleAssignment_1"
    // InternalDataDescriptionLanguage.g:6272:1: rule__BaseDataTypeTypeDefinitionRule__ScaleAssignment_1 : ( ruleScaleType ) ;
    public final void rule__BaseDataTypeTypeDefinitionRule__ScaleAssignment_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6276:1: ( ( ruleScaleType ) )
            // InternalDataDescriptionLanguage.g:6277:2: ( ruleScaleType )
            {
            // InternalDataDescriptionLanguage.g:6277:2: ( ruleScaleType )
            // InternalDataDescriptionLanguage.g:6278:3: ruleScaleType
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getScaleScaleTypeEnumRuleCall_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleScaleType();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getScaleScaleTypeEnumRuleCall_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__ScaleAssignment_1"


    // $ANTLR start "rule__BaseDataTypeTypeDefinitionRule__NameAssignment_3"
    // InternalDataDescriptionLanguage.g:6287:1: rule__BaseDataTypeTypeDefinitionRule__NameAssignment_3 : ( ruleStringOrId ) ;
    public final void rule__BaseDataTypeTypeDefinitionRule__NameAssignment_3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6291:1: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:6292:2: ( ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:6292:2: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:6293:3: ruleStringOrId
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getNameStringOrIdParserRuleCall_3_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getNameStringOrIdParserRuleCall_3_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataTypeTypeDefinitionRule__NameAssignment_3"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__ConstraintsAssignment_0"
    // InternalDataDescriptionLanguage.g:6302:1: rule__TypedBaseDataDescriptionRule__ConstraintsAssignment_0 : ( ruleConstraintRule ) ;
    public final void rule__TypedBaseDataDescriptionRule__ConstraintsAssignment_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6306:1: ( ( ruleConstraintRule ) )
            // InternalDataDescriptionLanguage.g:6307:2: ( ruleConstraintRule )
            {
            // InternalDataDescriptionLanguage.g:6307:2: ( ruleConstraintRule )
            // InternalDataDescriptionLanguage.g:6308:3: ruleConstraintRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleConstraintRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__ConstraintsAssignment_0"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__RepresentationAssignment_1"
    // InternalDataDescriptionLanguage.g:6317:1: rule__TypedBaseDataDescriptionRule__RepresentationAssignment_1 : ( ruleRepresentationType ) ;
    public final void rule__TypedBaseDataDescriptionRule__RepresentationAssignment_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6321:1: ( ( ruleRepresentationType ) )
            // InternalDataDescriptionLanguage.g:6322:2: ( ruleRepresentationType )
            {
            // InternalDataDescriptionLanguage.g:6322:2: ( ruleRepresentationType )
            // InternalDataDescriptionLanguage.g:6323:3: ruleRepresentationType
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getRepresentationRepresentationTypeEnumRuleCall_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleRepresentationType();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getRepresentationRepresentationTypeEnumRuleCall_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__RepresentationAssignment_1"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__NameAssignment_3"
    // InternalDataDescriptionLanguage.g:6332:1: rule__TypedBaseDataDescriptionRule__NameAssignment_3 : ( ruleStringOrId ) ;
    public final void rule__TypedBaseDataDescriptionRule__NameAssignment_3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6336:1: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:6337:2: ( ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:6337:2: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:6338:3: ruleStringOrId
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getNameStringOrIdParserRuleCall_3_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getNameStringOrIdParserRuleCall_3_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__NameAssignment_3"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__TypeAssignment_5_0_1"
    // InternalDataDescriptionLanguage.g:6347:1: rule__TypedBaseDataDescriptionRule__TypeAssignment_5_0_1 : ( ( ruleQualifiedName ) ) ;
    public final void rule__TypedBaseDataDescriptionRule__TypeAssignment_5_0_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6351:1: ( ( ( ruleQualifiedName ) ) )
            // InternalDataDescriptionLanguage.g:6352:2: ( ( ruleQualifiedName ) )
            {
            // InternalDataDescriptionLanguage.g:6352:2: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:6353:3: ( ruleQualifiedName )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeDataTypeTypeDefinitionCrossReference_5_0_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:6354:3: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:6355:4: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeDataTypeTypeDefinitionQualifiedNameParserRuleCall_5_0_1_0_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeDataTypeTypeDefinitionQualifiedNameParserRuleCall_5_0_1_0_1()); 
            }

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeDataTypeTypeDefinitionCrossReference_5_0_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__TypeAssignment_5_0_1"


    // $ANTLR start "rule__TypedBaseDataDescriptionRule__TypeAssignment_5_1_1"
    // InternalDataDescriptionLanguage.g:6366:1: rule__TypedBaseDataDescriptionRule__TypeAssignment_5_1_1 : ( ( ruleQualifiedName ) ) ;
    public final void rule__TypedBaseDataDescriptionRule__TypeAssignment_5_1_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6370:1: ( ( ( ruleQualifiedName ) ) )
            // InternalDataDescriptionLanguage.g:6371:2: ( ( ruleQualifiedName ) )
            {
            // InternalDataDescriptionLanguage.g:6371:2: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:6372:3: ( ruleQualifiedName )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeEnumDefinitionCrossReference_5_1_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:6373:3: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:6374:4: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeEnumDefinitionQualifiedNameParserRuleCall_5_1_1_0_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeEnumDefinitionQualifiedNameParserRuleCall_5_1_1_0_1()); 
            }

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeEnumDefinitionCrossReference_5_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__TypedBaseDataDescriptionRule__TypeAssignment_5_1_1"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__ConstraintsAssignment_0"
    // InternalDataDescriptionLanguage.g:6385:1: rule__UntypedBaseDataDescriptionRule__ConstraintsAssignment_0 : ( ruleConstraintRule ) ;
    public final void rule__UntypedBaseDataDescriptionRule__ConstraintsAssignment_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6389:1: ( ( ruleConstraintRule ) )
            // InternalDataDescriptionLanguage.g:6390:2: ( ruleConstraintRule )
            {
            // InternalDataDescriptionLanguage.g:6390:2: ( ruleConstraintRule )
            // InternalDataDescriptionLanguage.g:6391:3: ruleConstraintRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleConstraintRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__ConstraintsAssignment_0"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__ScaleAssignment_1"
    // InternalDataDescriptionLanguage.g:6400:1: rule__UntypedBaseDataDescriptionRule__ScaleAssignment_1 : ( ruleScaleType ) ;
    public final void rule__UntypedBaseDataDescriptionRule__ScaleAssignment_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6404:1: ( ( ruleScaleType ) )
            // InternalDataDescriptionLanguage.g:6405:2: ( ruleScaleType )
            {
            // InternalDataDescriptionLanguage.g:6405:2: ( ruleScaleType )
            // InternalDataDescriptionLanguage.g:6406:3: ruleScaleType
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getScaleScaleTypeEnumRuleCall_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleScaleType();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getScaleScaleTypeEnumRuleCall_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__ScaleAssignment_1"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__RepresentationAssignment_2"
    // InternalDataDescriptionLanguage.g:6415:1: rule__UntypedBaseDataDescriptionRule__RepresentationAssignment_2 : ( ruleRepresentationType ) ;
    public final void rule__UntypedBaseDataDescriptionRule__RepresentationAssignment_2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6419:1: ( ( ruleRepresentationType ) )
            // InternalDataDescriptionLanguage.g:6420:2: ( ruleRepresentationType )
            {
            // InternalDataDescriptionLanguage.g:6420:2: ( ruleRepresentationType )
            // InternalDataDescriptionLanguage.g:6421:3: ruleRepresentationType
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getRepresentationRepresentationTypeEnumRuleCall_2_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleRepresentationType();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getRepresentationRepresentationTypeEnumRuleCall_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__RepresentationAssignment_2"


    // $ANTLR start "rule__UntypedBaseDataDescriptionRule__NameAssignment_4"
    // InternalDataDescriptionLanguage.g:6430:1: rule__UntypedBaseDataDescriptionRule__NameAssignment_4 : ( ruleStringOrId ) ;
    public final void rule__UntypedBaseDataDescriptionRule__NameAssignment_4() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6434:1: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:6435:2: ( ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:6435:2: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:6436:3: ruleStringOrId
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getNameStringOrIdParserRuleCall_4_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getNameStringOrIdParserRuleCall_4_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UntypedBaseDataDescriptionRule__NameAssignment_4"


    // $ANTLR start "rule__StructuredDataDescriptionRule__ConstraintsAssignment_0"
    // InternalDataDescriptionLanguage.g:6445:1: rule__StructuredDataDescriptionRule__ConstraintsAssignment_0 : ( ruleConstraintRule ) ;
    public final void rule__StructuredDataDescriptionRule__ConstraintsAssignment_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6449:1: ( ( ruleConstraintRule ) )
            // InternalDataDescriptionLanguage.g:6450:2: ( ruleConstraintRule )
            {
            // InternalDataDescriptionLanguage.g:6450:2: ( ruleConstraintRule )
            // InternalDataDescriptionLanguage.g:6451:3: ruleConstraintRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleConstraintRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__ConstraintsAssignment_0"


    // $ANTLR start "rule__StructuredDataDescriptionRule__NameAssignment_2"
    // InternalDataDescriptionLanguage.g:6460:1: rule__StructuredDataDescriptionRule__NameAssignment_2 : ( ruleStringOrId ) ;
    public final void rule__StructuredDataDescriptionRule__NameAssignment_2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6464:1: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:6465:2: ( ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:6465:2: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:6466:3: ruleStringOrId
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleAccess().getNameStringOrIdParserRuleCall_2_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleAccess().getNameStringOrIdParserRuleCall_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__NameAssignment_2"


    // $ANTLR start "rule__StructuredDataDescriptionRule__TypeAssignment_5"
    // InternalDataDescriptionLanguage.g:6475:1: rule__StructuredDataDescriptionRule__TypeAssignment_5 : ( ( ruleQualifiedName ) ) ;
    public final void rule__StructuredDataDescriptionRule__TypeAssignment_5() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6479:1: ( ( ( ruleQualifiedName ) ) )
            // InternalDataDescriptionLanguage.g:6480:2: ( ( ruleQualifiedName ) )
            {
            // InternalDataDescriptionLanguage.g:6480:2: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:6481:3: ( ruleQualifiedName )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleAccess().getTypeClassDefinitionCrossReference_5_0()); 
            }
            // InternalDataDescriptionLanguage.g:6482:3: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:6483:4: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionRuleAccess().getTypeClassDefinitionQualifiedNameParserRuleCall_5_0_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleAccess().getTypeClassDefinitionQualifiedNameParserRuleCall_5_0_1()); 
            }

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionRuleAccess().getTypeClassDefinitionCrossReference_5_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionRule__TypeAssignment_5"


    // $ANTLR start "rule__OrExpressionRule__SubExpressionsAssignment_1_1_1"
    // InternalDataDescriptionLanguage.g:6494:1: rule__OrExpressionRule__SubExpressionsAssignment_1_1_1 : ( ruleXorExpressionRule ) ;
    public final void rule__OrExpressionRule__SubExpressionsAssignment_1_1_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6498:1: ( ( ruleXorExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6499:2: ( ruleXorExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6499:2: ( ruleXorExpressionRule )
            // InternalDataDescriptionLanguage.g:6500:3: ruleXorExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getOrExpressionRuleAccess().getSubExpressionsXorExpressionRuleParserRuleCall_1_1_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleXorExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getOrExpressionRuleAccess().getSubExpressionsXorExpressionRuleParserRuleCall_1_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__OrExpressionRule__SubExpressionsAssignment_1_1_1"


    // $ANTLR start "rule__XorExpressionRule__SubExpressionsAssignment_1_1_1"
    // InternalDataDescriptionLanguage.g:6509:1: rule__XorExpressionRule__SubExpressionsAssignment_1_1_1 : ( ruleAndExpressionRule ) ;
    public final void rule__XorExpressionRule__SubExpressionsAssignment_1_1_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6513:1: ( ( ruleAndExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6514:2: ( ruleAndExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6514:2: ( ruleAndExpressionRule )
            // InternalDataDescriptionLanguage.g:6515:3: ruleAndExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getXorExpressionRuleAccess().getSubExpressionsAndExpressionRuleParserRuleCall_1_1_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleAndExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getXorExpressionRuleAccess().getSubExpressionsAndExpressionRuleParserRuleCall_1_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__XorExpressionRule__SubExpressionsAssignment_1_1_1"


    // $ANTLR start "rule__AndExpressionRule__SubExpressionsAssignment_1_1_1"
    // InternalDataDescriptionLanguage.g:6524:1: rule__AndExpressionRule__SubExpressionsAssignment_1_1_1 : ( ruleNotExpressionRule ) ;
    public final void rule__AndExpressionRule__SubExpressionsAssignment_1_1_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6528:1: ( ( ruleNotExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6529:2: ( ruleNotExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6529:2: ( ruleNotExpressionRule )
            // InternalDataDescriptionLanguage.g:6530:3: ruleNotExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAndExpressionRuleAccess().getSubExpressionsNotExpressionRuleParserRuleCall_1_1_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleNotExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAndExpressionRuleAccess().getSubExpressionsNotExpressionRuleParserRuleCall_1_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AndExpressionRule__SubExpressionsAssignment_1_1_1"


    // $ANTLR start "rule__NotExpressionRule__OperandAssignment_1_2"
    // InternalDataDescriptionLanguage.g:6539:1: rule__NotExpressionRule__OperandAssignment_1_2 : ( ruleComparisonExpressionRule ) ;
    public final void rule__NotExpressionRule__OperandAssignment_1_2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6543:1: ( ( ruleComparisonExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6544:2: ( ruleComparisonExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6544:2: ( ruleComparisonExpressionRule )
            // InternalDataDescriptionLanguage.g:6545:3: ruleComparisonExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getNotExpressionRuleAccess().getOperandComparisonExpressionRuleParserRuleCall_1_2_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleComparisonExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getNotExpressionRuleAccess().getOperandComparisonExpressionRuleParserRuleCall_1_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__NotExpressionRule__OperandAssignment_1_2"


    // $ANTLR start "rule__ComparisonExpressionRule__ComparisonAssignment_1_1"
    // InternalDataDescriptionLanguage.g:6554:1: rule__ComparisonExpressionRule__ComparisonAssignment_1_1 : ( rulePartialComparisonExpressionRule ) ;
    public final void rule__ComparisonExpressionRule__ComparisonAssignment_1_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6558:1: ( ( rulePartialComparisonExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6559:2: ( rulePartialComparisonExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6559:2: ( rulePartialComparisonExpressionRule )
            // InternalDataDescriptionLanguage.g:6560:3: rulePartialComparisonExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getComparisonExpressionRuleAccess().getComparisonPartialComparisonExpressionRuleParserRuleCall_1_1_0()); 
            }
            pushFollow(FOLLOW_2);
            rulePartialComparisonExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getComparisonExpressionRuleAccess().getComparisonPartialComparisonExpressionRuleParserRuleCall_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ComparisonExpressionRule__ComparisonAssignment_1_1"


    // $ANTLR start "rule__PartialComparisonExpressionRule__OperatorAssignment_0"
    // InternalDataDescriptionLanguage.g:6569:1: rule__PartialComparisonExpressionRule__OperatorAssignment_0 : ( ruleComparisonOperatorRule ) ;
    public final void rule__PartialComparisonExpressionRule__OperatorAssignment_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6573:1: ( ( ruleComparisonOperatorRule ) )
            // InternalDataDescriptionLanguage.g:6574:2: ( ruleComparisonOperatorRule )
            {
            // InternalDataDescriptionLanguage.g:6574:2: ( ruleComparisonOperatorRule )
            // InternalDataDescriptionLanguage.g:6575:3: ruleComparisonOperatorRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPartialComparisonExpressionRuleAccess().getOperatorComparisonOperatorRuleEnumRuleCall_0_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleComparisonOperatorRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPartialComparisonExpressionRuleAccess().getOperatorComparisonOperatorRuleEnumRuleCall_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PartialComparisonExpressionRule__OperatorAssignment_0"


    // $ANTLR start "rule__PartialComparisonExpressionRule__SubExpressionAssignment_1"
    // InternalDataDescriptionLanguage.g:6584:1: rule__PartialComparisonExpressionRule__SubExpressionAssignment_1 : ( ruleAddOrSubtractExpressionRule ) ;
    public final void rule__PartialComparisonExpressionRule__SubExpressionAssignment_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6588:1: ( ( ruleAddOrSubtractExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6589:2: ( ruleAddOrSubtractExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6589:2: ( ruleAddOrSubtractExpressionRule )
            // InternalDataDescriptionLanguage.g:6590:3: ruleAddOrSubtractExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPartialComparisonExpressionRuleAccess().getSubExpressionAddOrSubtractExpressionRuleParserRuleCall_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPartialComparisonExpressionRuleAccess().getSubExpressionAddOrSubtractExpressionRuleParserRuleCall_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PartialComparisonExpressionRule__SubExpressionAssignment_1"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__OperatorsAssignment_1_1_0"
    // InternalDataDescriptionLanguage.g:6599:1: rule__AddOrSubtractExpressionRule__OperatorsAssignment_1_1_0 : ( ruleAddOrSubtractOperatorRule ) ;
    public final void rule__AddOrSubtractExpressionRule__OperatorsAssignment_1_1_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6603:1: ( ( ruleAddOrSubtractOperatorRule ) )
            // InternalDataDescriptionLanguage.g:6604:2: ( ruleAddOrSubtractOperatorRule )
            {
            // InternalDataDescriptionLanguage.g:6604:2: ( ruleAddOrSubtractOperatorRule )
            // InternalDataDescriptionLanguage.g:6605:3: ruleAddOrSubtractOperatorRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperatorsAddOrSubtractOperatorRuleEnumRuleCall_1_1_0_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleAddOrSubtractOperatorRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperatorsAddOrSubtractOperatorRuleEnumRuleCall_1_1_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__OperatorsAssignment_1_1_0"


    // $ANTLR start "rule__AddOrSubtractExpressionRule__OperandsAssignment_1_1_1"
    // InternalDataDescriptionLanguage.g:6614:1: rule__AddOrSubtractExpressionRule__OperandsAssignment_1_1_1 : ( ruleMultiplyDivideModuloExpressionRule ) ;
    public final void rule__AddOrSubtractExpressionRule__OperandsAssignment_1_1_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6618:1: ( ( ruleMultiplyDivideModuloExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6619:2: ( ruleMultiplyDivideModuloExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6619:2: ( ruleMultiplyDivideModuloExpressionRule )
            // InternalDataDescriptionLanguage.g:6620:3: ruleMultiplyDivideModuloExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperandsMultiplyDivideModuloExpressionRuleParserRuleCall_1_1_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleMultiplyDivideModuloExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperandsMultiplyDivideModuloExpressionRuleParserRuleCall_1_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AddOrSubtractExpressionRule__OperandsAssignment_1_1_1"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__OperatorsAssignment_1_1_0"
    // InternalDataDescriptionLanguage.g:6629:1: rule__MultiplyDivideModuloExpressionRule__OperatorsAssignment_1_1_0 : ( ruleMultiplyDivideModuloOperatorRule ) ;
    public final void rule__MultiplyDivideModuloExpressionRule__OperatorsAssignment_1_1_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6633:1: ( ( ruleMultiplyDivideModuloOperatorRule ) )
            // InternalDataDescriptionLanguage.g:6634:2: ( ruleMultiplyDivideModuloOperatorRule )
            {
            // InternalDataDescriptionLanguage.g:6634:2: ( ruleMultiplyDivideModuloOperatorRule )
            // InternalDataDescriptionLanguage.g:6635:3: ruleMultiplyDivideModuloOperatorRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperatorsMultiplyDivideModuloOperatorRuleEnumRuleCall_1_1_0_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleMultiplyDivideModuloOperatorRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperatorsMultiplyDivideModuloOperatorRuleEnumRuleCall_1_1_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__OperatorsAssignment_1_1_0"


    // $ANTLR start "rule__MultiplyDivideModuloExpressionRule__OperandsAssignment_1_1_1"
    // InternalDataDescriptionLanguage.g:6644:1: rule__MultiplyDivideModuloExpressionRule__OperandsAssignment_1_1_1 : ( rulePowerOfExpressionRule ) ;
    public final void rule__MultiplyDivideModuloExpressionRule__OperandsAssignment_1_1_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6648:1: ( ( rulePowerOfExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6649:2: ( rulePowerOfExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6649:2: ( rulePowerOfExpressionRule )
            // InternalDataDescriptionLanguage.g:6650:3: rulePowerOfExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperandsPowerOfExpressionRuleParserRuleCall_1_1_1_0()); 
            }
            pushFollow(FOLLOW_2);
            rulePowerOfExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperandsPowerOfExpressionRuleParserRuleCall_1_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__MultiplyDivideModuloExpressionRule__OperandsAssignment_1_1_1"


    // $ANTLR start "rule__PowerOfExpressionRule__RightOperandAssignment_1_2"
    // InternalDataDescriptionLanguage.g:6659:1: rule__PowerOfExpressionRule__RightOperandAssignment_1_2 : ( rulePowerOfExpressionRule ) ;
    public final void rule__PowerOfExpressionRule__RightOperandAssignment_1_2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6663:1: ( ( rulePowerOfExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6664:2: ( rulePowerOfExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6664:2: ( rulePowerOfExpressionRule )
            // InternalDataDescriptionLanguage.g:6665:3: rulePowerOfExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPowerOfExpressionRuleAccess().getRightOperandPowerOfExpressionRuleParserRuleCall_1_2_0()); 
            }
            pushFollow(FOLLOW_2);
            rulePowerOfExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPowerOfExpressionRuleAccess().getRightOperandPowerOfExpressionRuleParserRuleCall_1_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PowerOfExpressionRule__RightOperandAssignment_1_2"


    // $ANTLR start "rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1"
    // InternalDataDescriptionLanguage.g:6674:1: rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1 : ( ruleAddOrSubtractOperatorRule ) ;
    public final void rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6678:1: ( ( ruleAddOrSubtractOperatorRule ) )
            // InternalDataDescriptionLanguage.g:6679:2: ( ruleAddOrSubtractOperatorRule )
            {
            // InternalDataDescriptionLanguage.g:6679:2: ( ruleAddOrSubtractOperatorRule )
            // InternalDataDescriptionLanguage.g:6680:3: ruleAddOrSubtractOperatorRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getOperatorsAddOrSubtractOperatorRuleEnumRuleCall_1_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleAddOrSubtractOperatorRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getOperatorsAddOrSubtractOperatorRuleEnumRuleCall_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UnaryAddOrSubtractExpressionRule__OperatorsAssignment_1_1"


    // $ANTLR start "rule__UnaryAddOrSubtractExpressionRule__SubExpressionAssignment_1_2"
    // InternalDataDescriptionLanguage.g:6689:1: rule__UnaryAddOrSubtractExpressionRule__SubExpressionAssignment_1_2 : ( rulePrimaryExpressionRule ) ;
    public final void rule__UnaryAddOrSubtractExpressionRule__SubExpressionAssignment_1_2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6693:1: ( ( rulePrimaryExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6694:2: ( rulePrimaryExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6694:2: ( rulePrimaryExpressionRule )
            // InternalDataDescriptionLanguage.g:6695:3: rulePrimaryExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getSubExpressionPrimaryExpressionRuleParserRuleCall_1_2_0()); 
            }
            pushFollow(FOLLOW_2);
            rulePrimaryExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getSubExpressionPrimaryExpressionRuleParserRuleCall_1_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__UnaryAddOrSubtractExpressionRule__SubExpressionAssignment_1_2"


    // $ANTLR start "rule__ArrayRule__ValuesAssignment_2_0"
    // InternalDataDescriptionLanguage.g:6704:1: rule__ArrayRule__ValuesAssignment_2_0 : ( ruleExpressionRule ) ;
    public final void rule__ArrayRule__ValuesAssignment_2_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6708:1: ( ( ruleExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6709:2: ( ruleExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6709:2: ( ruleExpressionRule )
            // InternalDataDescriptionLanguage.g:6710:3: ruleExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getArrayRuleAccess().getValuesExpressionRuleParserRuleCall_2_0_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getArrayRuleAccess().getValuesExpressionRuleParserRuleCall_2_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__ValuesAssignment_2_0"


    // $ANTLR start "rule__ArrayRule__ValuesAssignment_2_1_1"
    // InternalDataDescriptionLanguage.g:6719:1: rule__ArrayRule__ValuesAssignment_2_1_1 : ( ruleExpressionRule ) ;
    public final void rule__ArrayRule__ValuesAssignment_2_1_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6723:1: ( ( ruleExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6724:2: ( ruleExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6724:2: ( ruleExpressionRule )
            // InternalDataDescriptionLanguage.g:6725:3: ruleExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getArrayRuleAccess().getValuesExpressionRuleParserRuleCall_2_1_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getArrayRuleAccess().getValuesExpressionRuleParserRuleCall_2_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ArrayRule__ValuesAssignment_2_1_1"


    // $ANTLR start "rule__PathExpressionRule__PathAssignment_1"
    // InternalDataDescriptionLanguage.g:6734:1: rule__PathExpressionRule__PathAssignment_1 : ( RULE_STRING ) ;
    public final void rule__PathExpressionRule__PathAssignment_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6738:1: ( ( RULE_STRING ) )
            // InternalDataDescriptionLanguage.g:6739:2: ( RULE_STRING )
            {
            // InternalDataDescriptionLanguage.g:6739:2: ( RULE_STRING )
            // InternalDataDescriptionLanguage.g:6740:3: RULE_STRING
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getPathExpressionRuleAccess().getPathSTRINGTerminalRuleCall_1_0()); 
            }
            match(input,RULE_STRING,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getPathExpressionRuleAccess().getPathSTRINGTerminalRuleCall_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__PathExpressionRule__PathAssignment_1"


    // $ANTLR start "rule__CallRule__FunctionAssignment_0"
    // InternalDataDescriptionLanguage.g:6749:1: rule__CallRule__FunctionAssignment_0 : ( ( ruleQualifiedName ) ) ;
    public final void rule__CallRule__FunctionAssignment_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6753:1: ( ( ( ruleQualifiedName ) ) )
            // InternalDataDescriptionLanguage.g:6754:2: ( ( ruleQualifiedName ) )
            {
            // InternalDataDescriptionLanguage.g:6754:2: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:6755:3: ( ruleQualifiedName )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getFunctionFunctionDefinitionCrossReference_0_0()); 
            }
            // InternalDataDescriptionLanguage.g:6756:3: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:6757:4: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getFunctionFunctionDefinitionQualifiedNameParserRuleCall_0_0_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getFunctionFunctionDefinitionQualifiedNameParserRuleCall_0_0_1()); 
            }

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getFunctionFunctionDefinitionCrossReference_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__FunctionAssignment_0"


    // $ANTLR start "rule__CallRule__ParametersAssignment_2_0"
    // InternalDataDescriptionLanguage.g:6768:1: rule__CallRule__ParametersAssignment_2_0 : ( ruleExpressionRule ) ;
    public final void rule__CallRule__ParametersAssignment_2_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6772:1: ( ( ruleExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6773:2: ( ruleExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6773:2: ( ruleExpressionRule )
            // InternalDataDescriptionLanguage.g:6774:3: ruleExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getParametersExpressionRuleParserRuleCall_2_0_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getParametersExpressionRuleParserRuleCall_2_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__ParametersAssignment_2_0"


    // $ANTLR start "rule__CallRule__ParametersAssignment_2_1_1"
    // InternalDataDescriptionLanguage.g:6783:1: rule__CallRule__ParametersAssignment_2_1_1 : ( ruleExpressionRule ) ;
    public final void rule__CallRule__ParametersAssignment_2_1_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6787:1: ( ( ruleExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6788:2: ( ruleExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6788:2: ( ruleExpressionRule )
            // InternalDataDescriptionLanguage.g:6789:3: ruleExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getCallRuleAccess().getParametersExpressionRuleParserRuleCall_2_1_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getCallRuleAccess().getParametersExpressionRuleParserRuleCall_2_1_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__CallRule__ParametersAssignment_2_1_1"


    // $ANTLR start "rule__AttributeReferenceRule__AttributeAssignment_2"
    // InternalDataDescriptionLanguage.g:6798:1: rule__AttributeReferenceRule__AttributeAssignment_2 : ( ( ruleStringOrId ) ) ;
    public final void rule__AttributeReferenceRule__AttributeAssignment_2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6802:1: ( ( ( ruleStringOrId ) ) )
            // InternalDataDescriptionLanguage.g:6803:2: ( ( ruleStringOrId ) )
            {
            // InternalDataDescriptionLanguage.g:6803:2: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:6804:3: ( ruleStringOrId )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAttributeDefinitionCrossReference_2_0()); 
            }
            // InternalDataDescriptionLanguage.g:6805:3: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:6806:4: ruleStringOrId
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAttributeDefinitionStringOrIdParserRuleCall_2_0_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAttributeDefinitionStringOrIdParserRuleCall_2_0_1()); 
            }

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAttributeDefinitionCrossReference_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__AttributeAssignment_2"


    // $ANTLR start "rule__AttributeReferenceRule__AttributeAssignment_3_2"
    // InternalDataDescriptionLanguage.g:6817:1: rule__AttributeReferenceRule__AttributeAssignment_3_2 : ( ( ruleStringOrId ) ) ;
    public final void rule__AttributeReferenceRule__AttributeAssignment_3_2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6821:1: ( ( ( ruleStringOrId ) ) )
            // InternalDataDescriptionLanguage.g:6822:2: ( ( ruleStringOrId ) )
            {
            // InternalDataDescriptionLanguage.g:6822:2: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:6823:3: ( ruleStringOrId )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAttributeDefinitionCrossReference_3_2_0()); 
            }
            // InternalDataDescriptionLanguage.g:6824:3: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:6825:4: ruleStringOrId
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAttributeDefinitionStringOrIdParserRuleCall_3_2_0_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAttributeDefinitionStringOrIdParserRuleCall_3_2_0_1()); 
            }

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAttributeDefinitionCrossReference_3_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeReferenceRule__AttributeAssignment_3_2"


    // $ANTLR start "rule__ValueDefinitionReferenceRule__DefinitionAssignment"
    // InternalDataDescriptionLanguage.g:6836:1: rule__ValueDefinitionReferenceRule__DefinitionAssignment : ( ( ruleQualifiedName ) ) ;
    public final void rule__ValueDefinitionReferenceRule__DefinitionAssignment() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6840:1: ( ( ( ruleQualifiedName ) ) )
            // InternalDataDescriptionLanguage.g:6841:2: ( ( ruleQualifiedName ) )
            {
            // InternalDataDescriptionLanguage.g:6841:2: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:6842:3: ( ruleQualifiedName )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getValueDefinitionReferenceRuleAccess().getDefinitionValueDefinitionCrossReference_0()); 
            }
            // InternalDataDescriptionLanguage.g:6843:3: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:6844:4: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getValueDefinitionReferenceRuleAccess().getDefinitionValueDefinitionQualifiedNameParserRuleCall_0_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getValueDefinitionReferenceRuleAccess().getDefinitionValueDefinitionQualifiedNameParserRuleCall_0_1()); 
            }

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getValueDefinitionReferenceRuleAccess().getDefinitionValueDefinitionCrossReference_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ValueDefinitionReferenceRule__DefinitionAssignment"


    // $ANTLR start "rule__BaseDataReferenceRule__DefinitionAssignment_1"
    // InternalDataDescriptionLanguage.g:6855:1: rule__BaseDataReferenceRule__DefinitionAssignment_1 : ( ( ruleQualifiedName ) ) ;
    public final void rule__BaseDataReferenceRule__DefinitionAssignment_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6859:1: ( ( ( ruleQualifiedName ) ) )
            // InternalDataDescriptionLanguage.g:6860:2: ( ( ruleQualifiedName ) )
            {
            // InternalDataDescriptionLanguage.g:6860:2: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:6861:3: ( ruleQualifiedName )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataReferenceRuleAccess().getDefinitionBaseDataDescriptionCrossReference_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:6862:3: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:6863:4: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBaseDataReferenceRuleAccess().getDefinitionBaseDataDescriptionQualifiedNameParserRuleCall_1_0_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataReferenceRuleAccess().getDefinitionBaseDataDescriptionQualifiedNameParserRuleCall_1_0_1()); 
            }

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getBaseDataReferenceRuleAccess().getDefinitionBaseDataDescriptionCrossReference_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BaseDataReferenceRule__DefinitionAssignment_1"


    // $ANTLR start "rule__StructuredDataDescriptionReferenceRule__DefinitionAssignment_1"
    // InternalDataDescriptionLanguage.g:6874:1: rule__StructuredDataDescriptionReferenceRule__DefinitionAssignment_1 : ( ( ruleQualifiedName ) ) ;
    public final void rule__StructuredDataDescriptionReferenceRule__DefinitionAssignment_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6878:1: ( ( ( ruleQualifiedName ) ) )
            // InternalDataDescriptionLanguage.g:6879:2: ( ( ruleQualifiedName ) )
            {
            // InternalDataDescriptionLanguage.g:6879:2: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:6880:3: ( ruleQualifiedName )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getDefinitionStructuredDataDescriptionCrossReference_1_0()); 
            }
            // InternalDataDescriptionLanguage.g:6881:3: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:6882:4: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getDefinitionStructuredDataDescriptionQualifiedNameParserRuleCall_1_0_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getDefinitionStructuredDataDescriptionQualifiedNameParserRuleCall_1_0_1()); 
            }

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getDefinitionStructuredDataDescriptionCrossReference_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StructuredDataDescriptionReferenceRule__DefinitionAssignment_1"


    // $ANTLR start "rule__InstanceLiteralRule__DefinitionAssignment_0"
    // InternalDataDescriptionLanguage.g:6893:1: rule__InstanceLiteralRule__DefinitionAssignment_0 : ( ( ruleQualifiedName ) ) ;
    public final void rule__InstanceLiteralRule__DefinitionAssignment_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6897:1: ( ( ( ruleQualifiedName ) ) )
            // InternalDataDescriptionLanguage.g:6898:2: ( ( ruleQualifiedName ) )
            {
            // InternalDataDescriptionLanguage.g:6898:2: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:6899:3: ( ruleQualifiedName )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getInstanceLiteralRuleAccess().getDefinitionClassDefinitionCrossReference_0_0()); 
            }
            // InternalDataDescriptionLanguage.g:6900:3: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:6901:4: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getInstanceLiteralRuleAccess().getDefinitionClassDefinitionQualifiedNameParserRuleCall_0_0_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getInstanceLiteralRuleAccess().getDefinitionClassDefinitionQualifiedNameParserRuleCall_0_0_1()); 
            }

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getInstanceLiteralRuleAccess().getDefinitionClassDefinitionCrossReference_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__InstanceLiteralRule__DefinitionAssignment_0"


    // $ANTLR start "rule__InstanceLiteralRule__AttributesAssignment_2"
    // InternalDataDescriptionLanguage.g:6912:1: rule__InstanceLiteralRule__AttributesAssignment_2 : ( ruleAttributeRule ) ;
    public final void rule__InstanceLiteralRule__AttributesAssignment_2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6916:1: ( ( ruleAttributeRule ) )
            // InternalDataDescriptionLanguage.g:6917:2: ( ruleAttributeRule )
            {
            // InternalDataDescriptionLanguage.g:6917:2: ( ruleAttributeRule )
            // InternalDataDescriptionLanguage.g:6918:3: ruleAttributeRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getInstanceLiteralRuleAccess().getAttributesAttributeRuleParserRuleCall_2_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleAttributeRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getInstanceLiteralRuleAccess().getAttributesAttributeRuleParserRuleCall_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__InstanceLiteralRule__AttributesAssignment_2"


    // $ANTLR start "rule__AttributeRule__DefinitionAssignment_0"
    // InternalDataDescriptionLanguage.g:6927:1: rule__AttributeRule__DefinitionAssignment_0 : ( ( ruleStringOrId ) ) ;
    public final void rule__AttributeRule__DefinitionAssignment_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6931:1: ( ( ( ruleStringOrId ) ) )
            // InternalDataDescriptionLanguage.g:6932:2: ( ( ruleStringOrId ) )
            {
            // InternalDataDescriptionLanguage.g:6932:2: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:6933:3: ( ruleStringOrId )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeRuleAccess().getDefinitionAttributeDefinitionCrossReference_0_0()); 
            }
            // InternalDataDescriptionLanguage.g:6934:3: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:6935:4: ruleStringOrId
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeRuleAccess().getDefinitionAttributeDefinitionStringOrIdParserRuleCall_0_0_1()); 
            }
            pushFollow(FOLLOW_2);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeRuleAccess().getDefinitionAttributeDefinitionStringOrIdParserRuleCall_0_0_1()); 
            }

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeRuleAccess().getDefinitionAttributeDefinitionCrossReference_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeRule__DefinitionAssignment_0"


    // $ANTLR start "rule__AttributeRule__ValueAssignment_2"
    // InternalDataDescriptionLanguage.g:6946:1: rule__AttributeRule__ValueAssignment_2 : ( ruleExpressionRule ) ;
    public final void rule__AttributeRule__ValueAssignment_2() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6950:1: ( ( ruleExpressionRule ) )
            // InternalDataDescriptionLanguage.g:6951:2: ( ruleExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:6951:2: ( ruleExpressionRule )
            // InternalDataDescriptionLanguage.g:6952:3: ruleExpressionRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getAttributeRuleAccess().getValueExpressionRuleParserRuleCall_2_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleExpressionRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getAttributeRuleAccess().getValueExpressionRuleParserRuleCall_2_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__AttributeRule__ValueAssignment_2"


    // $ANTLR start "rule__RealLiteralRule__LiteralAssignment_0"
    // InternalDataDescriptionLanguage.g:6961:1: rule__RealLiteralRule__LiteralAssignment_0 : ( RULE_DOUBLE ) ;
    public final void rule__RealLiteralRule__LiteralAssignment_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6965:1: ( ( RULE_DOUBLE ) )
            // InternalDataDescriptionLanguage.g:6966:2: ( RULE_DOUBLE )
            {
            // InternalDataDescriptionLanguage.g:6966:2: ( RULE_DOUBLE )
            // InternalDataDescriptionLanguage.g:6967:3: RULE_DOUBLE
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getRealLiteralRuleAccess().getLiteralDOUBLETerminalRuleCall_0_0()); 
            }
            match(input,RULE_DOUBLE,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getRealLiteralRuleAccess().getLiteralDOUBLETerminalRuleCall_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__RealLiteralRule__LiteralAssignment_0"


    // $ANTLR start "rule__RealLiteralRule__PrefixAssignment_1"
    // InternalDataDescriptionLanguage.g:6976:1: rule__RealLiteralRule__PrefixAssignment_1 : ( ruleSiPrefixRule ) ;
    public final void rule__RealLiteralRule__PrefixAssignment_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6980:1: ( ( ruleSiPrefixRule ) )
            // InternalDataDescriptionLanguage.g:6981:2: ( ruleSiPrefixRule )
            {
            // InternalDataDescriptionLanguage.g:6981:2: ( ruleSiPrefixRule )
            // InternalDataDescriptionLanguage.g:6982:3: ruleSiPrefixRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getRealLiteralRuleAccess().getPrefixSiPrefixRuleParserRuleCall_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleSiPrefixRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getRealLiteralRuleAccess().getPrefixSiPrefixRuleParserRuleCall_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__RealLiteralRule__PrefixAssignment_1"


    // $ANTLR start "rule__IntegerLiteralRule__LiteralAssignment_0"
    // InternalDataDescriptionLanguage.g:6991:1: rule__IntegerLiteralRule__LiteralAssignment_0 : ( RULE_INT ) ;
    public final void rule__IntegerLiteralRule__LiteralAssignment_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:6995:1: ( ( RULE_INT ) )
            // InternalDataDescriptionLanguage.g:6996:2: ( RULE_INT )
            {
            // InternalDataDescriptionLanguage.g:6996:2: ( RULE_INT )
            // InternalDataDescriptionLanguage.g:6997:3: RULE_INT
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getIntegerLiteralRuleAccess().getLiteralINTTerminalRuleCall_0_0()); 
            }
            match(input,RULE_INT,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getIntegerLiteralRuleAccess().getLiteralINTTerminalRuleCall_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__IntegerLiteralRule__LiteralAssignment_0"


    // $ANTLR start "rule__IntegerLiteralRule__PrefixAssignment_1"
    // InternalDataDescriptionLanguage.g:7006:1: rule__IntegerLiteralRule__PrefixAssignment_1 : ( ruleSiPrefixRule ) ;
    public final void rule__IntegerLiteralRule__PrefixAssignment_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:7010:1: ( ( ruleSiPrefixRule ) )
            // InternalDataDescriptionLanguage.g:7011:2: ( ruleSiPrefixRule )
            {
            // InternalDataDescriptionLanguage.g:7011:2: ( ruleSiPrefixRule )
            // InternalDataDescriptionLanguage.g:7012:3: ruleSiPrefixRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getIntegerLiteralRuleAccess().getPrefixSiPrefixRuleParserRuleCall_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleSiPrefixRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getIntegerLiteralRuleAccess().getPrefixSiPrefixRuleParserRuleCall_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__IntegerLiteralRule__PrefixAssignment_1"


    // $ANTLR start "rule__StringLiteralRule__LiteralAssignment"
    // InternalDataDescriptionLanguage.g:7021:1: rule__StringLiteralRule__LiteralAssignment : ( RULE_STRING ) ;
    public final void rule__StringLiteralRule__LiteralAssignment() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:7025:1: ( ( RULE_STRING ) )
            // InternalDataDescriptionLanguage.g:7026:2: ( RULE_STRING )
            {
            // InternalDataDescriptionLanguage.g:7026:2: ( RULE_STRING )
            // InternalDataDescriptionLanguage.g:7027:3: RULE_STRING
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getStringLiteralRuleAccess().getLiteralSTRINGTerminalRuleCall_0()); 
            }
            match(input,RULE_STRING,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getStringLiteralRuleAccess().getLiteralSTRINGTerminalRuleCall_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__StringLiteralRule__LiteralAssignment"


    // $ANTLR start "rule__BooleanLiteralRule__LiteralAssignment_1_0"
    // InternalDataDescriptionLanguage.g:7036:1: rule__BooleanLiteralRule__LiteralAssignment_1_0 : ( ( 'true' ) ) ;
    public final void rule__BooleanLiteralRule__LiteralAssignment_1_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:7040:1: ( ( ( 'true' ) ) )
            // InternalDataDescriptionLanguage.g:7041:2: ( ( 'true' ) )
            {
            // InternalDataDescriptionLanguage.g:7041:2: ( ( 'true' ) )
            // InternalDataDescriptionLanguage.g:7042:3: ( 'true' )
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBooleanLiteralRuleAccess().getLiteralTrueKeyword_1_0_0()); 
            }
            // InternalDataDescriptionLanguage.g:7043:3: ( 'true' )
            // InternalDataDescriptionLanguage.g:7044:4: 'true'
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getBooleanLiteralRuleAccess().getLiteralTrueKeyword_1_0_0()); 
            }
            match(input,66,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getBooleanLiteralRuleAccess().getLiteralTrueKeyword_1_0_0()); 
            }

            }

            if ( state.backtracking==0 ) {
               after(grammarAccess.getBooleanLiteralRuleAccess().getLiteralTrueKeyword_1_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__BooleanLiteralRule__LiteralAssignment_1_0"


    // $ANTLR start "rule__EnumTypeDefinitionRule__ConstraintsAssignment_0"
    // InternalDataDescriptionLanguage.g:7055:1: rule__EnumTypeDefinitionRule__ConstraintsAssignment_0 : ( ruleConstraintRule ) ;
    public final void rule__EnumTypeDefinitionRule__ConstraintsAssignment_0() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:7059:1: ( ( ruleConstraintRule ) )
            // InternalDataDescriptionLanguage.g:7060:2: ( ruleConstraintRule )
            {
            // InternalDataDescriptionLanguage.g:7060:2: ( ruleConstraintRule )
            // InternalDataDescriptionLanguage.g:7061:3: ruleConstraintRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleConstraintRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__ConstraintsAssignment_0"


    // $ANTLR start "rule__EnumTypeDefinitionRule__ScaleAssignment_1"
    // InternalDataDescriptionLanguage.g:7070:1: rule__EnumTypeDefinitionRule__ScaleAssignment_1 : ( ruleEnumScale ) ;
    public final void rule__EnumTypeDefinitionRule__ScaleAssignment_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:7074:1: ( ( ruleEnumScale ) )
            // InternalDataDescriptionLanguage.g:7075:2: ( ruleEnumScale )
            {
            // InternalDataDescriptionLanguage.g:7075:2: ( ruleEnumScale )
            // InternalDataDescriptionLanguage.g:7076:3: ruleEnumScale
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getScaleEnumScaleEnumRuleCall_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleEnumScale();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getScaleEnumScaleEnumRuleCall_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__ScaleAssignment_1"


    // $ANTLR start "rule__EnumTypeDefinitionRule__NameAssignment_3"
    // InternalDataDescriptionLanguage.g:7085:1: rule__EnumTypeDefinitionRule__NameAssignment_3 : ( ruleStringOrId ) ;
    public final void rule__EnumTypeDefinitionRule__NameAssignment_3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:7089:1: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:7090:2: ( ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:7090:2: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:7091:3: ruleStringOrId
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getNameStringOrIdParserRuleCall_3_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getNameStringOrIdParserRuleCall_3_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__NameAssignment_3"


    // $ANTLR start "rule__EnumTypeDefinitionRule__LiteralsAssignment_5"
    // InternalDataDescriptionLanguage.g:7100:1: rule__EnumTypeDefinitionRule__LiteralsAssignment_5 : ( ruleEnumLiteralRule ) ;
    public final void rule__EnumTypeDefinitionRule__LiteralsAssignment_5() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:7104:1: ( ( ruleEnumLiteralRule ) )
            // InternalDataDescriptionLanguage.g:7105:2: ( ruleEnumLiteralRule )
            {
            // InternalDataDescriptionLanguage.g:7105:2: ( ruleEnumLiteralRule )
            // InternalDataDescriptionLanguage.g:7106:3: ruleEnumLiteralRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getLiteralsEnumLiteralRuleParserRuleCall_5_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleEnumLiteralRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getLiteralsEnumLiteralRuleParserRuleCall_5_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__LiteralsAssignment_5"


    // $ANTLR start "rule__EnumTypeDefinitionRule__LiteralsAssignment_6_1"
    // InternalDataDescriptionLanguage.g:7115:1: rule__EnumTypeDefinitionRule__LiteralsAssignment_6_1 : ( ruleEnumLiteralRule ) ;
    public final void rule__EnumTypeDefinitionRule__LiteralsAssignment_6_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:7119:1: ( ( ruleEnumLiteralRule ) )
            // InternalDataDescriptionLanguage.g:7120:2: ( ruleEnumLiteralRule )
            {
            // InternalDataDescriptionLanguage.g:7120:2: ( ruleEnumLiteralRule )
            // InternalDataDescriptionLanguage.g:7121:3: ruleEnumLiteralRule
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumTypeDefinitionRuleAccess().getLiteralsEnumLiteralRuleParserRuleCall_6_1_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleEnumLiteralRule();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumTypeDefinitionRuleAccess().getLiteralsEnumLiteralRuleParserRuleCall_6_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumTypeDefinitionRule__LiteralsAssignment_6_1"


    // $ANTLR start "rule__EnumLiteralRule__NameAssignment"
    // InternalDataDescriptionLanguage.g:7130:1: rule__EnumLiteralRule__NameAssignment : ( ruleStringOrId ) ;
    public final void rule__EnumLiteralRule__NameAssignment() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:7134:1: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:7135:2: ( ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:7135:2: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:7136:3: ruleStringOrId
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getEnumLiteralRuleAccess().getNameStringOrIdParserRuleCall_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getEnumLiteralRuleAccess().getNameStringOrIdParserRuleCall_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__EnumLiteralRule__NameAssignment"


    // $ANTLR start "rule__ImportRule__LanguageAssignment_1"
    // InternalDataDescriptionLanguage.g:7145:1: rule__ImportRule__LanguageAssignment_1 : ( RULE_STRING ) ;
    public final void rule__ImportRule__LanguageAssignment_1() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:7149:1: ( ( RULE_STRING ) )
            // InternalDataDescriptionLanguage.g:7150:2: ( RULE_STRING )
            {
            // InternalDataDescriptionLanguage.g:7150:2: ( RULE_STRING )
            // InternalDataDescriptionLanguage.g:7151:3: RULE_STRING
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getImportRuleAccess().getLanguageSTRINGTerminalRuleCall_1_0()); 
            }
            match(input,RULE_STRING,FOLLOW_2); if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getImportRuleAccess().getLanguageSTRINGTerminalRuleCall_1_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ImportRule__LanguageAssignment_1"


    // $ANTLR start "rule__ImportRule__ImportedNamespaceAssignment_3"
    // InternalDataDescriptionLanguage.g:7160:1: rule__ImportRule__ImportedNamespaceAssignment_3 : ( ruleQualifiedName ) ;
    public final void rule__ImportRule__ImportedNamespaceAssignment_3() throws RecognitionException {

        		int stackSize = keepStackSize();
        	
        try {
            // InternalDataDescriptionLanguage.g:7164:1: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:7165:2: ( ruleQualifiedName )
            {
            // InternalDataDescriptionLanguage.g:7165:2: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:7166:3: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {
               before(grammarAccess.getImportRuleAccess().getImportedNamespaceQualifiedNameParserRuleCall_3_0()); 
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return ;
            if ( state.backtracking==0 ) {
               after(grammarAccess.getImportRuleAccess().getImportedNamespaceQualifiedNameParserRuleCall_3_0()); 
            }

            }


            }

        }
        catch (RecognitionException re) {
            reportError(re);
            recover(input,re);
        }
        finally {

            	restoreStackSize(stackSize);

        }
        return ;
    }
    // $ANTLR end "rule__ImportRule__ImportedNamespaceAssignment_3"

    // $ANTLR start synpred1_InternalDataDescriptionLanguage
    public final void synpred1_InternalDataDescriptionLanguage_fragment() throws RecognitionException {   
        // InternalDataDescriptionLanguage.g:1230:2: ( ( ruleBaseDataTypeTypeDefinitionRule ) )
        // InternalDataDescriptionLanguage.g:1230:2: ( ruleBaseDataTypeTypeDefinitionRule )
        {
        // InternalDataDescriptionLanguage.g:1230:2: ( ruleBaseDataTypeTypeDefinitionRule )
        // InternalDataDescriptionLanguage.g:1231:3: ruleBaseDataTypeTypeDefinitionRule
        {
        if ( state.backtracking==0 ) {
           before(grammarAccess.getDataTypeDefinitionRuleAccess().getBaseDataTypeTypeDefinitionRuleParserRuleCall_0()); 
        }
        pushFollow(FOLLOW_2);
        ruleBaseDataTypeTypeDefinitionRule();

        state._fsp--;
        if (state.failed) return ;

        }


        }
    }
    // $ANTLR end synpred1_InternalDataDescriptionLanguage

    // $ANTLR start synpred2_InternalDataDescriptionLanguage
    public final void synpred2_InternalDataDescriptionLanguage_fragment() throws RecognitionException {   
        // InternalDataDescriptionLanguage.g:1251:2: ( ( ruleTypedBaseDataDescriptionRule ) )
        // InternalDataDescriptionLanguage.g:1251:2: ( ruleTypedBaseDataDescriptionRule )
        {
        // InternalDataDescriptionLanguage.g:1251:2: ( ruleTypedBaseDataDescriptionRule )
        // InternalDataDescriptionLanguage.g:1252:3: ruleTypedBaseDataDescriptionRule
        {
        if ( state.backtracking==0 ) {
           before(grammarAccess.getDataDescriptionRuleAccess().getTypedBaseDataDescriptionRuleParserRuleCall_0()); 
        }
        pushFollow(FOLLOW_2);
        ruleTypedBaseDataDescriptionRule();

        state._fsp--;
        if (state.failed) return ;

        }


        }
    }
    // $ANTLR end synpred2_InternalDataDescriptionLanguage

    // $ANTLR start synpred3_InternalDataDescriptionLanguage
    public final void synpred3_InternalDataDescriptionLanguage_fragment() throws RecognitionException {   
        // InternalDataDescriptionLanguage.g:1257:2: ( ( ruleUntypedBaseDataDescriptionRule ) )
        // InternalDataDescriptionLanguage.g:1257:2: ( ruleUntypedBaseDataDescriptionRule )
        {
        // InternalDataDescriptionLanguage.g:1257:2: ( ruleUntypedBaseDataDescriptionRule )
        // InternalDataDescriptionLanguage.g:1258:3: ruleUntypedBaseDataDescriptionRule
        {
        if ( state.backtracking==0 ) {
           before(grammarAccess.getDataDescriptionRuleAccess().getUntypedBaseDataDescriptionRuleParserRuleCall_1()); 
        }
        pushFollow(FOLLOW_2);
        ruleUntypedBaseDataDescriptionRule();

        state._fsp--;
        if (state.failed) return ;

        }


        }
    }
    // $ANTLR end synpred3_InternalDataDescriptionLanguage

    // Delegated rules

    public final boolean synpred1_InternalDataDescriptionLanguage() {
        state.backtracking++;
        int start = input.mark();
        try {
            synpred1_InternalDataDescriptionLanguage_fragment(); // can never throw exception
        } catch (RecognitionException re) {
            System.err.println("impossible: "+re);
        }
        boolean success = !state.failed;
        input.rewind(start);
        state.backtracking--;
        state.failed=false;
        return success;
    }
    public final boolean synpred3_InternalDataDescriptionLanguage() {
        state.backtracking++;
        int start = input.mark();
        try {
            synpred3_InternalDataDescriptionLanguage_fragment(); // can never throw exception
        } catch (RecognitionException re) {
            System.err.println("impossible: "+re);
        }
        boolean success = !state.failed;
        input.rewind(start);
        state.backtracking--;
        state.failed=false;
        return success;
    }
    public final boolean synpred2_InternalDataDescriptionLanguage() {
        state.backtracking++;
        int start = input.mark();
        try {
            synpred2_InternalDataDescriptionLanguage_fragment(); // can never throw exception
        } catch (RecognitionException re) {
            System.err.println("impossible: "+re);
        }
        boolean success = !state.failed;
        input.rewind(start);
        state.backtracking--;
        state.failed=false;
        return success;
    }


    protected DFA2 dfa2 = new DFA2(this);
    protected DFA6 dfa6 = new DFA6(this);
    static final String dfa_1s = "\14\uffff";
    static final String dfa_2s = "\1\22\5\0\6\uffff";
    static final String dfa_3s = "\1\77\5\0\6\uffff";
    static final String dfa_4s = "\6\uffff\1\2\3\uffff\1\3\1\1";
    static final String dfa_5s = "\1\uffff\1\0\1\1\1\2\1\3\1\4\6\uffff}>";
    static final String[] dfa_6s = {
            "\1\2\1\3\1\4\1\5\4\6\20\uffff\1\12\24\uffff\1\1",
            "\1\uffff",
            "\1\uffff",
            "\1\uffff",
            "\1\uffff",
            "\1\uffff",
            "",
            "",
            "",
            "",
            "",
            ""
    };

    static final short[] dfa_1 = DFA.unpackEncodedString(dfa_1s);
    static final char[] dfa_2 = DFA.unpackEncodedStringToUnsignedChars(dfa_2s);
    static final char[] dfa_3 = DFA.unpackEncodedStringToUnsignedChars(dfa_3s);
    static final short[] dfa_4 = DFA.unpackEncodedString(dfa_4s);
    static final short[] dfa_5 = DFA.unpackEncodedString(dfa_5s);
    static final short[][] dfa_6 = unpackEncodedStringArray(dfa_6s);

    class DFA2 extends DFA {

        public DFA2(BaseRecognizer recognizer) {
            this.recognizer = recognizer;
            this.decisionNumber = 2;
            this.eot = dfa_1;
            this.eof = dfa_1;
            this.min = dfa_2;
            this.max = dfa_3;
            this.accept = dfa_4;
            this.special = dfa_5;
            this.transition = dfa_6;
        }
        public String getDescription() {
            return "1246:1: rule__DataDescriptionRule__Alternatives : ( ( ruleTypedBaseDataDescriptionRule ) | ( ruleUntypedBaseDataDescriptionRule ) | ( ruleStructuredDataDescriptionRule ) );";
        }
        public int specialStateTransition(int s, IntStream _input) throws NoViableAltException {
            TokenStream input = (TokenStream)_input;
        	int _s = s;
            switch ( s ) {
                    case 0 : 
                        int LA2_1 = input.LA(1);

                         
                        int index2_1 = input.index();
                        input.rewind();
                        s = -1;
                        if ( (synpred2_InternalDataDescriptionLanguage()) ) {s = 11;}

                        else if ( (synpred3_InternalDataDescriptionLanguage()) ) {s = 6;}

                        else if ( (true) ) {s = 10;}

                         
                        input.seek(index2_1);
                        if ( s>=0 ) return s;
                        break;
                    case 1 : 
                        int LA2_2 = input.LA(1);

                         
                        int index2_2 = input.index();
                        input.rewind();
                        s = -1;
                        if ( (synpred2_InternalDataDescriptionLanguage()) ) {s = 11;}

                        else if ( (synpred3_InternalDataDescriptionLanguage()) ) {s = 6;}

                         
                        input.seek(index2_2);
                        if ( s>=0 ) return s;
                        break;
                    case 2 : 
                        int LA2_3 = input.LA(1);

                         
                        int index2_3 = input.index();
                        input.rewind();
                        s = -1;
                        if ( (synpred2_InternalDataDescriptionLanguage()) ) {s = 11;}

                        else if ( (synpred3_InternalDataDescriptionLanguage()) ) {s = 6;}

                         
                        input.seek(index2_3);
                        if ( s>=0 ) return s;
                        break;
                    case 3 : 
                        int LA2_4 = input.LA(1);

                         
                        int index2_4 = input.index();
                        input.rewind();
                        s = -1;
                        if ( (synpred2_InternalDataDescriptionLanguage()) ) {s = 11;}

                        else if ( (synpred3_InternalDataDescriptionLanguage()) ) {s = 6;}

                         
                        input.seek(index2_4);
                        if ( s>=0 ) return s;
                        break;
                    case 4 : 
                        int LA2_5 = input.LA(1);

                         
                        int index2_5 = input.index();
                        input.rewind();
                        s = -1;
                        if ( (synpred2_InternalDataDescriptionLanguage()) ) {s = 11;}

                        else if ( (synpred3_InternalDataDescriptionLanguage()) ) {s = 6;}

                         
                        input.seek(index2_5);
                        if ( s>=0 ) return s;
                        break;
            }
            if (state.backtracking>0) {state.failed=true; return -1;}
            NoViableAltException nvae =
                new NoViableAltException(getDescription(), 2, _s, input);
            error(nvae);
            throw nvae;
        }
    }
    static final String dfa_7s = "\2\uffff\2\7\6\uffff\2\7";
    static final String dfa_8s = "\1\4\1\uffff\2\32\4\uffff\1\4\1\uffff\2\32";
    static final String dfa_9s = "\1\102\1\uffff\2\75\4\uffff\1\5\1\uffff\2\75";
    static final String dfa_10s = "\1\uffff\1\1\2\uffff\1\3\1\4\1\5\1\6\1\uffff\1\2\2\uffff";
    static final String dfa_11s = "\14\uffff}>";
    static final String[] dfa_12s = {
            "\1\3\1\2\3\4\10\uffff\1\4\30\uffff\1\7\5\uffff\1\7\5\uffff\1\5\1\uffff\1\1\2\uffff\1\6\1\7\5\uffff\1\4",
            "",
            "\13\7\1\uffff\1\4\5\uffff\1\7\4\uffff\3\7\1\uffff\1\7\1\11\1\7\1\uffff\2\7\2\uffff\1\10",
            "\13\7\1\uffff\1\4\5\uffff\1\7\4\uffff\3\7\1\uffff\1\7\1\11\1\7\1\uffff\2\7\2\uffff\1\10",
            "",
            "",
            "",
            "",
            "\1\13\1\12",
            "",
            "\13\7\1\uffff\1\4\5\uffff\1\7\4\uffff\3\7\1\uffff\1\7\1\11\1\7\1\uffff\2\7\2\uffff\1\10",
            "\13\7\1\uffff\1\4\5\uffff\1\7\4\uffff\3\7\1\uffff\1\7\1\11\1\7\1\uffff\2\7\2\uffff\1\10"
    };
    static final short[] dfa_7 = DFA.unpackEncodedString(dfa_7s);
    static final char[] dfa_8 = DFA.unpackEncodedStringToUnsignedChars(dfa_8s);
    static final char[] dfa_9 = DFA.unpackEncodedStringToUnsignedChars(dfa_9s);
    static final short[] dfa_10 = DFA.unpackEncodedString(dfa_10s);
    static final short[] dfa_11 = DFA.unpackEncodedString(dfa_11s);
    static final short[][] dfa_12 = unpackEncodedStringArray(dfa_12s);

    class DFA6 extends DFA {

        public DFA6(BaseRecognizer recognizer) {
            this.recognizer = recognizer;
            this.decisionNumber = 6;
            this.eot = dfa_1;
            this.eof = dfa_7;
            this.min = dfa_8;
            this.max = dfa_9;
            this.accept = dfa_10;
            this.special = dfa_11;
            this.transition = dfa_12;
        }
        public String getDescription() {
            return "1336:1: rule__PrimaryExpressionRule__Alternatives : ( ( ruleArrayRule ) | ( ruleCallRule ) | ( ruleLiteralRule ) | ( ( rule__PrimaryExpressionRule__Group_3__0 ) ) | ( rulePathExpressionRule ) | ( ruleReferenceRule ) );";
        }
    }
 

    public static final BitSet FOLLOW_1 = new BitSet(new long[]{0x0000000000000000L});
    public static final BitSet FOLLOW_2 = new BitSet(new long[]{0x0000000000000002L});
    public static final BitSet FOLLOW_3 = new BitSet(new long[]{0x0000002000000000L});
    public static final BitSet FOLLOW_4 = new BitSet(new long[]{0x0000000000000002L,0x0000000000000001L});
    public static final BitSet FOLLOW_5 = new BitSet(new long[]{0x0000000000000030L});
    public static final BitSet FOLLOW_6 = new BitSet(new long[]{0x0000004000000000L});
    public static final BitSet FOLLOW_7 = new BitSet(new long[]{0x00000D8000000000L});
    public static final BitSet FOLLOW_8 = new BitSet(new long[]{0x0000020000000000L});
    public static final BitSet FOLLOW_9 = new BitSet(new long[]{0x8000000003C00000L});
    public static final BitSet FOLLOW_10 = new BitSet(new long[]{0x8000000003C00002L});
    public static final BitSet FOLLOW_11 = new BitSet(new long[]{0x8000040003FC0000L});
    public static final BitSet FOLLOW_12 = new BitSet(new long[]{0x8000040003FC0002L});
    public static final BitSet FOLLOW_13 = new BitSet(new long[]{0x0000000000000032L});
    public static final BitSet FOLLOW_14 = new BitSet(new long[]{0x0000100000000000L});
    public static final BitSet FOLLOW_15 = new BitSet(new long[]{0x8000000000000002L});
    public static final BitSet FOLLOW_16 = new BitSet(new long[]{0x0000200000000000L});
    public static final BitSet FOLLOW_17 = new BitSet(new long[]{0x80000000003C0000L});
    public static final BitSet FOLLOW_18 = new BitSet(new long[]{0x0000040000000000L});
    public static final BitSet FOLLOW_19 = new BitSet(new long[]{0x0000400000000000L});
    public static final BitSet FOLLOW_20 = new BitSet(new long[]{0x0000A00000000000L});
    public static final BitSet FOLLOW_21 = new BitSet(new long[]{0x8000000003FC0000L});
    public static final BitSet FOLLOW_22 = new BitSet(new long[]{0x0001000000000000L});
    public static final BitSet FOLLOW_23 = new BitSet(new long[]{0x0002000000000000L});
    public static final BitSet FOLLOW_24 = new BitSet(new long[]{0x0002000000000002L});
    public static final BitSet FOLLOW_25 = new BitSet(new long[]{0x19510403000201F0L,0x0000000000000004L});
    public static final BitSet FOLLOW_26 = new BitSet(new long[]{0x0004000000000000L});
    public static final BitSet FOLLOW_27 = new BitSet(new long[]{0x0004000000000002L});
    public static final BitSet FOLLOW_28 = new BitSet(new long[]{0x0008000000000000L});
    public static final BitSet FOLLOW_29 = new BitSet(new long[]{0x0008000000000002L});
    public static final BitSet FOLLOW_30 = new BitSet(new long[]{0x19410403000201F0L,0x0000000000000004L});
    public static final BitSet FOLLOW_31 = new BitSet(new long[]{0x00000000FC000000L});
    public static final BitSet FOLLOW_32 = new BitSet(new long[]{0x00000000FC000002L});
    public static final BitSet FOLLOW_33 = new BitSet(new long[]{0x19410403000201F2L,0x0000000000000004L});
    public static final BitSet FOLLOW_34 = new BitSet(new long[]{0x0000001C00000000L});
    public static final BitSet FOLLOW_35 = new BitSet(new long[]{0x0000001C00000002L});
    public static final BitSet FOLLOW_36 = new BitSet(new long[]{0x0020000000000000L});
    public static final BitSet FOLLOW_37 = new BitSet(new long[]{0x19410400000201F0L,0x0000000000000004L});
    public static final BitSet FOLLOW_38 = new BitSet(new long[]{0x0080000000000000L});
    public static final BitSet FOLLOW_39 = new BitSet(new long[]{0x0100000000000000L});
    public static final BitSet FOLLOW_40 = new BitSet(new long[]{0x1B510403000201F0L,0x0000000000000004L});
    public static final BitSet FOLLOW_41 = new BitSet(new long[]{0x0400000000000000L});
    public static final BitSet FOLLOW_42 = new BitSet(new long[]{0x0400000000000002L});
    public static final BitSet FOLLOW_43 = new BitSet(new long[]{0x0000000000000040L});
    public static final BitSet FOLLOW_44 = new BitSet(new long[]{0x0040000000000000L});
    public static final BitSet FOLLOW_45 = new BitSet(new long[]{0x19D10403000201F0L,0x0000000000000004L});
    public static final BitSet FOLLOW_46 = new BitSet(new long[]{0x2000000000000000L});
    public static final BitSet FOLLOW_47 = new BitSet(new long[]{0x2000000000000002L});
    public static final BitSet FOLLOW_48 = new BitSet(new long[]{0x0000008000000030L});
    public static final BitSet FOLLOW_49 = new BitSet(new long[]{0x4000000000000000L});
    public static final BitSet FOLLOW_50 = new BitSet(new long[]{0x0000000000018010L});
    public static final BitSet FOLLOW_51 = new BitSet(new long[]{0x0000000000020000L,0x0000000000000004L});
    public static final BitSet FOLLOW_52 = new BitSet(new long[]{0x00000000000201F0L,0x0000000000000004L});
    public static final BitSet FOLLOW_53 = new BitSet(new long[]{0x0000800000000000L});
    public static final BitSet FOLLOW_54 = new BitSet(new long[]{0x0480000000000000L});
    public static final BitSet FOLLOW_55 = new BitSet(new long[]{0x0000000000000000L,0x0000000000000002L});

}