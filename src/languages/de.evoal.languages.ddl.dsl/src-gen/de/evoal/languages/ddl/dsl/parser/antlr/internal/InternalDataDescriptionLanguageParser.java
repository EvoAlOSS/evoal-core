package de.evoal.languages.ddl.dsl.parser.antlr.internal;

import org.eclipse.xtext.*;
import org.eclipse.xtext.parser.*;
import org.eclipse.xtext.parser.impl.*;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.xtext.parser.antlr.AbstractInternalAntlrParser;
import org.eclipse.xtext.parser.antlr.XtextTokenStream;
import org.eclipse.xtext.parser.antlr.XtextTokenStream.HiddenTokens;
import org.eclipse.xtext.parser.antlr.AntlrDatatypeRuleToken;
import de.evoal.languages.ddl.dsl.services.DataDescriptionLanguageGrammarAccess;



import org.antlr.runtime.*;
import java.util.Stack;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
@SuppressWarnings("all")
public class InternalDataDescriptionLanguageParser extends AbstractInternalAntlrParser {
    public static final String[] tokenNames = new String[] {
        "<invalid>", "<EOR>", "<DOWN>", "<UP>", "RULE_STRING", "RULE_DOUBLE", "RULE_INT", "RULE_ID", "RULE_QUOTED_ID", "RULE_DIGIT", "RULE_EXPONENT", "RULE_ML_COMMENT", "RULE_SL_COMMENT", "RULE_WS", "RULE_ANY_OTHER", "'module'", "'{'", "'types'", "':'", "'data'", "'constraints'", "';'", "'}'", "'type'", "'of'", "'instance'", "'OR'", "'XOR'", "'AND'", "'!'", "'^'", "'('", "')'", "'['", "','", "']'", "'path'", "'self'", "'.'", "':='", "'\\u00B5'", "'\\u03BC'", "'true'", "'false'", "'@'", "'enum'", "'import'", "'from'", "'real'", "'integer'", "'boolean'", "'string'", "'nominal'", "'ordinal'", "'cardinal'", "'quotient'", "'>'", "'>='", "'='", "'!='", "'<='", "'<'", "'+'", "'-'", "'*'", "'/'", "'%'"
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
    public static final int RULE_ID=7;
    public static final int RULE_QUOTED_ID=8;
    public static final int RULE_DIGIT=9;
    public static final int T__26=26;
    public static final int T__27=27;
    public static final int T__28=28;
    public static final int RULE_INT=6;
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
    public static final int RULE_STRING=4;
    public static final int RULE_SL_COMMENT=12;
    public static final int T__37=37;
    public static final int RULE_DOUBLE=5;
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



    /*
      This grammar contains a lot of empty actions to work around a bug in ANTLR.
      Otherwise the ANTLR tool will create synpreds that cannot be compiled in some rare cases.
    */

     	private DataDescriptionLanguageGrammarAccess grammarAccess;

        public InternalDataDescriptionLanguageParser(TokenStream input, DataDescriptionLanguageGrammarAccess grammarAccess) {
            this(input);
            this.grammarAccess = grammarAccess;
            registerRules(grammarAccess.getGrammar());
        }

        @Override
        protected String getFirstRuleName() {
        	return "DataDescriptionModelRule";
       	}

       	@Override
       	protected DataDescriptionLanguageGrammarAccess getGrammarAccess() {
       		return grammarAccess;
       	}




    // $ANTLR start "entryRuleDataDescriptionModelRule"
    // InternalDataDescriptionLanguage.g:72:1: entryRuleDataDescriptionModelRule returns [EObject current=null] : iv_ruleDataDescriptionModelRule= ruleDataDescriptionModelRule EOF ;
    public final EObject entryRuleDataDescriptionModelRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleDataDescriptionModelRule = null;


        try {
            // InternalDataDescriptionLanguage.g:72:65: (iv_ruleDataDescriptionModelRule= ruleDataDescriptionModelRule EOF )
            // InternalDataDescriptionLanguage.g:73:2: iv_ruleDataDescriptionModelRule= ruleDataDescriptionModelRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getDataDescriptionModelRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleDataDescriptionModelRule=ruleDataDescriptionModelRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleDataDescriptionModelRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleDataDescriptionModelRule"


    // $ANTLR start "ruleDataDescriptionModelRule"
    // InternalDataDescriptionLanguage.g:79:1: ruleDataDescriptionModelRule returns [EObject current=null] : ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' (otherlv_4= 'types' otherlv_5= ':' ( (lv_types_6_0= ruleDataTypeDefinitionRule ) )* )? (otherlv_7= 'data' otherlv_8= ':' ( (lv_descriptions_9_0= ruleDataDescriptionRule ) )* )? (otherlv_10= 'constraints' otherlv_11= ':' ( ( (lv_constraints_12_0= ruleCallRule ) ) otherlv_13= ';' )* )? otherlv_14= '}' ) ;
    public final EObject ruleDataDescriptionModelRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_4=null;
        Token otherlv_5=null;
        Token otherlv_7=null;
        Token otherlv_8=null;
        Token otherlv_10=null;
        Token otherlv_11=null;
        Token otherlv_13=null;
        Token otherlv_14=null;
        EObject lv_imports_0_0 = null;

        AntlrDatatypeRuleToken lv_name_2_0 = null;

        EObject lv_types_6_0 = null;

        EObject lv_descriptions_9_0 = null;

        EObject lv_constraints_12_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:85:2: ( ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' (otherlv_4= 'types' otherlv_5= ':' ( (lv_types_6_0= ruleDataTypeDefinitionRule ) )* )? (otherlv_7= 'data' otherlv_8= ':' ( (lv_descriptions_9_0= ruleDataDescriptionRule ) )* )? (otherlv_10= 'constraints' otherlv_11= ':' ( ( (lv_constraints_12_0= ruleCallRule ) ) otherlv_13= ';' )* )? otherlv_14= '}' ) )
            // InternalDataDescriptionLanguage.g:86:2: ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' (otherlv_4= 'types' otherlv_5= ':' ( (lv_types_6_0= ruleDataTypeDefinitionRule ) )* )? (otherlv_7= 'data' otherlv_8= ':' ( (lv_descriptions_9_0= ruleDataDescriptionRule ) )* )? (otherlv_10= 'constraints' otherlv_11= ':' ( ( (lv_constraints_12_0= ruleCallRule ) ) otherlv_13= ';' )* )? otherlv_14= '}' )
            {
            // InternalDataDescriptionLanguage.g:86:2: ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' (otherlv_4= 'types' otherlv_5= ':' ( (lv_types_6_0= ruleDataTypeDefinitionRule ) )* )? (otherlv_7= 'data' otherlv_8= ':' ( (lv_descriptions_9_0= ruleDataDescriptionRule ) )* )? (otherlv_10= 'constraints' otherlv_11= ':' ( ( (lv_constraints_12_0= ruleCallRule ) ) otherlv_13= ';' )* )? otherlv_14= '}' )
            // InternalDataDescriptionLanguage.g:87:3: ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' (otherlv_4= 'types' otherlv_5= ':' ( (lv_types_6_0= ruleDataTypeDefinitionRule ) )* )? (otherlv_7= 'data' otherlv_8= ':' ( (lv_descriptions_9_0= ruleDataDescriptionRule ) )* )? (otherlv_10= 'constraints' otherlv_11= ':' ( ( (lv_constraints_12_0= ruleCallRule ) ) otherlv_13= ';' )* )? otherlv_14= '}'
            {
            // InternalDataDescriptionLanguage.g:87:3: ( (lv_imports_0_0= ruleImportRule ) )*
            loop1:
            do {
                int alt1=2;
                int LA1_0 = input.LA(1);

                if ( (LA1_0==46) ) {
                    alt1=1;
                }


                switch (alt1) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:88:4: (lv_imports_0_0= ruleImportRule )
            	    {
            	    // InternalDataDescriptionLanguage.g:88:4: (lv_imports_0_0= ruleImportRule )
            	    // InternalDataDescriptionLanguage.g:89:5: lv_imports_0_0= ruleImportRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getDataDescriptionModelRuleAccess().getImportsImportRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_3);
            	    lv_imports_0_0=ruleImportRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getDataDescriptionModelRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"imports",
            	      						lv_imports_0_0,
            	      						"de.evoal.languages.base.dsl.BaseLanguage.ImportRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop1;
                }
            } while (true);

            otherlv_1=(Token)match(input,15,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getDataDescriptionModelRuleAccess().getModuleKeyword_1());
              		
            }
            // InternalDataDescriptionLanguage.g:110:3: ( (lv_name_2_0= ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:111:4: (lv_name_2_0= ruleQualifiedName )
            {
            // InternalDataDescriptionLanguage.g:111:4: (lv_name_2_0= ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:112:5: lv_name_2_0= ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getDataDescriptionModelRuleAccess().getNameQualifiedNameParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_5);
            lv_name_2_0=ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getDataDescriptionModelRuleRule());
              					}
              					set(
              						current,
              						"name",
              						lv_name_2_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.QualifiedName");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_3=(Token)match(input,16,FOLLOW_6); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getDataDescriptionModelRuleAccess().getLeftCurlyBracketKeyword_3());
              		
            }
            // InternalDataDescriptionLanguage.g:133:3: (otherlv_4= 'types' otherlv_5= ':' ( (lv_types_6_0= ruleDataTypeDefinitionRule ) )* )?
            int alt3=2;
            int LA3_0 = input.LA(1);

            if ( (LA3_0==17) ) {
                alt3=1;
            }
            switch (alt3) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:134:4: otherlv_4= 'types' otherlv_5= ':' ( (lv_types_6_0= ruleDataTypeDefinitionRule ) )*
                    {
                    otherlv_4=(Token)match(input,17,FOLLOW_7); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_4, grammarAccess.getDataDescriptionModelRuleAccess().getTypesKeyword_4_0());
                      			
                    }
                    otherlv_5=(Token)match(input,18,FOLLOW_8); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_5, grammarAccess.getDataDescriptionModelRuleAccess().getColonKeyword_4_1());
                      			
                    }
                    // InternalDataDescriptionLanguage.g:142:4: ( (lv_types_6_0= ruleDataTypeDefinitionRule ) )*
                    loop2:
                    do {
                        int alt2=2;
                        int LA2_0 = input.LA(1);

                        if ( (LA2_0==44||(LA2_0>=52 && LA2_0<=55)) ) {
                            alt2=1;
                        }


                        switch (alt2) {
                    	case 1 :
                    	    // InternalDataDescriptionLanguage.g:143:5: (lv_types_6_0= ruleDataTypeDefinitionRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:143:5: (lv_types_6_0= ruleDataTypeDefinitionRule )
                    	    // InternalDataDescriptionLanguage.g:144:6: lv_types_6_0= ruleDataTypeDefinitionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      						newCompositeNode(grammarAccess.getDataDescriptionModelRuleAccess().getTypesDataTypeDefinitionRuleParserRuleCall_4_2_0());
                    	      					
                    	    }
                    	    pushFollow(FOLLOW_8);
                    	    lv_types_6_0=ruleDataTypeDefinitionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      						if (current==null) {
                    	      							current = createModelElementForParent(grammarAccess.getDataDescriptionModelRuleRule());
                    	      						}
                    	      						add(
                    	      							current,
                    	      							"types",
                    	      							lv_types_6_0,
                    	      							"de.evoal.languages.ddl.dsl.DataDescriptionLanguage.DataTypeDefinitionRule");
                    	      						afterParserOrEnumRuleCall();
                    	      					
                    	    }

                    	    }


                    	    }
                    	    break;

                    	default :
                    	    break loop2;
                        }
                    } while (true);


                    }
                    break;

            }

            // InternalDataDescriptionLanguage.g:162:3: (otherlv_7= 'data' otherlv_8= ':' ( (lv_descriptions_9_0= ruleDataDescriptionRule ) )* )?
            int alt5=2;
            int LA5_0 = input.LA(1);

            if ( (LA5_0==19) ) {
                alt5=1;
            }
            switch (alt5) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:163:4: otherlv_7= 'data' otherlv_8= ':' ( (lv_descriptions_9_0= ruleDataDescriptionRule ) )*
                    {
                    otherlv_7=(Token)match(input,19,FOLLOW_7); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_7, grammarAccess.getDataDescriptionModelRuleAccess().getDataKeyword_5_0());
                      			
                    }
                    otherlv_8=(Token)match(input,18,FOLLOW_9); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_8, grammarAccess.getDataDescriptionModelRuleAccess().getColonKeyword_5_1());
                      			
                    }
                    // InternalDataDescriptionLanguage.g:171:4: ( (lv_descriptions_9_0= ruleDataDescriptionRule ) )*
                    loop4:
                    do {
                        int alt4=2;
                        int LA4_0 = input.LA(1);

                        if ( (LA4_0==19||LA4_0==44||(LA4_0>=48 && LA4_0<=55)) ) {
                            alt4=1;
                        }


                        switch (alt4) {
                    	case 1 :
                    	    // InternalDataDescriptionLanguage.g:172:5: (lv_descriptions_9_0= ruleDataDescriptionRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:172:5: (lv_descriptions_9_0= ruleDataDescriptionRule )
                    	    // InternalDataDescriptionLanguage.g:173:6: lv_descriptions_9_0= ruleDataDescriptionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      						newCompositeNode(grammarAccess.getDataDescriptionModelRuleAccess().getDescriptionsDataDescriptionRuleParserRuleCall_5_2_0());
                    	      					
                    	    }
                    	    pushFollow(FOLLOW_9);
                    	    lv_descriptions_9_0=ruleDataDescriptionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      						if (current==null) {
                    	      							current = createModelElementForParent(grammarAccess.getDataDescriptionModelRuleRule());
                    	      						}
                    	      						add(
                    	      							current,
                    	      							"descriptions",
                    	      							lv_descriptions_9_0,
                    	      							"de.evoal.languages.ddl.dsl.DataDescriptionLanguage.DataDescriptionRule");
                    	      						afterParserOrEnumRuleCall();
                    	      					
                    	    }

                    	    }


                    	    }
                    	    break;

                    	default :
                    	    break loop4;
                        }
                    } while (true);


                    }
                    break;

            }

            // InternalDataDescriptionLanguage.g:191:3: (otherlv_10= 'constraints' otherlv_11= ':' ( ( (lv_constraints_12_0= ruleCallRule ) ) otherlv_13= ';' )* )?
            int alt7=2;
            int LA7_0 = input.LA(1);

            if ( (LA7_0==20) ) {
                alt7=1;
            }
            switch (alt7) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:192:4: otherlv_10= 'constraints' otherlv_11= ':' ( ( (lv_constraints_12_0= ruleCallRule ) ) otherlv_13= ';' )*
                    {
                    otherlv_10=(Token)match(input,20,FOLLOW_7); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_10, grammarAccess.getDataDescriptionModelRuleAccess().getConstraintsKeyword_6_0());
                      			
                    }
                    otherlv_11=(Token)match(input,18,FOLLOW_10); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_11, grammarAccess.getDataDescriptionModelRuleAccess().getColonKeyword_6_1());
                      			
                    }
                    // InternalDataDescriptionLanguage.g:200:4: ( ( (lv_constraints_12_0= ruleCallRule ) ) otherlv_13= ';' )*
                    loop6:
                    do {
                        int alt6=2;
                        int LA6_0 = input.LA(1);

                        if ( ((LA6_0>=RULE_ID && LA6_0<=RULE_QUOTED_ID)) ) {
                            alt6=1;
                        }


                        switch (alt6) {
                    	case 1 :
                    	    // InternalDataDescriptionLanguage.g:201:5: ( (lv_constraints_12_0= ruleCallRule ) ) otherlv_13= ';'
                    	    {
                    	    // InternalDataDescriptionLanguage.g:201:5: ( (lv_constraints_12_0= ruleCallRule ) )
                    	    // InternalDataDescriptionLanguage.g:202:6: (lv_constraints_12_0= ruleCallRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:202:6: (lv_constraints_12_0= ruleCallRule )
                    	    // InternalDataDescriptionLanguage.g:203:7: lv_constraints_12_0= ruleCallRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getDataDescriptionModelRuleAccess().getConstraintsCallRuleParserRuleCall_6_2_0_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_11);
                    	    lv_constraints_12_0=ruleCallRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getDataDescriptionModelRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"constraints",
                    	      								lv_constraints_12_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.CallRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }

                    	    otherlv_13=(Token)match(input,21,FOLLOW_10); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_13, grammarAccess.getDataDescriptionModelRuleAccess().getSemicolonKeyword_6_2_1());
                    	      				
                    	    }

                    	    }
                    	    break;

                    	default :
                    	    break loop6;
                        }
                    } while (true);


                    }
                    break;

            }

            otherlv_14=(Token)match(input,22,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_14, grammarAccess.getDataDescriptionModelRuleAccess().getRightCurlyBracketKeyword_7());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleDataDescriptionModelRule"


    // $ANTLR start "entryRuleDataTypeDefinitionRule"
    // InternalDataDescriptionLanguage.g:234:1: entryRuleDataTypeDefinitionRule returns [EObject current=null] : iv_ruleDataTypeDefinitionRule= ruleDataTypeDefinitionRule EOF ;
    public final EObject entryRuleDataTypeDefinitionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleDataTypeDefinitionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:234:63: (iv_ruleDataTypeDefinitionRule= ruleDataTypeDefinitionRule EOF )
            // InternalDataDescriptionLanguage.g:235:2: iv_ruleDataTypeDefinitionRule= ruleDataTypeDefinitionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getDataTypeDefinitionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleDataTypeDefinitionRule=ruleDataTypeDefinitionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleDataTypeDefinitionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleDataTypeDefinitionRule"


    // $ANTLR start "ruleDataTypeDefinitionRule"
    // InternalDataDescriptionLanguage.g:241:1: ruleDataTypeDefinitionRule returns [EObject current=null] : (this_BaseDataTypeTypeDefinitionRule_0= ruleBaseDataTypeTypeDefinitionRule | this_EnumTypeDefinitionRule_1= ruleEnumTypeDefinitionRule ) ;
    public final EObject ruleDataTypeDefinitionRule() throws RecognitionException {
        EObject current = null;

        EObject this_BaseDataTypeTypeDefinitionRule_0 = null;

        EObject this_EnumTypeDefinitionRule_1 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:247:2: ( (this_BaseDataTypeTypeDefinitionRule_0= ruleBaseDataTypeTypeDefinitionRule | this_EnumTypeDefinitionRule_1= ruleEnumTypeDefinitionRule ) )
            // InternalDataDescriptionLanguage.g:248:2: (this_BaseDataTypeTypeDefinitionRule_0= ruleBaseDataTypeTypeDefinitionRule | this_EnumTypeDefinitionRule_1= ruleEnumTypeDefinitionRule )
            {
            // InternalDataDescriptionLanguage.g:248:2: (this_BaseDataTypeTypeDefinitionRule_0= ruleBaseDataTypeTypeDefinitionRule | this_EnumTypeDefinitionRule_1= ruleEnumTypeDefinitionRule )
            int alt8=2;
            switch ( input.LA(1) ) {
            case 44:
                {
                int LA8_1 = input.LA(2);

                if ( (synpred8_InternalDataDescriptionLanguage()) ) {
                    alt8=1;
                }
                else if ( (true) ) {
                    alt8=2;
                }
                else {
                    if (state.backtracking>0) {state.failed=true; return current;}
                    NoViableAltException nvae =
                        new NoViableAltException("", 8, 1, input);

                    throw nvae;
                }
                }
                break;
            case 52:
                {
                int LA8_2 = input.LA(2);

                if ( (synpred8_InternalDataDescriptionLanguage()) ) {
                    alt8=1;
                }
                else if ( (true) ) {
                    alt8=2;
                }
                else {
                    if (state.backtracking>0) {state.failed=true; return current;}
                    NoViableAltException nvae =
                        new NoViableAltException("", 8, 2, input);

                    throw nvae;
                }
                }
                break;
            case 53:
                {
                int LA8_3 = input.LA(2);

                if ( (synpred8_InternalDataDescriptionLanguage()) ) {
                    alt8=1;
                }
                else if ( (true) ) {
                    alt8=2;
                }
                else {
                    if (state.backtracking>0) {state.failed=true; return current;}
                    NoViableAltException nvae =
                        new NoViableAltException("", 8, 3, input);

                    throw nvae;
                }
                }
                break;
            case 54:
            case 55:
                {
                alt8=1;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 8, 0, input);

                throw nvae;
            }

            switch (alt8) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:249:3: this_BaseDataTypeTypeDefinitionRule_0= ruleBaseDataTypeTypeDefinitionRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getDataTypeDefinitionRuleAccess().getBaseDataTypeTypeDefinitionRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_BaseDataTypeTypeDefinitionRule_0=ruleBaseDataTypeTypeDefinitionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_BaseDataTypeTypeDefinitionRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:261:3: this_EnumTypeDefinitionRule_1= ruleEnumTypeDefinitionRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getDataTypeDefinitionRuleAccess().getEnumTypeDefinitionRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_EnumTypeDefinitionRule_1=ruleEnumTypeDefinitionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_EnumTypeDefinitionRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleDataTypeDefinitionRule"


    // $ANTLR start "entryRuleBaseDataTypeTypeDefinitionRule"
    // InternalDataDescriptionLanguage.g:276:1: entryRuleBaseDataTypeTypeDefinitionRule returns [EObject current=null] : iv_ruleBaseDataTypeTypeDefinitionRule= ruleBaseDataTypeTypeDefinitionRule EOF ;
    public final EObject entryRuleBaseDataTypeTypeDefinitionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleBaseDataTypeTypeDefinitionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:276:71: (iv_ruleBaseDataTypeTypeDefinitionRule= ruleBaseDataTypeTypeDefinitionRule EOF )
            // InternalDataDescriptionLanguage.g:277:2: iv_ruleBaseDataTypeTypeDefinitionRule= ruleBaseDataTypeTypeDefinitionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getBaseDataTypeTypeDefinitionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleBaseDataTypeTypeDefinitionRule=ruleBaseDataTypeTypeDefinitionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleBaseDataTypeTypeDefinitionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleBaseDataTypeTypeDefinitionRule"


    // $ANTLR start "ruleBaseDataTypeTypeDefinitionRule"
    // InternalDataDescriptionLanguage.g:283:1: ruleBaseDataTypeTypeDefinitionRule returns [EObject current=null] : ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) ) otherlv_2= 'type' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= ';' ) ;
    public final EObject ruleBaseDataTypeTypeDefinitionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        Token otherlv_4=null;
        EObject lv_constraints_0_0 = null;

        Enumerator lv_scale_1_0 = null;

        AntlrDatatypeRuleToken lv_name_3_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:289:2: ( ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) ) otherlv_2= 'type' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= ';' ) )
            // InternalDataDescriptionLanguage.g:290:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) ) otherlv_2= 'type' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= ';' )
            {
            // InternalDataDescriptionLanguage.g:290:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) ) otherlv_2= 'type' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= ';' )
            // InternalDataDescriptionLanguage.g:291:3: ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) ) otherlv_2= 'type' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= ';'
            {
            // InternalDataDescriptionLanguage.g:291:3: ( (lv_constraints_0_0= ruleConstraintRule ) )*
            loop9:
            do {
                int alt9=2;
                int LA9_0 = input.LA(1);

                if ( (LA9_0==44) ) {
                    alt9=1;
                }


                switch (alt9) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:292:4: (lv_constraints_0_0= ruleConstraintRule )
            	    {
            	    // InternalDataDescriptionLanguage.g:292:4: (lv_constraints_0_0= ruleConstraintRule )
            	    // InternalDataDescriptionLanguage.g:293:5: lv_constraints_0_0= ruleConstraintRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_12);
            	    lv_constraints_0_0=ruleConstraintRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getBaseDataTypeTypeDefinitionRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"constraints",
            	      						lv_constraints_0_0,
            	      						"de.evoal.languages.base.dsl.BaseLanguage.ConstraintRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop9;
                }
            } while (true);

            // InternalDataDescriptionLanguage.g:310:3: ( (lv_scale_1_0= ruleScaleType ) )
            // InternalDataDescriptionLanguage.g:311:4: (lv_scale_1_0= ruleScaleType )
            {
            // InternalDataDescriptionLanguage.g:311:4: (lv_scale_1_0= ruleScaleType )
            // InternalDataDescriptionLanguage.g:312:5: lv_scale_1_0= ruleScaleType
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getScaleScaleTypeEnumRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_13);
            lv_scale_1_0=ruleScaleType();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getBaseDataTypeTypeDefinitionRuleRule());
              					}
              					set(
              						current,
              						"scale",
              						lv_scale_1_0,
              						"de.evoal.languages.ddl.dsl.DataDescriptionLanguage.ScaleType");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_2=(Token)match(input,23,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getTypeKeyword_2());
              		
            }
            // InternalDataDescriptionLanguage.g:333:3: ( (lv_name_3_0= ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:334:4: (lv_name_3_0= ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:334:4: (lv_name_3_0= ruleStringOrId )
            // InternalDataDescriptionLanguage.g:335:5: lv_name_3_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getNameStringOrIdParserRuleCall_3_0());
              				
            }
            pushFollow(FOLLOW_11);
            lv_name_3_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getBaseDataTypeTypeDefinitionRuleRule());
              					}
              					set(
              						current,
              						"name",
              						lv_name_3_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.StringOrId");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_4=(Token)match(input,21,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_4, grammarAccess.getBaseDataTypeTypeDefinitionRuleAccess().getSemicolonKeyword_4());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleBaseDataTypeTypeDefinitionRule"


    // $ANTLR start "entryRuleDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:360:1: entryRuleDataDescriptionRule returns [EObject current=null] : iv_ruleDataDescriptionRule= ruleDataDescriptionRule EOF ;
    public final EObject entryRuleDataDescriptionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleDataDescriptionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:360:60: (iv_ruleDataDescriptionRule= ruleDataDescriptionRule EOF )
            // InternalDataDescriptionLanguage.g:361:2: iv_ruleDataDescriptionRule= ruleDataDescriptionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getDataDescriptionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleDataDescriptionRule=ruleDataDescriptionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleDataDescriptionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleDataDescriptionRule"


    // $ANTLR start "ruleDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:367:1: ruleDataDescriptionRule returns [EObject current=null] : (this_TypedBaseDataDescriptionRule_0= ruleTypedBaseDataDescriptionRule | this_UntypedBaseDataDescriptionRule_1= ruleUntypedBaseDataDescriptionRule | this_EnumDataDescriptionRule_2= ruleEnumDataDescriptionRule | this_StructuredDataDescriptionRule_3= ruleStructuredDataDescriptionRule ) ;
    public final EObject ruleDataDescriptionRule() throws RecognitionException {
        EObject current = null;

        EObject this_TypedBaseDataDescriptionRule_0 = null;

        EObject this_UntypedBaseDataDescriptionRule_1 = null;

        EObject this_EnumDataDescriptionRule_2 = null;

        EObject this_StructuredDataDescriptionRule_3 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:373:2: ( (this_TypedBaseDataDescriptionRule_0= ruleTypedBaseDataDescriptionRule | this_UntypedBaseDataDescriptionRule_1= ruleUntypedBaseDataDescriptionRule | this_EnumDataDescriptionRule_2= ruleEnumDataDescriptionRule | this_StructuredDataDescriptionRule_3= ruleStructuredDataDescriptionRule ) )
            // InternalDataDescriptionLanguage.g:374:2: (this_TypedBaseDataDescriptionRule_0= ruleTypedBaseDataDescriptionRule | this_UntypedBaseDataDescriptionRule_1= ruleUntypedBaseDataDescriptionRule | this_EnumDataDescriptionRule_2= ruleEnumDataDescriptionRule | this_StructuredDataDescriptionRule_3= ruleStructuredDataDescriptionRule )
            {
            // InternalDataDescriptionLanguage.g:374:2: (this_TypedBaseDataDescriptionRule_0= ruleTypedBaseDataDescriptionRule | this_UntypedBaseDataDescriptionRule_1= ruleUntypedBaseDataDescriptionRule | this_EnumDataDescriptionRule_2= ruleEnumDataDescriptionRule | this_StructuredDataDescriptionRule_3= ruleStructuredDataDescriptionRule )
            int alt10=4;
            alt10 = dfa10.predict(input);
            switch (alt10) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:375:3: this_TypedBaseDataDescriptionRule_0= ruleTypedBaseDataDescriptionRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getDataDescriptionRuleAccess().getTypedBaseDataDescriptionRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_TypedBaseDataDescriptionRule_0=ruleTypedBaseDataDescriptionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_TypedBaseDataDescriptionRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:387:3: this_UntypedBaseDataDescriptionRule_1= ruleUntypedBaseDataDescriptionRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getDataDescriptionRuleAccess().getUntypedBaseDataDescriptionRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_UntypedBaseDataDescriptionRule_1=ruleUntypedBaseDataDescriptionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_UntypedBaseDataDescriptionRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:399:3: this_EnumDataDescriptionRule_2= ruleEnumDataDescriptionRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getDataDescriptionRuleAccess().getEnumDataDescriptionRuleParserRuleCall_2());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_EnumDataDescriptionRule_2=ruleEnumDataDescriptionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_EnumDataDescriptionRule_2;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 4 :
                    // InternalDataDescriptionLanguage.g:411:3: this_StructuredDataDescriptionRule_3= ruleStructuredDataDescriptionRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getDataDescriptionRuleAccess().getStructuredDataDescriptionRuleParserRuleCall_3());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_StructuredDataDescriptionRule_3=ruleStructuredDataDescriptionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_StructuredDataDescriptionRule_3;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleDataDescriptionRule"


    // $ANTLR start "entryRuleTypedBaseDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:426:1: entryRuleTypedBaseDataDescriptionRule returns [EObject current=null] : iv_ruleTypedBaseDataDescriptionRule= ruleTypedBaseDataDescriptionRule EOF ;
    public final EObject entryRuleTypedBaseDataDescriptionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleTypedBaseDataDescriptionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:426:69: (iv_ruleTypedBaseDataDescriptionRule= ruleTypedBaseDataDescriptionRule EOF )
            // InternalDataDescriptionLanguage.g:427:2: iv_ruleTypedBaseDataDescriptionRule= ruleTypedBaseDataDescriptionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getTypedBaseDataDescriptionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleTypedBaseDataDescriptionRule=ruleTypedBaseDataDescriptionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleTypedBaseDataDescriptionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleTypedBaseDataDescriptionRule"


    // $ANTLR start "ruleTypedBaseDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:433:1: ruleTypedBaseDataDescriptionRule returns [EObject current=null] : ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_representation_1_0= ruleRepresentationType ) ) otherlv_2= 'data' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= 'of' otherlv_5= 'type' ( ( ruleQualifiedName ) ) otherlv_7= ';' ) ;
    public final EObject ruleTypedBaseDataDescriptionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        Token otherlv_4=null;
        Token otherlv_5=null;
        Token otherlv_7=null;
        EObject lv_constraints_0_0 = null;

        Enumerator lv_representation_1_0 = null;

        AntlrDatatypeRuleToken lv_name_3_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:439:2: ( ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_representation_1_0= ruleRepresentationType ) ) otherlv_2= 'data' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= 'of' otherlv_5= 'type' ( ( ruleQualifiedName ) ) otherlv_7= ';' ) )
            // InternalDataDescriptionLanguage.g:440:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_representation_1_0= ruleRepresentationType ) ) otherlv_2= 'data' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= 'of' otherlv_5= 'type' ( ( ruleQualifiedName ) ) otherlv_7= ';' )
            {
            // InternalDataDescriptionLanguage.g:440:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_representation_1_0= ruleRepresentationType ) ) otherlv_2= 'data' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= 'of' otherlv_5= 'type' ( ( ruleQualifiedName ) ) otherlv_7= ';' )
            // InternalDataDescriptionLanguage.g:441:3: ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_representation_1_0= ruleRepresentationType ) ) otherlv_2= 'data' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= 'of' otherlv_5= 'type' ( ( ruleQualifiedName ) ) otherlv_7= ';'
            {
            // InternalDataDescriptionLanguage.g:441:3: ( (lv_constraints_0_0= ruleConstraintRule ) )*
            loop11:
            do {
                int alt11=2;
                int LA11_0 = input.LA(1);

                if ( (LA11_0==44) ) {
                    alt11=1;
                }


                switch (alt11) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:442:4: (lv_constraints_0_0= ruleConstraintRule )
            	    {
            	    // InternalDataDescriptionLanguage.g:442:4: (lv_constraints_0_0= ruleConstraintRule )
            	    // InternalDataDescriptionLanguage.g:443:5: lv_constraints_0_0= ruleConstraintRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_14);
            	    lv_constraints_0_0=ruleConstraintRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getTypedBaseDataDescriptionRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"constraints",
            	      						lv_constraints_0_0,
            	      						"de.evoal.languages.base.dsl.BaseLanguage.ConstraintRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop11;
                }
            } while (true);

            // InternalDataDescriptionLanguage.g:460:3: ( (lv_representation_1_0= ruleRepresentationType ) )
            // InternalDataDescriptionLanguage.g:461:4: (lv_representation_1_0= ruleRepresentationType )
            {
            // InternalDataDescriptionLanguage.g:461:4: (lv_representation_1_0= ruleRepresentationType )
            // InternalDataDescriptionLanguage.g:462:5: lv_representation_1_0= ruleRepresentationType
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getRepresentationRepresentationTypeEnumRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_15);
            lv_representation_1_0=ruleRepresentationType();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getTypedBaseDataDescriptionRuleRule());
              					}
              					set(
              						current,
              						"representation",
              						lv_representation_1_0,
              						"de.evoal.languages.ddl.dsl.DataDescriptionLanguage.RepresentationType");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_2=(Token)match(input,19,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getTypedBaseDataDescriptionRuleAccess().getDataKeyword_2());
              		
            }
            // InternalDataDescriptionLanguage.g:483:3: ( (lv_name_3_0= ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:484:4: (lv_name_3_0= ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:484:4: (lv_name_3_0= ruleStringOrId )
            // InternalDataDescriptionLanguage.g:485:5: lv_name_3_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getNameStringOrIdParserRuleCall_3_0());
              				
            }
            pushFollow(FOLLOW_16);
            lv_name_3_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getTypedBaseDataDescriptionRuleRule());
              					}
              					set(
              						current,
              						"name",
              						lv_name_3_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.StringOrId");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_4=(Token)match(input,24,FOLLOW_13); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_4, grammarAccess.getTypedBaseDataDescriptionRuleAccess().getOfKeyword_4());
              		
            }
            otherlv_5=(Token)match(input,23,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_5, grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeKeyword_5());
              		
            }
            // InternalDataDescriptionLanguage.g:510:3: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:511:4: ( ruleQualifiedName )
            {
            // InternalDataDescriptionLanguage.g:511:4: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:512:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getTypedBaseDataDescriptionRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getTypedBaseDataDescriptionRuleAccess().getTypeDataTypeTypeDefinitionCrossReference_6_0());
              				
            }
            pushFollow(FOLLOW_11);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_7=(Token)match(input,21,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_7, grammarAccess.getTypedBaseDataDescriptionRuleAccess().getSemicolonKeyword_7());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleTypedBaseDataDescriptionRule"


    // $ANTLR start "entryRuleUntypedBaseDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:537:1: entryRuleUntypedBaseDataDescriptionRule returns [EObject current=null] : iv_ruleUntypedBaseDataDescriptionRule= ruleUntypedBaseDataDescriptionRule EOF ;
    public final EObject entryRuleUntypedBaseDataDescriptionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleUntypedBaseDataDescriptionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:537:71: (iv_ruleUntypedBaseDataDescriptionRule= ruleUntypedBaseDataDescriptionRule EOF )
            // InternalDataDescriptionLanguage.g:538:2: iv_ruleUntypedBaseDataDescriptionRule= ruleUntypedBaseDataDescriptionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getUntypedBaseDataDescriptionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleUntypedBaseDataDescriptionRule=ruleUntypedBaseDataDescriptionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleUntypedBaseDataDescriptionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleUntypedBaseDataDescriptionRule"


    // $ANTLR start "ruleUntypedBaseDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:544:1: ruleUntypedBaseDataDescriptionRule returns [EObject current=null] : ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) )? ( (lv_representation_2_0= ruleRepresentationType ) ) otherlv_3= 'data' ( (lv_name_4_0= ruleStringOrId ) ) otherlv_5= ';' ) ;
    public final EObject ruleUntypedBaseDataDescriptionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_3=null;
        Token otherlv_5=null;
        EObject lv_constraints_0_0 = null;

        Enumerator lv_scale_1_0 = null;

        Enumerator lv_representation_2_0 = null;

        AntlrDatatypeRuleToken lv_name_4_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:550:2: ( ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) )? ( (lv_representation_2_0= ruleRepresentationType ) ) otherlv_3= 'data' ( (lv_name_4_0= ruleStringOrId ) ) otherlv_5= ';' ) )
            // InternalDataDescriptionLanguage.g:551:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) )? ( (lv_representation_2_0= ruleRepresentationType ) ) otherlv_3= 'data' ( (lv_name_4_0= ruleStringOrId ) ) otherlv_5= ';' )
            {
            // InternalDataDescriptionLanguage.g:551:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) )? ( (lv_representation_2_0= ruleRepresentationType ) ) otherlv_3= 'data' ( (lv_name_4_0= ruleStringOrId ) ) otherlv_5= ';' )
            // InternalDataDescriptionLanguage.g:552:3: ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) )? ( (lv_representation_2_0= ruleRepresentationType ) ) otherlv_3= 'data' ( (lv_name_4_0= ruleStringOrId ) ) otherlv_5= ';'
            {
            // InternalDataDescriptionLanguage.g:552:3: ( (lv_constraints_0_0= ruleConstraintRule ) )*
            loop12:
            do {
                int alt12=2;
                int LA12_0 = input.LA(1);

                if ( (LA12_0==44) ) {
                    alt12=1;
                }


                switch (alt12) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:553:4: (lv_constraints_0_0= ruleConstraintRule )
            	    {
            	    // InternalDataDescriptionLanguage.g:553:4: (lv_constraints_0_0= ruleConstraintRule )
            	    // InternalDataDescriptionLanguage.g:554:5: lv_constraints_0_0= ruleConstraintRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_17);
            	    lv_constraints_0_0=ruleConstraintRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getUntypedBaseDataDescriptionRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"constraints",
            	      						lv_constraints_0_0,
            	      						"de.evoal.languages.base.dsl.BaseLanguage.ConstraintRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop12;
                }
            } while (true);

            // InternalDataDescriptionLanguage.g:571:3: ( (lv_scale_1_0= ruleScaleType ) )?
            int alt13=2;
            int LA13_0 = input.LA(1);

            if ( ((LA13_0>=52 && LA13_0<=55)) ) {
                alt13=1;
            }
            switch (alt13) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:572:4: (lv_scale_1_0= ruleScaleType )
                    {
                    // InternalDataDescriptionLanguage.g:572:4: (lv_scale_1_0= ruleScaleType )
                    // InternalDataDescriptionLanguage.g:573:5: lv_scale_1_0= ruleScaleType
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getScaleScaleTypeEnumRuleCall_1_0());
                      				
                    }
                    pushFollow(FOLLOW_14);
                    lv_scale_1_0=ruleScaleType();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getUntypedBaseDataDescriptionRuleRule());
                      					}
                      					set(
                      						current,
                      						"scale",
                      						lv_scale_1_0,
                      						"de.evoal.languages.ddl.dsl.DataDescriptionLanguage.ScaleType");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }

            // InternalDataDescriptionLanguage.g:590:3: ( (lv_representation_2_0= ruleRepresentationType ) )
            // InternalDataDescriptionLanguage.g:591:4: (lv_representation_2_0= ruleRepresentationType )
            {
            // InternalDataDescriptionLanguage.g:591:4: (lv_representation_2_0= ruleRepresentationType )
            // InternalDataDescriptionLanguage.g:592:5: lv_representation_2_0= ruleRepresentationType
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getRepresentationRepresentationTypeEnumRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_15);
            lv_representation_2_0=ruleRepresentationType();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getUntypedBaseDataDescriptionRuleRule());
              					}
              					set(
              						current,
              						"representation",
              						lv_representation_2_0,
              						"de.evoal.languages.ddl.dsl.DataDescriptionLanguage.RepresentationType");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_3=(Token)match(input,19,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getDataKeyword_3());
              		
            }
            // InternalDataDescriptionLanguage.g:613:3: ( (lv_name_4_0= ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:614:4: (lv_name_4_0= ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:614:4: (lv_name_4_0= ruleStringOrId )
            // InternalDataDescriptionLanguage.g:615:5: lv_name_4_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getNameStringOrIdParserRuleCall_4_0());
              				
            }
            pushFollow(FOLLOW_11);
            lv_name_4_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getUntypedBaseDataDescriptionRuleRule());
              					}
              					set(
              						current,
              						"name",
              						lv_name_4_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.StringOrId");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_5=(Token)match(input,21,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_5, grammarAccess.getUntypedBaseDataDescriptionRuleAccess().getSemicolonKeyword_5());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleUntypedBaseDataDescriptionRule"


    // $ANTLR start "entryRuleEnumDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:640:1: entryRuleEnumDataDescriptionRule returns [EObject current=null] : iv_ruleEnumDataDescriptionRule= ruleEnumDataDescriptionRule EOF ;
    public final EObject entryRuleEnumDataDescriptionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleEnumDataDescriptionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:640:64: (iv_ruleEnumDataDescriptionRule= ruleEnumDataDescriptionRule EOF )
            // InternalDataDescriptionLanguage.g:641:2: iv_ruleEnumDataDescriptionRule= ruleEnumDataDescriptionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getEnumDataDescriptionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleEnumDataDescriptionRule=ruleEnumDataDescriptionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleEnumDataDescriptionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleEnumDataDescriptionRule"


    // $ANTLR start "ruleEnumDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:647:1: ruleEnumDataDescriptionRule returns [EObject current=null] : ( ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'data' ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= 'of' ( (lv_representation_4_0= ruleEnumRepresentation ) ) ( ( ruleQualifiedName ) ) otherlv_6= ';' ) ;
    public final EObject ruleEnumDataDescriptionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_6=null;
        EObject lv_constraints_0_0 = null;

        AntlrDatatypeRuleToken lv_name_2_0 = null;

        Enumerator lv_representation_4_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:653:2: ( ( ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'data' ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= 'of' ( (lv_representation_4_0= ruleEnumRepresentation ) ) ( ( ruleQualifiedName ) ) otherlv_6= ';' ) )
            // InternalDataDescriptionLanguage.g:654:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'data' ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= 'of' ( (lv_representation_4_0= ruleEnumRepresentation ) ) ( ( ruleQualifiedName ) ) otherlv_6= ';' )
            {
            // InternalDataDescriptionLanguage.g:654:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'data' ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= 'of' ( (lv_representation_4_0= ruleEnumRepresentation ) ) ( ( ruleQualifiedName ) ) otherlv_6= ';' )
            // InternalDataDescriptionLanguage.g:655:3: ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'data' ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= 'of' ( (lv_representation_4_0= ruleEnumRepresentation ) ) ( ( ruleQualifiedName ) ) otherlv_6= ';'
            {
            // InternalDataDescriptionLanguage.g:655:3: ( (lv_constraints_0_0= ruleConstraintRule ) )*
            loop14:
            do {
                int alt14=2;
                int LA14_0 = input.LA(1);

                if ( (LA14_0==44) ) {
                    alt14=1;
                }


                switch (alt14) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:656:4: (lv_constraints_0_0= ruleConstraintRule )
            	    {
            	    // InternalDataDescriptionLanguage.g:656:4: (lv_constraints_0_0= ruleConstraintRule )
            	    // InternalDataDescriptionLanguage.g:657:5: lv_constraints_0_0= ruleConstraintRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getEnumDataDescriptionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_18);
            	    lv_constraints_0_0=ruleConstraintRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getEnumDataDescriptionRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"constraints",
            	      						lv_constraints_0_0,
            	      						"de.evoal.languages.base.dsl.BaseLanguage.ConstraintRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop14;
                }
            } while (true);

            otherlv_1=(Token)match(input,19,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getEnumDataDescriptionRuleAccess().getDataKeyword_1());
              		
            }
            // InternalDataDescriptionLanguage.g:678:3: ( (lv_name_2_0= ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:679:4: (lv_name_2_0= ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:679:4: (lv_name_2_0= ruleStringOrId )
            // InternalDataDescriptionLanguage.g:680:5: lv_name_2_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getEnumDataDescriptionRuleAccess().getNameStringOrIdParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_16);
            lv_name_2_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getEnumDataDescriptionRuleRule());
              					}
              					set(
              						current,
              						"name",
              						lv_name_2_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.StringOrId");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_3=(Token)match(input,24,FOLLOW_19); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getEnumDataDescriptionRuleAccess().getOfKeyword_3());
              		
            }
            // InternalDataDescriptionLanguage.g:701:3: ( (lv_representation_4_0= ruleEnumRepresentation ) )
            // InternalDataDescriptionLanguage.g:702:4: (lv_representation_4_0= ruleEnumRepresentation )
            {
            // InternalDataDescriptionLanguage.g:702:4: (lv_representation_4_0= ruleEnumRepresentation )
            // InternalDataDescriptionLanguage.g:703:5: lv_representation_4_0= ruleEnumRepresentation
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getEnumDataDescriptionRuleAccess().getRepresentationEnumRepresentationEnumRuleCall_4_0());
              				
            }
            pushFollow(FOLLOW_4);
            lv_representation_4_0=ruleEnumRepresentation();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getEnumDataDescriptionRuleRule());
              					}
              					set(
              						current,
              						"representation",
              						lv_representation_4_0,
              						"de.evoal.languages.ddl.dsl.DataDescriptionLanguage.EnumRepresentation");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalDataDescriptionLanguage.g:720:3: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:721:4: ( ruleQualifiedName )
            {
            // InternalDataDescriptionLanguage.g:721:4: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:722:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getEnumDataDescriptionRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getEnumDataDescriptionRuleAccess().getTypeEnumDefinitionCrossReference_5_0());
              				
            }
            pushFollow(FOLLOW_11);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_6=(Token)match(input,21,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_6, grammarAccess.getEnumDataDescriptionRuleAccess().getSemicolonKeyword_6());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleEnumDataDescriptionRule"


    // $ANTLR start "entryRuleStructuredDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:747:1: entryRuleStructuredDataDescriptionRule returns [EObject current=null] : iv_ruleStructuredDataDescriptionRule= ruleStructuredDataDescriptionRule EOF ;
    public final EObject entryRuleStructuredDataDescriptionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleStructuredDataDescriptionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:747:70: (iv_ruleStructuredDataDescriptionRule= ruleStructuredDataDescriptionRule EOF )
            // InternalDataDescriptionLanguage.g:748:2: iv_ruleStructuredDataDescriptionRule= ruleStructuredDataDescriptionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getStructuredDataDescriptionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleStructuredDataDescriptionRule=ruleStructuredDataDescriptionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleStructuredDataDescriptionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleStructuredDataDescriptionRule"


    // $ANTLR start "ruleStructuredDataDescriptionRule"
    // InternalDataDescriptionLanguage.g:754:1: ruleStructuredDataDescriptionRule returns [EObject current=null] : ( ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'data' ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= 'of' otherlv_4= 'instance' ( ( ruleQualifiedName ) ) otherlv_6= ';' ) ;
    public final EObject ruleStructuredDataDescriptionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_4=null;
        Token otherlv_6=null;
        EObject lv_constraints_0_0 = null;

        AntlrDatatypeRuleToken lv_name_2_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:760:2: ( ( ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'data' ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= 'of' otherlv_4= 'instance' ( ( ruleQualifiedName ) ) otherlv_6= ';' ) )
            // InternalDataDescriptionLanguage.g:761:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'data' ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= 'of' otherlv_4= 'instance' ( ( ruleQualifiedName ) ) otherlv_6= ';' )
            {
            // InternalDataDescriptionLanguage.g:761:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'data' ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= 'of' otherlv_4= 'instance' ( ( ruleQualifiedName ) ) otherlv_6= ';' )
            // InternalDataDescriptionLanguage.g:762:3: ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'data' ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= 'of' otherlv_4= 'instance' ( ( ruleQualifiedName ) ) otherlv_6= ';'
            {
            // InternalDataDescriptionLanguage.g:762:3: ( (lv_constraints_0_0= ruleConstraintRule ) )*
            loop15:
            do {
                int alt15=2;
                int LA15_0 = input.LA(1);

                if ( (LA15_0==44) ) {
                    alt15=1;
                }


                switch (alt15) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:763:4: (lv_constraints_0_0= ruleConstraintRule )
            	    {
            	    // InternalDataDescriptionLanguage.g:763:4: (lv_constraints_0_0= ruleConstraintRule )
            	    // InternalDataDescriptionLanguage.g:764:5: lv_constraints_0_0= ruleConstraintRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getStructuredDataDescriptionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_18);
            	    lv_constraints_0_0=ruleConstraintRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getStructuredDataDescriptionRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"constraints",
            	      						lv_constraints_0_0,
            	      						"de.evoal.languages.base.dsl.BaseLanguage.ConstraintRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop15;
                }
            } while (true);

            otherlv_1=(Token)match(input,19,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getStructuredDataDescriptionRuleAccess().getDataKeyword_1());
              		
            }
            // InternalDataDescriptionLanguage.g:785:3: ( (lv_name_2_0= ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:786:4: (lv_name_2_0= ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:786:4: (lv_name_2_0= ruleStringOrId )
            // InternalDataDescriptionLanguage.g:787:5: lv_name_2_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getStructuredDataDescriptionRuleAccess().getNameStringOrIdParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_16);
            lv_name_2_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getStructuredDataDescriptionRuleRule());
              					}
              					set(
              						current,
              						"name",
              						lv_name_2_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.StringOrId");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_3=(Token)match(input,24,FOLLOW_20); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getStructuredDataDescriptionRuleAccess().getOfKeyword_3());
              		
            }
            otherlv_4=(Token)match(input,25,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_4, grammarAccess.getStructuredDataDescriptionRuleAccess().getInstanceKeyword_4());
              		
            }
            // InternalDataDescriptionLanguage.g:812:3: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:813:4: ( ruleQualifiedName )
            {
            // InternalDataDescriptionLanguage.g:813:4: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:814:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getStructuredDataDescriptionRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getStructuredDataDescriptionRuleAccess().getTypeClassDefinitionCrossReference_5_0());
              				
            }
            pushFollow(FOLLOW_11);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_6=(Token)match(input,21,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_6, grammarAccess.getStructuredDataDescriptionRuleAccess().getSemicolonKeyword_6());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleStructuredDataDescriptionRule"


    // $ANTLR start "entryRuleExpressionRule"
    // InternalDataDescriptionLanguage.g:839:1: entryRuleExpressionRule returns [EObject current=null] : iv_ruleExpressionRule= ruleExpressionRule EOF ;
    public final EObject entryRuleExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:839:55: (iv_ruleExpressionRule= ruleExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:840:2: iv_ruleExpressionRule= ruleExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleExpressionRule=ruleExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleExpressionRule"


    // $ANTLR start "ruleExpressionRule"
    // InternalDataDescriptionLanguage.g:846:1: ruleExpressionRule returns [EObject current=null] : this_OrExpressionRule_0= ruleOrExpressionRule ;
    public final EObject ruleExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_OrExpressionRule_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:852:2: (this_OrExpressionRule_0= ruleOrExpressionRule )
            // InternalDataDescriptionLanguage.g:853:2: this_OrExpressionRule_0= ruleOrExpressionRule
            {
            if ( state.backtracking==0 ) {

              		/* */
              	
            }
            if ( state.backtracking==0 ) {

              		newCompositeNode(grammarAccess.getExpressionRuleAccess().getOrExpressionRuleParserRuleCall());
              	
            }
            pushFollow(FOLLOW_2);
            this_OrExpressionRule_0=ruleOrExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              		current = this_OrExpressionRule_0;
              		afterParserOrEnumRuleCall();
              	
            }

            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleExpressionRule"


    // $ANTLR start "entryRuleOrExpressionRule"
    // InternalDataDescriptionLanguage.g:867:1: entryRuleOrExpressionRule returns [EObject current=null] : iv_ruleOrExpressionRule= ruleOrExpressionRule EOF ;
    public final EObject entryRuleOrExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleOrExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:867:57: (iv_ruleOrExpressionRule= ruleOrExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:868:2: iv_ruleOrExpressionRule= ruleOrExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getOrExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleOrExpressionRule=ruleOrExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleOrExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleOrExpressionRule"


    // $ANTLR start "ruleOrExpressionRule"
    // InternalDataDescriptionLanguage.g:874:1: ruleOrExpressionRule returns [EObject current=null] : (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? ) ;
    public final EObject ruleOrExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_XorExpressionRule_0 = null;

        EObject lv_subExpressions_3_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:880:2: ( (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? ) )
            // InternalDataDescriptionLanguage.g:881:2: (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? )
            {
            // InternalDataDescriptionLanguage.g:881:2: (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? )
            // InternalDataDescriptionLanguage.g:882:3: this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getOrExpressionRuleAccess().getXorExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_21);
            this_XorExpressionRule_0=ruleXorExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_XorExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDataDescriptionLanguage.g:893:3: ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )?
            int alt17=2;
            int LA17_0 = input.LA(1);

            if ( (LA17_0==26) ) {
                alt17=1;
            }
            switch (alt17) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:894:4: () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+
                    {
                    // InternalDataDescriptionLanguage.g:894:4: ()
                    // InternalDataDescriptionLanguage.g:895:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndAdd(
                      						grammarAccess.getOrExpressionRuleAccess().getOrExpressionSubExpressionsAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalDataDescriptionLanguage.g:904:4: (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+
                    int cnt16=0;
                    loop16:
                    do {
                        int alt16=2;
                        int LA16_0 = input.LA(1);

                        if ( (LA16_0==26) ) {
                            alt16=1;
                        }


                        switch (alt16) {
                    	case 1 :
                    	    // InternalDataDescriptionLanguage.g:905:5: otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) )
                    	    {
                    	    otherlv_2=(Token)match(input,26,FOLLOW_22); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_2, grammarAccess.getOrExpressionRuleAccess().getORKeyword_1_1_0());
                    	      				
                    	    }
                    	    // InternalDataDescriptionLanguage.g:909:5: ( (lv_subExpressions_3_0= ruleXorExpressionRule ) )
                    	    // InternalDataDescriptionLanguage.g:910:6: (lv_subExpressions_3_0= ruleXorExpressionRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:910:6: (lv_subExpressions_3_0= ruleXorExpressionRule )
                    	    // InternalDataDescriptionLanguage.g:911:7: lv_subExpressions_3_0= ruleXorExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getOrExpressionRuleAccess().getSubExpressionsXorExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_21);
                    	    lv_subExpressions_3_0=ruleXorExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getOrExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"subExpressions",
                    	      								lv_subExpressions_3_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.XorExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt16 >= 1 ) break loop16;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(16, input);
                                throw eee;
                        }
                        cnt16++;
                    } while (true);


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleOrExpressionRule"


    // $ANTLR start "entryRuleXorExpressionRule"
    // InternalDataDescriptionLanguage.g:934:1: entryRuleXorExpressionRule returns [EObject current=null] : iv_ruleXorExpressionRule= ruleXorExpressionRule EOF ;
    public final EObject entryRuleXorExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleXorExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:934:58: (iv_ruleXorExpressionRule= ruleXorExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:935:2: iv_ruleXorExpressionRule= ruleXorExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getXorExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleXorExpressionRule=ruleXorExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleXorExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleXorExpressionRule"


    // $ANTLR start "ruleXorExpressionRule"
    // InternalDataDescriptionLanguage.g:941:1: ruleXorExpressionRule returns [EObject current=null] : (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? ) ;
    public final EObject ruleXorExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_AndExpressionRule_0 = null;

        EObject lv_subExpressions_3_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:947:2: ( (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? ) )
            // InternalDataDescriptionLanguage.g:948:2: (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? )
            {
            // InternalDataDescriptionLanguage.g:948:2: (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? )
            // InternalDataDescriptionLanguage.g:949:3: this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getXorExpressionRuleAccess().getAndExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_23);
            this_AndExpressionRule_0=ruleAndExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_AndExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDataDescriptionLanguage.g:960:3: ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )?
            int alt19=2;
            int LA19_0 = input.LA(1);

            if ( (LA19_0==27) ) {
                alt19=1;
            }
            switch (alt19) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:961:4: () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+
                    {
                    // InternalDataDescriptionLanguage.g:961:4: ()
                    // InternalDataDescriptionLanguage.g:962:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndAdd(
                      						grammarAccess.getXorExpressionRuleAccess().getXorExpressionSubExpressionsAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalDataDescriptionLanguage.g:971:4: (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+
                    int cnt18=0;
                    loop18:
                    do {
                        int alt18=2;
                        int LA18_0 = input.LA(1);

                        if ( (LA18_0==27) ) {
                            alt18=1;
                        }


                        switch (alt18) {
                    	case 1 :
                    	    // InternalDataDescriptionLanguage.g:972:5: otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) )
                    	    {
                    	    otherlv_2=(Token)match(input,27,FOLLOW_22); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_2, grammarAccess.getXorExpressionRuleAccess().getXORKeyword_1_1_0());
                    	      				
                    	    }
                    	    // InternalDataDescriptionLanguage.g:976:5: ( (lv_subExpressions_3_0= ruleAndExpressionRule ) )
                    	    // InternalDataDescriptionLanguage.g:977:6: (lv_subExpressions_3_0= ruleAndExpressionRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:977:6: (lv_subExpressions_3_0= ruleAndExpressionRule )
                    	    // InternalDataDescriptionLanguage.g:978:7: lv_subExpressions_3_0= ruleAndExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getXorExpressionRuleAccess().getSubExpressionsAndExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_23);
                    	    lv_subExpressions_3_0=ruleAndExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getXorExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"subExpressions",
                    	      								lv_subExpressions_3_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.AndExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt18 >= 1 ) break loop18;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(18, input);
                                throw eee;
                        }
                        cnt18++;
                    } while (true);


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleXorExpressionRule"


    // $ANTLR start "entryRuleAndExpressionRule"
    // InternalDataDescriptionLanguage.g:1001:1: entryRuleAndExpressionRule returns [EObject current=null] : iv_ruleAndExpressionRule= ruleAndExpressionRule EOF ;
    public final EObject entryRuleAndExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAndExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1001:58: (iv_ruleAndExpressionRule= ruleAndExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:1002:2: iv_ruleAndExpressionRule= ruleAndExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getAndExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleAndExpressionRule=ruleAndExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleAndExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleAndExpressionRule"


    // $ANTLR start "ruleAndExpressionRule"
    // InternalDataDescriptionLanguage.g:1008:1: ruleAndExpressionRule returns [EObject current=null] : (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? ) ;
    public final EObject ruleAndExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_NotExpressionRule_0 = null;

        EObject lv_subExpressions_3_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1014:2: ( (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? ) )
            // InternalDataDescriptionLanguage.g:1015:2: (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? )
            {
            // InternalDataDescriptionLanguage.g:1015:2: (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? )
            // InternalDataDescriptionLanguage.g:1016:3: this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getAndExpressionRuleAccess().getNotExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_24);
            this_NotExpressionRule_0=ruleNotExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_NotExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDataDescriptionLanguage.g:1027:3: ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )?
            int alt21=2;
            int LA21_0 = input.LA(1);

            if ( (LA21_0==28) ) {
                alt21=1;
            }
            switch (alt21) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1028:4: () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+
                    {
                    // InternalDataDescriptionLanguage.g:1028:4: ()
                    // InternalDataDescriptionLanguage.g:1029:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndAdd(
                      						grammarAccess.getAndExpressionRuleAccess().getAndExpressionSubExpressionsAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalDataDescriptionLanguage.g:1038:4: (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+
                    int cnt20=0;
                    loop20:
                    do {
                        int alt20=2;
                        int LA20_0 = input.LA(1);

                        if ( (LA20_0==28) ) {
                            alt20=1;
                        }


                        switch (alt20) {
                    	case 1 :
                    	    // InternalDataDescriptionLanguage.g:1039:5: otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) )
                    	    {
                    	    otherlv_2=(Token)match(input,28,FOLLOW_22); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_2, grammarAccess.getAndExpressionRuleAccess().getANDKeyword_1_1_0());
                    	      				
                    	    }
                    	    // InternalDataDescriptionLanguage.g:1043:5: ( (lv_subExpressions_3_0= ruleNotExpressionRule ) )
                    	    // InternalDataDescriptionLanguage.g:1044:6: (lv_subExpressions_3_0= ruleNotExpressionRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:1044:6: (lv_subExpressions_3_0= ruleNotExpressionRule )
                    	    // InternalDataDescriptionLanguage.g:1045:7: lv_subExpressions_3_0= ruleNotExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getAndExpressionRuleAccess().getSubExpressionsNotExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_24);
                    	    lv_subExpressions_3_0=ruleNotExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getAndExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"subExpressions",
                    	      								lv_subExpressions_3_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.NotExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt20 >= 1 ) break loop20;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(20, input);
                                throw eee;
                        }
                        cnt20++;
                    } while (true);


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleAndExpressionRule"


    // $ANTLR start "entryRuleNotExpressionRule"
    // InternalDataDescriptionLanguage.g:1068:1: entryRuleNotExpressionRule returns [EObject current=null] : iv_ruleNotExpressionRule= ruleNotExpressionRule EOF ;
    public final EObject entryRuleNotExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleNotExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1068:58: (iv_ruleNotExpressionRule= ruleNotExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:1069:2: iv_ruleNotExpressionRule= ruleNotExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getNotExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleNotExpressionRule=ruleNotExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleNotExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleNotExpressionRule"


    // $ANTLR start "ruleNotExpressionRule"
    // InternalDataDescriptionLanguage.g:1075:1: ruleNotExpressionRule returns [EObject current=null] : (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) ) ;
    public final EObject ruleNotExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_ComparisonExpressionRule_0 = null;

        EObject lv_operand_3_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1081:2: ( (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) ) )
            // InternalDataDescriptionLanguage.g:1082:2: (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) )
            {
            // InternalDataDescriptionLanguage.g:1082:2: (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) )
            int alt22=2;
            int LA22_0 = input.LA(1);

            if ( ((LA22_0>=RULE_STRING && LA22_0<=RULE_QUOTED_ID)||LA22_0==19||LA22_0==25||LA22_0==31||LA22_0==33||(LA22_0>=36 && LA22_0<=37)||(LA22_0>=42 && LA22_0<=43)||(LA22_0>=62 && LA22_0<=63)) ) {
                alt22=1;
            }
            else if ( (LA22_0==29) ) {
                alt22=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 22, 0, input);

                throw nvae;
            }
            switch (alt22) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1083:3: this_ComparisonExpressionRule_0= ruleComparisonExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getNotExpressionRuleAccess().getComparisonExpressionRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_ComparisonExpressionRule_0=ruleComparisonExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_ComparisonExpressionRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1095:3: ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) )
                    {
                    // InternalDataDescriptionLanguage.g:1095:3: ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) )
                    // InternalDataDescriptionLanguage.g:1096:4: () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) )
                    {
                    // InternalDataDescriptionLanguage.g:1096:4: ()
                    // InternalDataDescriptionLanguage.g:1097:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElement(
                      						grammarAccess.getNotExpressionRuleAccess().getNotExpressionAction_1_0(),
                      						current);
                      				
                    }

                    }

                    otherlv_2=(Token)match(input,29,FOLLOW_25); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_2, grammarAccess.getNotExpressionRuleAccess().getExclamationMarkKeyword_1_1());
                      			
                    }
                    // InternalDataDescriptionLanguage.g:1110:4: ( (lv_operand_3_0= ruleComparisonExpressionRule ) )
                    // InternalDataDescriptionLanguage.g:1111:5: (lv_operand_3_0= ruleComparisonExpressionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1111:5: (lv_operand_3_0= ruleComparisonExpressionRule )
                    // InternalDataDescriptionLanguage.g:1112:6: lv_operand_3_0= ruleComparisonExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getNotExpressionRuleAccess().getOperandComparisonExpressionRuleParserRuleCall_1_2_0());
                      					
                    }
                    pushFollow(FOLLOW_2);
                    lv_operand_3_0=ruleComparisonExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getNotExpressionRuleRule());
                      						}
                      						set(
                      							current,
                      							"operand",
                      							lv_operand_3_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.ComparisonExpressionRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }


                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleNotExpressionRule"


    // $ANTLR start "entryRuleComparisonExpressionRule"
    // InternalDataDescriptionLanguage.g:1134:1: entryRuleComparisonExpressionRule returns [EObject current=null] : iv_ruleComparisonExpressionRule= ruleComparisonExpressionRule EOF ;
    public final EObject entryRuleComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleComparisonExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1134:65: (iv_ruleComparisonExpressionRule= ruleComparisonExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:1135:2: iv_ruleComparisonExpressionRule= ruleComparisonExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getComparisonExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleComparisonExpressionRule=ruleComparisonExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleComparisonExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleComparisonExpressionRule"


    // $ANTLR start "ruleComparisonExpressionRule"
    // InternalDataDescriptionLanguage.g:1141:1: ruleComparisonExpressionRule returns [EObject current=null] : (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? ) ;
    public final EObject ruleComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_AddOrSubtractExpressionRule_0 = null;

        EObject lv_comparison_2_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1147:2: ( (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? ) )
            // InternalDataDescriptionLanguage.g:1148:2: (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? )
            {
            // InternalDataDescriptionLanguage.g:1148:2: (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? )
            // InternalDataDescriptionLanguage.g:1149:3: this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getComparisonExpressionRuleAccess().getAddOrSubtractExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_26);
            this_AddOrSubtractExpressionRule_0=ruleAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_AddOrSubtractExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDataDescriptionLanguage.g:1160:3: ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )?
            int alt24=2;
            int LA24_0 = input.LA(1);

            if ( ((LA24_0>=56 && LA24_0<=61)) ) {
                alt24=1;
            }
            switch (alt24) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1161:4: () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+
                    {
                    // InternalDataDescriptionLanguage.g:1161:4: ()
                    // InternalDataDescriptionLanguage.g:1162:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndSet(
                      						grammarAccess.getComparisonExpressionRuleAccess().getComparisonExpressionLeftOperandAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalDataDescriptionLanguage.g:1171:4: ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+
                    int cnt23=0;
                    loop23:
                    do {
                        int alt23=2;
                        int LA23_0 = input.LA(1);

                        if ( ((LA23_0>=56 && LA23_0<=61)) ) {
                            alt23=1;
                        }


                        switch (alt23) {
                    	case 1 :
                    	    // InternalDataDescriptionLanguage.g:1172:5: (lv_comparison_2_0= rulePartialComparisonExpressionRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:1172:5: (lv_comparison_2_0= rulePartialComparisonExpressionRule )
                    	    // InternalDataDescriptionLanguage.g:1173:6: lv_comparison_2_0= rulePartialComparisonExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      						newCompositeNode(grammarAccess.getComparisonExpressionRuleAccess().getComparisonPartialComparisonExpressionRuleParserRuleCall_1_1_0());
                    	      					
                    	    }
                    	    pushFollow(FOLLOW_26);
                    	    lv_comparison_2_0=rulePartialComparisonExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      						if (current==null) {
                    	      							current = createModelElementForParent(grammarAccess.getComparisonExpressionRuleRule());
                    	      						}
                    	      						add(
                    	      							current,
                    	      							"comparison",
                    	      							lv_comparison_2_0,
                    	      							"de.evoal.languages.base.dsl.BaseLanguage.PartialComparisonExpressionRule");
                    	      						afterParserOrEnumRuleCall();
                    	      					
                    	    }

                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt23 >= 1 ) break loop23;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(23, input);
                                throw eee;
                        }
                        cnt23++;
                    } while (true);


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleComparisonExpressionRule"


    // $ANTLR start "entryRulePartialComparisonExpressionRule"
    // InternalDataDescriptionLanguage.g:1195:1: entryRulePartialComparisonExpressionRule returns [EObject current=null] : iv_rulePartialComparisonExpressionRule= rulePartialComparisonExpressionRule EOF ;
    public final EObject entryRulePartialComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePartialComparisonExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1195:72: (iv_rulePartialComparisonExpressionRule= rulePartialComparisonExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:1196:2: iv_rulePartialComparisonExpressionRule= rulePartialComparisonExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getPartialComparisonExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_rulePartialComparisonExpressionRule=rulePartialComparisonExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_rulePartialComparisonExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRulePartialComparisonExpressionRule"


    // $ANTLR start "rulePartialComparisonExpressionRule"
    // InternalDataDescriptionLanguage.g:1202:1: rulePartialComparisonExpressionRule returns [EObject current=null] : ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) ) ;
    public final EObject rulePartialComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        Enumerator lv_operator_0_0 = null;

        EObject lv_subExpression_1_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1208:2: ( ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) ) )
            // InternalDataDescriptionLanguage.g:1209:2: ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) )
            {
            // InternalDataDescriptionLanguage.g:1209:2: ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) )
            // InternalDataDescriptionLanguage.g:1210:3: ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) )
            {
            // InternalDataDescriptionLanguage.g:1210:3: ( (lv_operator_0_0= ruleComparisonOperatorRule ) )
            // InternalDataDescriptionLanguage.g:1211:4: (lv_operator_0_0= ruleComparisonOperatorRule )
            {
            // InternalDataDescriptionLanguage.g:1211:4: (lv_operator_0_0= ruleComparisonOperatorRule )
            // InternalDataDescriptionLanguage.g:1212:5: lv_operator_0_0= ruleComparisonOperatorRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getPartialComparisonExpressionRuleAccess().getOperatorComparisonOperatorRuleEnumRuleCall_0_0());
              				
            }
            pushFollow(FOLLOW_25);
            lv_operator_0_0=ruleComparisonOperatorRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getPartialComparisonExpressionRuleRule());
              					}
              					set(
              						current,
              						"operator",
              						lv_operator_0_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.ComparisonOperatorRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalDataDescriptionLanguage.g:1229:3: ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) )
            // InternalDataDescriptionLanguage.g:1230:4: (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:1230:4: (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule )
            // InternalDataDescriptionLanguage.g:1231:5: lv_subExpression_1_0= ruleAddOrSubtractExpressionRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getPartialComparisonExpressionRuleAccess().getSubExpressionAddOrSubtractExpressionRuleParserRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_2);
            lv_subExpression_1_0=ruleAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getPartialComparisonExpressionRuleRule());
              					}
              					set(
              						current,
              						"subExpression",
              						lv_subExpression_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.AddOrSubtractExpressionRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "rulePartialComparisonExpressionRule"


    // $ANTLR start "entryRuleAddOrSubtractExpressionRule"
    // InternalDataDescriptionLanguage.g:1252:1: entryRuleAddOrSubtractExpressionRule returns [EObject current=null] : iv_ruleAddOrSubtractExpressionRule= ruleAddOrSubtractExpressionRule EOF ;
    public final EObject entryRuleAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAddOrSubtractExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1252:68: (iv_ruleAddOrSubtractExpressionRule= ruleAddOrSubtractExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:1253:2: iv_ruleAddOrSubtractExpressionRule= ruleAddOrSubtractExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getAddOrSubtractExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleAddOrSubtractExpressionRule=ruleAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleAddOrSubtractExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleAddOrSubtractExpressionRule"


    // $ANTLR start "ruleAddOrSubtractExpressionRule"
    // InternalDataDescriptionLanguage.g:1259:1: ruleAddOrSubtractExpressionRule returns [EObject current=null] : (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? ) ;
    public final EObject ruleAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_MultiplyDivideModuloExpressionRule_0 = null;

        Enumerator lv_operators_2_0 = null;

        EObject lv_operands_3_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1265:2: ( (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? ) )
            // InternalDataDescriptionLanguage.g:1266:2: (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? )
            {
            // InternalDataDescriptionLanguage.g:1266:2: (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? )
            // InternalDataDescriptionLanguage.g:1267:3: this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getAddOrSubtractExpressionRuleAccess().getMultiplyDivideModuloExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_27);
            this_MultiplyDivideModuloExpressionRule_0=ruleMultiplyDivideModuloExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_MultiplyDivideModuloExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDataDescriptionLanguage.g:1278:3: ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )?
            int alt26=2;
            int LA26_0 = input.LA(1);

            if ( ((LA26_0>=62 && LA26_0<=63)) ) {
                alt26=1;
            }
            switch (alt26) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1279:4: () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+
                    {
                    // InternalDataDescriptionLanguage.g:1279:4: ()
                    // InternalDataDescriptionLanguage.g:1280:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndSet(
                      						grammarAccess.getAddOrSubtractExpressionRuleAccess().getAddOrSubtractExpressionLeftOperandAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalDataDescriptionLanguage.g:1289:4: ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+
                    int cnt25=0;
                    loop25:
                    do {
                        int alt25=2;
                        int LA25_0 = input.LA(1);

                        if ( ((LA25_0>=62 && LA25_0<=63)) ) {
                            alt25=1;
                        }


                        switch (alt25) {
                    	case 1 :
                    	    // InternalDataDescriptionLanguage.g:1290:5: ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:1290:5: ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )
                    	    // InternalDataDescriptionLanguage.g:1291:6: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:1291:6: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    // InternalDataDescriptionLanguage.g:1292:7: lv_operators_2_0= ruleAddOrSubtractOperatorRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperatorsAddOrSubtractOperatorRuleEnumRuleCall_1_1_0_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_25);
                    	    lv_operators_2_0=ruleAddOrSubtractOperatorRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getAddOrSubtractExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"operators",
                    	      								lv_operators_2_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.AddOrSubtractOperatorRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }

                    	    // InternalDataDescriptionLanguage.g:1309:5: ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) )
                    	    // InternalDataDescriptionLanguage.g:1310:6: (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:1310:6: (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule )
                    	    // InternalDataDescriptionLanguage.g:1311:7: lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperandsMultiplyDivideModuloExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_27);
                    	    lv_operands_3_0=ruleMultiplyDivideModuloExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getAddOrSubtractExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"operands",
                    	      								lv_operands_3_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.MultiplyDivideModuloExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt25 >= 1 ) break loop25;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(25, input);
                                throw eee;
                        }
                        cnt25++;
                    } while (true);


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleAddOrSubtractExpressionRule"


    // $ANTLR start "entryRuleMultiplyDivideModuloExpressionRule"
    // InternalDataDescriptionLanguage.g:1334:1: entryRuleMultiplyDivideModuloExpressionRule returns [EObject current=null] : iv_ruleMultiplyDivideModuloExpressionRule= ruleMultiplyDivideModuloExpressionRule EOF ;
    public final EObject entryRuleMultiplyDivideModuloExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleMultiplyDivideModuloExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1334:75: (iv_ruleMultiplyDivideModuloExpressionRule= ruleMultiplyDivideModuloExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:1335:2: iv_ruleMultiplyDivideModuloExpressionRule= ruleMultiplyDivideModuloExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getMultiplyDivideModuloExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleMultiplyDivideModuloExpressionRule=ruleMultiplyDivideModuloExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleMultiplyDivideModuloExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleMultiplyDivideModuloExpressionRule"


    // $ANTLR start "ruleMultiplyDivideModuloExpressionRule"
    // InternalDataDescriptionLanguage.g:1341:1: ruleMultiplyDivideModuloExpressionRule returns [EObject current=null] : (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? ) ;
    public final EObject ruleMultiplyDivideModuloExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_PowerOfExpressionRule_0 = null;

        Enumerator lv_operators_2_0 = null;

        EObject lv_operands_3_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1347:2: ( (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? ) )
            // InternalDataDescriptionLanguage.g:1348:2: (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? )
            {
            // InternalDataDescriptionLanguage.g:1348:2: (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? )
            // InternalDataDescriptionLanguage.g:1349:3: this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getPowerOfExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_28);
            this_PowerOfExpressionRule_0=rulePowerOfExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_PowerOfExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDataDescriptionLanguage.g:1360:3: ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )?
            int alt28=2;
            int LA28_0 = input.LA(1);

            if ( ((LA28_0>=64 && LA28_0<=66)) ) {
                alt28=1;
            }
            switch (alt28) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1361:4: () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+
                    {
                    // InternalDataDescriptionLanguage.g:1361:4: ()
                    // InternalDataDescriptionLanguage.g:1362:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndSet(
                      						grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getMultiplyDivideModuloExpressionLeftOperandAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalDataDescriptionLanguage.g:1371:4: ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+
                    int cnt27=0;
                    loop27:
                    do {
                        int alt27=2;
                        int LA27_0 = input.LA(1);

                        if ( ((LA27_0>=64 && LA27_0<=66)) ) {
                            alt27=1;
                        }


                        switch (alt27) {
                    	case 1 :
                    	    // InternalDataDescriptionLanguage.g:1372:5: ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:1372:5: ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) )
                    	    // InternalDataDescriptionLanguage.g:1373:6: (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:1373:6: (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule )
                    	    // InternalDataDescriptionLanguage.g:1374:7: lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperatorsMultiplyDivideModuloOperatorRuleEnumRuleCall_1_1_0_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_25);
                    	    lv_operators_2_0=ruleMultiplyDivideModuloOperatorRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getMultiplyDivideModuloExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"operators",
                    	      								lv_operators_2_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.MultiplyDivideModuloOperatorRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }

                    	    // InternalDataDescriptionLanguage.g:1391:5: ( (lv_operands_3_0= rulePowerOfExpressionRule ) )
                    	    // InternalDataDescriptionLanguage.g:1392:6: (lv_operands_3_0= rulePowerOfExpressionRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:1392:6: (lv_operands_3_0= rulePowerOfExpressionRule )
                    	    // InternalDataDescriptionLanguage.g:1393:7: lv_operands_3_0= rulePowerOfExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperandsPowerOfExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_28);
                    	    lv_operands_3_0=rulePowerOfExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getMultiplyDivideModuloExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"operands",
                    	      								lv_operands_3_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.PowerOfExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt27 >= 1 ) break loop27;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(27, input);
                                throw eee;
                        }
                        cnt27++;
                    } while (true);


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleMultiplyDivideModuloExpressionRule"


    // $ANTLR start "entryRulePowerOfExpressionRule"
    // InternalDataDescriptionLanguage.g:1416:1: entryRulePowerOfExpressionRule returns [EObject current=null] : iv_rulePowerOfExpressionRule= rulePowerOfExpressionRule EOF ;
    public final EObject entryRulePowerOfExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePowerOfExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1416:62: (iv_rulePowerOfExpressionRule= rulePowerOfExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:1417:2: iv_rulePowerOfExpressionRule= rulePowerOfExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getPowerOfExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_rulePowerOfExpressionRule=rulePowerOfExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_rulePowerOfExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRulePowerOfExpressionRule"


    // $ANTLR start "rulePowerOfExpressionRule"
    // InternalDataDescriptionLanguage.g:1423:1: rulePowerOfExpressionRule returns [EObject current=null] : (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? ) ;
    public final EObject rulePowerOfExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_UnaryAddOrSubtractExpressionRule_0 = null;

        EObject lv_rightOperand_3_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1429:2: ( (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? ) )
            // InternalDataDescriptionLanguage.g:1430:2: (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? )
            {
            // InternalDataDescriptionLanguage.g:1430:2: (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? )
            // InternalDataDescriptionLanguage.g:1431:3: this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getPowerOfExpressionRuleAccess().getUnaryAddOrSubtractExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_29);
            this_UnaryAddOrSubtractExpressionRule_0=ruleUnaryAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_UnaryAddOrSubtractExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDataDescriptionLanguage.g:1442:3: ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )?
            int alt29=2;
            int LA29_0 = input.LA(1);

            if ( (LA29_0==30) ) {
                alt29=1;
            }
            switch (alt29) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1443:4: () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) )
                    {
                    // InternalDataDescriptionLanguage.g:1443:4: ()
                    // InternalDataDescriptionLanguage.g:1444:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndSet(
                      						grammarAccess.getPowerOfExpressionRuleAccess().getPowerOfExpressionLeftOperandAction_1_0(),
                      						current);
                      				
                    }

                    }

                    otherlv_2=(Token)match(input,30,FOLLOW_25); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_2, grammarAccess.getPowerOfExpressionRuleAccess().getCircumflexAccentKeyword_1_1());
                      			
                    }
                    // InternalDataDescriptionLanguage.g:1457:4: ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) )
                    // InternalDataDescriptionLanguage.g:1458:5: (lv_rightOperand_3_0= rulePowerOfExpressionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1458:5: (lv_rightOperand_3_0= rulePowerOfExpressionRule )
                    // InternalDataDescriptionLanguage.g:1459:6: lv_rightOperand_3_0= rulePowerOfExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getPowerOfExpressionRuleAccess().getRightOperandPowerOfExpressionRuleParserRuleCall_1_2_0());
                      					
                    }
                    pushFollow(FOLLOW_2);
                    lv_rightOperand_3_0=rulePowerOfExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getPowerOfExpressionRuleRule());
                      						}
                      						set(
                      							current,
                      							"rightOperand",
                      							lv_rightOperand_3_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.PowerOfExpressionRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "rulePowerOfExpressionRule"


    // $ANTLR start "entryRuleUnaryAddOrSubtractExpressionRule"
    // InternalDataDescriptionLanguage.g:1481:1: entryRuleUnaryAddOrSubtractExpressionRule returns [EObject current=null] : iv_ruleUnaryAddOrSubtractExpressionRule= ruleUnaryAddOrSubtractExpressionRule EOF ;
    public final EObject entryRuleUnaryAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleUnaryAddOrSubtractExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1481:73: (iv_ruleUnaryAddOrSubtractExpressionRule= ruleUnaryAddOrSubtractExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:1482:2: iv_ruleUnaryAddOrSubtractExpressionRule= ruleUnaryAddOrSubtractExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getUnaryAddOrSubtractExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleUnaryAddOrSubtractExpressionRule=ruleUnaryAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleUnaryAddOrSubtractExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleUnaryAddOrSubtractExpressionRule"


    // $ANTLR start "ruleUnaryAddOrSubtractExpressionRule"
    // InternalDataDescriptionLanguage.g:1488:1: ruleUnaryAddOrSubtractExpressionRule returns [EObject current=null] : (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) ) ;
    public final EObject ruleUnaryAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_PrimaryExpressionRule_0 = null;

        Enumerator lv_operators_2_0 = null;

        EObject lv_subExpression_3_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1494:2: ( (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) ) )
            // InternalDataDescriptionLanguage.g:1495:2: (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) )
            {
            // InternalDataDescriptionLanguage.g:1495:2: (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) )
            int alt31=2;
            int LA31_0 = input.LA(1);

            if ( ((LA31_0>=RULE_STRING && LA31_0<=RULE_QUOTED_ID)||LA31_0==19||LA31_0==25||LA31_0==31||LA31_0==33||(LA31_0>=36 && LA31_0<=37)||(LA31_0>=42 && LA31_0<=43)) ) {
                alt31=1;
            }
            else if ( ((LA31_0>=62 && LA31_0<=63)) ) {
                alt31=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 31, 0, input);

                throw nvae;
            }
            switch (alt31) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1496:3: this_PrimaryExpressionRule_0= rulePrimaryExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getPrimaryExpressionRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_PrimaryExpressionRule_0=rulePrimaryExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_PrimaryExpressionRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1508:3: ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) )
                    {
                    // InternalDataDescriptionLanguage.g:1508:3: ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) )
                    // InternalDataDescriptionLanguage.g:1509:4: () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) )
                    {
                    // InternalDataDescriptionLanguage.g:1509:4: ()
                    // InternalDataDescriptionLanguage.g:1510:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElement(
                      						grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getUnaryAddOrSubtractExpressionAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalDataDescriptionLanguage.g:1519:4: ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+
                    int cnt30=0;
                    loop30:
                    do {
                        int alt30=2;
                        int LA30_0 = input.LA(1);

                        if ( ((LA30_0>=62 && LA30_0<=63)) ) {
                            alt30=1;
                        }


                        switch (alt30) {
                    	case 1 :
                    	    // InternalDataDescriptionLanguage.g:1520:5: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:1520:5: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    // InternalDataDescriptionLanguage.g:1521:6: lv_operators_2_0= ruleAddOrSubtractOperatorRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      						newCompositeNode(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getOperatorsAddOrSubtractOperatorRuleEnumRuleCall_1_1_0());
                    	      					
                    	    }
                    	    pushFollow(FOLLOW_25);
                    	    lv_operators_2_0=ruleAddOrSubtractOperatorRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      						if (current==null) {
                    	      							current = createModelElementForParent(grammarAccess.getUnaryAddOrSubtractExpressionRuleRule());
                    	      						}
                    	      						add(
                    	      							current,
                    	      							"operators",
                    	      							lv_operators_2_0,
                    	      							"de.evoal.languages.base.dsl.BaseLanguage.AddOrSubtractOperatorRule");
                    	      						afterParserOrEnumRuleCall();
                    	      					
                    	    }

                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt30 >= 1 ) break loop30;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(30, input);
                                throw eee;
                        }
                        cnt30++;
                    } while (true);

                    // InternalDataDescriptionLanguage.g:1538:4: ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) )
                    // InternalDataDescriptionLanguage.g:1539:5: (lv_subExpression_3_0= rulePrimaryExpressionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1539:5: (lv_subExpression_3_0= rulePrimaryExpressionRule )
                    // InternalDataDescriptionLanguage.g:1540:6: lv_subExpression_3_0= rulePrimaryExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getSubExpressionPrimaryExpressionRuleParserRuleCall_1_2_0());
                      					
                    }
                    pushFollow(FOLLOW_2);
                    lv_subExpression_3_0=rulePrimaryExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getUnaryAddOrSubtractExpressionRuleRule());
                      						}
                      						set(
                      							current,
                      							"subExpression",
                      							lv_subExpression_3_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.PrimaryExpressionRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }


                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleUnaryAddOrSubtractExpressionRule"


    // $ANTLR start "entryRulePrimaryExpressionRule"
    // InternalDataDescriptionLanguage.g:1562:1: entryRulePrimaryExpressionRule returns [EObject current=null] : iv_rulePrimaryExpressionRule= rulePrimaryExpressionRule EOF ;
    public final EObject entryRulePrimaryExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePrimaryExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1562:62: (iv_rulePrimaryExpressionRule= rulePrimaryExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:1563:2: iv_rulePrimaryExpressionRule= rulePrimaryExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getPrimaryExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_rulePrimaryExpressionRule=rulePrimaryExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_rulePrimaryExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRulePrimaryExpressionRule"


    // $ANTLR start "rulePrimaryExpressionRule"
    // InternalDataDescriptionLanguage.g:1569:1: rulePrimaryExpressionRule returns [EObject current=null] : (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule ) ;
    public final EObject rulePrimaryExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_3=null;
        Token otherlv_5=null;
        EObject this_ArrayRule_0 = null;

        EObject this_CallRule_1 = null;

        EObject this_LiteralRule_2 = null;

        EObject this_ExpressionRule_4 = null;

        EObject this_PathExpressionRule_6 = null;

        EObject this_ReferenceRule_7 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1575:2: ( (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule ) )
            // InternalDataDescriptionLanguage.g:1576:2: (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule )
            {
            // InternalDataDescriptionLanguage.g:1576:2: (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule )
            int alt32=6;
            alt32 = dfa32.predict(input);
            switch (alt32) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1577:3: this_ArrayRule_0= ruleArrayRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getArrayRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_ArrayRule_0=ruleArrayRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_ArrayRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1589:3: this_CallRule_1= ruleCallRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getCallRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_CallRule_1=ruleCallRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_CallRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:1601:3: this_LiteralRule_2= ruleLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getLiteralRuleParserRuleCall_2());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_LiteralRule_2=ruleLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_LiteralRule_2;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 4 :
                    // InternalDataDescriptionLanguage.g:1613:3: (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' )
                    {
                    // InternalDataDescriptionLanguage.g:1613:3: (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' )
                    // InternalDataDescriptionLanguage.g:1614:4: otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')'
                    {
                    otherlv_3=(Token)match(input,31,FOLLOW_22); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_3, grammarAccess.getPrimaryExpressionRuleAccess().getLeftParenthesisKeyword_3_0());
                      			
                    }
                    if ( state.backtracking==0 ) {

                      				/* */
                      			
                    }
                    if ( state.backtracking==0 ) {

                      				newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getExpressionRuleParserRuleCall_3_1());
                      			
                    }
                    pushFollow(FOLLOW_30);
                    this_ExpressionRule_4=ruleExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = this_ExpressionRule_4;
                      				afterParserOrEnumRuleCall();
                      			
                    }
                    otherlv_5=(Token)match(input,32,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_5, grammarAccess.getPrimaryExpressionRuleAccess().getRightParenthesisKeyword_3_2());
                      			
                    }

                    }


                    }
                    break;
                case 5 :
                    // InternalDataDescriptionLanguage.g:1635:3: this_PathExpressionRule_6= rulePathExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getPathExpressionRuleParserRuleCall_4());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_PathExpressionRule_6=rulePathExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_PathExpressionRule_6;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 6 :
                    // InternalDataDescriptionLanguage.g:1647:3: this_ReferenceRule_7= ruleReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getReferenceRuleParserRuleCall_5());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_ReferenceRule_7=ruleReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_ReferenceRule_7;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "rulePrimaryExpressionRule"


    // $ANTLR start "entryRuleArrayRule"
    // InternalDataDescriptionLanguage.g:1662:1: entryRuleArrayRule returns [EObject current=null] : iv_ruleArrayRule= ruleArrayRule EOF ;
    public final EObject entryRuleArrayRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleArrayRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1662:50: (iv_ruleArrayRule= ruleArrayRule EOF )
            // InternalDataDescriptionLanguage.g:1663:2: iv_ruleArrayRule= ruleArrayRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getArrayRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleArrayRule=ruleArrayRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleArrayRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleArrayRule"


    // $ANTLR start "ruleArrayRule"
    // InternalDataDescriptionLanguage.g:1669:1: ruleArrayRule returns [EObject current=null] : ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' ) ;
    public final EObject ruleArrayRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_5=null;
        EObject lv_values_2_0 = null;

        EObject lv_values_4_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1675:2: ( ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' ) )
            // InternalDataDescriptionLanguage.g:1676:2: ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' )
            {
            // InternalDataDescriptionLanguage.g:1676:2: ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' )
            // InternalDataDescriptionLanguage.g:1677:3: () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']'
            {
            // InternalDataDescriptionLanguage.g:1677:3: ()
            // InternalDataDescriptionLanguage.g:1678:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getArrayRuleAccess().getArrayExpressionAction_0(),
              					current);
              			
            }

            }

            otherlv_1=(Token)match(input,33,FOLLOW_31); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getArrayRuleAccess().getLeftSquareBracketKeyword_1());
              		
            }
            // InternalDataDescriptionLanguage.g:1691:3: ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )?
            int alt34=2;
            int LA34_0 = input.LA(1);

            if ( ((LA34_0>=RULE_STRING && LA34_0<=RULE_QUOTED_ID)||LA34_0==19||LA34_0==25||LA34_0==29||LA34_0==31||LA34_0==33||(LA34_0>=36 && LA34_0<=37)||(LA34_0>=42 && LA34_0<=43)||(LA34_0>=62 && LA34_0<=63)) ) {
                alt34=1;
            }
            switch (alt34) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1692:4: ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )*
                    {
                    // InternalDataDescriptionLanguage.g:1692:4: ( (lv_values_2_0= ruleExpressionRule ) )
                    // InternalDataDescriptionLanguage.g:1693:5: (lv_values_2_0= ruleExpressionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1693:5: (lv_values_2_0= ruleExpressionRule )
                    // InternalDataDescriptionLanguage.g:1694:6: lv_values_2_0= ruleExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getArrayRuleAccess().getValuesExpressionRuleParserRuleCall_2_0_0());
                      					
                    }
                    pushFollow(FOLLOW_32);
                    lv_values_2_0=ruleExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getArrayRuleRule());
                      						}
                      						add(
                      							current,
                      							"values",
                      							lv_values_2_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }

                    // InternalDataDescriptionLanguage.g:1711:4: (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )*
                    loop33:
                    do {
                        int alt33=2;
                        int LA33_0 = input.LA(1);

                        if ( (LA33_0==34) ) {
                            alt33=1;
                        }


                        switch (alt33) {
                    	case 1 :
                    	    // InternalDataDescriptionLanguage.g:1712:5: otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) )
                    	    {
                    	    otherlv_3=(Token)match(input,34,FOLLOW_22); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_3, grammarAccess.getArrayRuleAccess().getCommaKeyword_2_1_0());
                    	      				
                    	    }
                    	    // InternalDataDescriptionLanguage.g:1716:5: ( (lv_values_4_0= ruleExpressionRule ) )
                    	    // InternalDataDescriptionLanguage.g:1717:6: (lv_values_4_0= ruleExpressionRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:1717:6: (lv_values_4_0= ruleExpressionRule )
                    	    // InternalDataDescriptionLanguage.g:1718:7: lv_values_4_0= ruleExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getArrayRuleAccess().getValuesExpressionRuleParserRuleCall_2_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_32);
                    	    lv_values_4_0=ruleExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getArrayRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"values",
                    	      								lv_values_4_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    break loop33;
                        }
                    } while (true);


                    }
                    break;

            }

            otherlv_5=(Token)match(input,35,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_5, grammarAccess.getArrayRuleAccess().getRightSquareBracketKeyword_3());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleArrayRule"


    // $ANTLR start "entryRulePathExpressionRule"
    // InternalDataDescriptionLanguage.g:1745:1: entryRulePathExpressionRule returns [EObject current=null] : iv_rulePathExpressionRule= rulePathExpressionRule EOF ;
    public final EObject entryRulePathExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePathExpressionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1745:59: (iv_rulePathExpressionRule= rulePathExpressionRule EOF )
            // InternalDataDescriptionLanguage.g:1746:2: iv_rulePathExpressionRule= rulePathExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getPathExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_rulePathExpressionRule=rulePathExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_rulePathExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRulePathExpressionRule"


    // $ANTLR start "rulePathExpressionRule"
    // InternalDataDescriptionLanguage.g:1752:1: rulePathExpressionRule returns [EObject current=null] : (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) ) ;
    public final EObject rulePathExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token lv_path_1_0=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1758:2: ( (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) ) )
            // InternalDataDescriptionLanguage.g:1759:2: (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) )
            {
            // InternalDataDescriptionLanguage.g:1759:2: (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) )
            // InternalDataDescriptionLanguage.g:1760:3: otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) )
            {
            otherlv_0=(Token)match(input,36,FOLLOW_33); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getPathExpressionRuleAccess().getPathKeyword_0());
              		
            }
            // InternalDataDescriptionLanguage.g:1764:3: ( (lv_path_1_0= RULE_STRING ) )
            // InternalDataDescriptionLanguage.g:1765:4: (lv_path_1_0= RULE_STRING )
            {
            // InternalDataDescriptionLanguage.g:1765:4: (lv_path_1_0= RULE_STRING )
            // InternalDataDescriptionLanguage.g:1766:5: lv_path_1_0= RULE_STRING
            {
            lv_path_1_0=(Token)match(input,RULE_STRING,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					newLeafNode(lv_path_1_0, grammarAccess.getPathExpressionRuleAccess().getPathSTRINGTerminalRuleCall_1_0());
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getPathExpressionRuleRule());
              					}
              					setWithLastConsumed(
              						current,
              						"path",
              						lv_path_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.STRING");
              				
            }

            }


            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "rulePathExpressionRule"


    // $ANTLR start "entryRuleCallRule"
    // InternalDataDescriptionLanguage.g:1786:1: entryRuleCallRule returns [EObject current=null] : iv_ruleCallRule= ruleCallRule EOF ;
    public final EObject entryRuleCallRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleCallRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1786:49: (iv_ruleCallRule= ruleCallRule EOF )
            // InternalDataDescriptionLanguage.g:1787:2: iv_ruleCallRule= ruleCallRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getCallRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleCallRule=ruleCallRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleCallRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleCallRule"


    // $ANTLR start "ruleCallRule"
    // InternalDataDescriptionLanguage.g:1793:1: ruleCallRule returns [EObject current=null] : ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' ) ;
    public final EObject ruleCallRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_5=null;
        EObject lv_parameters_2_0 = null;

        EObject lv_parameters_4_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1799:2: ( ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' ) )
            // InternalDataDescriptionLanguage.g:1800:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' )
            {
            // InternalDataDescriptionLanguage.g:1800:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' )
            // InternalDataDescriptionLanguage.g:1801:3: ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')'
            {
            // InternalDataDescriptionLanguage.g:1801:3: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:1802:4: ( ruleQualifiedName )
            {
            // InternalDataDescriptionLanguage.g:1802:4: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:1803:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getCallRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getCallRuleAccess().getFunctionFunctionDefinitionCrossReference_0_0());
              				
            }
            pushFollow(FOLLOW_34);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_1=(Token)match(input,31,FOLLOW_35); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getCallRuleAccess().getLeftParenthesisKeyword_1());
              		
            }
            // InternalDataDescriptionLanguage.g:1824:3: ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )?
            int alt36=2;
            int LA36_0 = input.LA(1);

            if ( ((LA36_0>=RULE_STRING && LA36_0<=RULE_QUOTED_ID)||LA36_0==19||LA36_0==25||LA36_0==29||LA36_0==31||LA36_0==33||(LA36_0>=36 && LA36_0<=37)||(LA36_0>=42 && LA36_0<=43)||(LA36_0>=62 && LA36_0<=63)) ) {
                alt36=1;
            }
            switch (alt36) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1825:4: ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )*
                    {
                    // InternalDataDescriptionLanguage.g:1825:4: ( (lv_parameters_2_0= ruleExpressionRule ) )
                    // InternalDataDescriptionLanguage.g:1826:5: (lv_parameters_2_0= ruleExpressionRule )
                    {
                    // InternalDataDescriptionLanguage.g:1826:5: (lv_parameters_2_0= ruleExpressionRule )
                    // InternalDataDescriptionLanguage.g:1827:6: lv_parameters_2_0= ruleExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getCallRuleAccess().getParametersExpressionRuleParserRuleCall_2_0_0());
                      					
                    }
                    pushFollow(FOLLOW_36);
                    lv_parameters_2_0=ruleExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getCallRuleRule());
                      						}
                      						add(
                      							current,
                      							"parameters",
                      							lv_parameters_2_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }

                    // InternalDataDescriptionLanguage.g:1844:4: (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )*
                    loop35:
                    do {
                        int alt35=2;
                        int LA35_0 = input.LA(1);

                        if ( (LA35_0==34) ) {
                            alt35=1;
                        }


                        switch (alt35) {
                    	case 1 :
                    	    // InternalDataDescriptionLanguage.g:1845:5: otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) )
                    	    {
                    	    otherlv_3=(Token)match(input,34,FOLLOW_22); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_3, grammarAccess.getCallRuleAccess().getCommaKeyword_2_1_0());
                    	      				
                    	    }
                    	    // InternalDataDescriptionLanguage.g:1849:5: ( (lv_parameters_4_0= ruleExpressionRule ) )
                    	    // InternalDataDescriptionLanguage.g:1850:6: (lv_parameters_4_0= ruleExpressionRule )
                    	    {
                    	    // InternalDataDescriptionLanguage.g:1850:6: (lv_parameters_4_0= ruleExpressionRule )
                    	    // InternalDataDescriptionLanguage.g:1851:7: lv_parameters_4_0= ruleExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getCallRuleAccess().getParametersExpressionRuleParserRuleCall_2_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_36);
                    	    lv_parameters_4_0=ruleExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getCallRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"parameters",
                    	      								lv_parameters_4_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    break loop35;
                        }
                    } while (true);


                    }
                    break;

            }

            otherlv_5=(Token)match(input,32,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_5, grammarAccess.getCallRuleAccess().getRightParenthesisKeyword_3());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleCallRule"


    // $ANTLR start "entryRuleReferenceRule"
    // InternalDataDescriptionLanguage.g:1878:1: entryRuleReferenceRule returns [EObject current=null] : iv_ruleReferenceRule= ruleReferenceRule EOF ;
    public final EObject entryRuleReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleReferenceRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1878:54: (iv_ruleReferenceRule= ruleReferenceRule EOF )
            // InternalDataDescriptionLanguage.g:1879:2: iv_ruleReferenceRule= ruleReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleReferenceRule=ruleReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleReferenceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleReferenceRule"


    // $ANTLR start "ruleReferenceRule"
    // InternalDataDescriptionLanguage.g:1885:1: ruleReferenceRule returns [EObject current=null] : (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule ) ;
    public final EObject ruleReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject this_ValueDefinitionReferenceRule_0 = null;

        EObject this_TypeDefinitionReferenceRule_1 = null;

        EObject this_AttributeReferenceRule_2 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1891:2: ( (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule ) )
            // InternalDataDescriptionLanguage.g:1892:2: (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule )
            {
            // InternalDataDescriptionLanguage.g:1892:2: (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule )
            int alt37=3;
            switch ( input.LA(1) ) {
            case RULE_ID:
            case RULE_QUOTED_ID:
                {
                alt37=1;
                }
                break;
            case 19:
            case 25:
                {
                alt37=2;
                }
                break;
            case 37:
                {
                alt37=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 37, 0, input);

                throw nvae;
            }

            switch (alt37) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:1893:3: this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getReferenceRuleAccess().getValueDefinitionReferenceRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_ValueDefinitionReferenceRule_0=ruleValueDefinitionReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_ValueDefinitionReferenceRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:1905:3: this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getReferenceRuleAccess().getTypeDefinitionReferenceRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_TypeDefinitionReferenceRule_1=ruleTypeDefinitionReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_TypeDefinitionReferenceRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:1917:3: this_AttributeReferenceRule_2= ruleAttributeReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getReferenceRuleAccess().getAttributeReferenceRuleParserRuleCall_2());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_AttributeReferenceRule_2=ruleAttributeReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_AttributeReferenceRule_2;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleReferenceRule"


    // $ANTLR start "entryRuleAttributeReferenceRule"
    // InternalDataDescriptionLanguage.g:1932:1: entryRuleAttributeReferenceRule returns [EObject current=null] : iv_ruleAttributeReferenceRule= ruleAttributeReferenceRule EOF ;
    public final EObject entryRuleAttributeReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAttributeReferenceRule = null;


        try {
            // InternalDataDescriptionLanguage.g:1932:63: (iv_ruleAttributeReferenceRule= ruleAttributeReferenceRule EOF )
            // InternalDataDescriptionLanguage.g:1933:2: iv_ruleAttributeReferenceRule= ruleAttributeReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getAttributeReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleAttributeReferenceRule=ruleAttributeReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleAttributeReferenceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleAttributeReferenceRule"


    // $ANTLR start "ruleAttributeReferenceRule"
    // InternalDataDescriptionLanguage.g:1939:1: ruleAttributeReferenceRule returns [EObject current=null] : (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* ) ;
    public final EObject ruleAttributeReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_1=null;
        Token otherlv_4=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:1945:2: ( (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* ) )
            // InternalDataDescriptionLanguage.g:1946:2: (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* )
            {
            // InternalDataDescriptionLanguage.g:1946:2: (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* )
            // InternalDataDescriptionLanguage.g:1947:3: otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )*
            {
            otherlv_0=(Token)match(input,37,FOLLOW_37); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getAttributeReferenceRuleAccess().getSelfKeyword_0());
              		
            }
            otherlv_1=(Token)match(input,38,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getAttributeReferenceRuleAccess().getFullStopKeyword_1());
              		
            }
            // InternalDataDescriptionLanguage.g:1955:3: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:1956:4: ( ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:1956:4: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:1957:5: ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getAttributeReferenceRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAttributeDefinitionCrossReference_2_0());
              				
            }
            pushFollow(FOLLOW_38);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalDataDescriptionLanguage.g:1974:3: ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )*
            loop38:
            do {
                int alt38=2;
                int LA38_0 = input.LA(1);

                if ( (LA38_0==38) ) {
                    alt38=1;
                }


                switch (alt38) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:1975:4: () otherlv_4= '.' ( ( ruleStringOrId ) )
            	    {
            	    // InternalDataDescriptionLanguage.g:1975:4: ()
            	    // InternalDataDescriptionLanguage.g:1976:5: 
            	    {
            	    if ( state.backtracking==0 ) {

            	      					/* */
            	      				
            	    }
            	    if ( state.backtracking==0 ) {

            	      					current = forceCreateModelElementAndSet(
            	      						grammarAccess.getAttributeReferenceRuleAccess().getAttributeReferenceTargetAction_3_0(),
            	      						current);
            	      				
            	    }

            	    }

            	    otherlv_4=(Token)match(input,38,FOLLOW_4); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				newLeafNode(otherlv_4, grammarAccess.getAttributeReferenceRuleAccess().getFullStopKeyword_3_1());
            	      			
            	    }
            	    // InternalDataDescriptionLanguage.g:1989:4: ( ( ruleStringOrId ) )
            	    // InternalDataDescriptionLanguage.g:1990:5: ( ruleStringOrId )
            	    {
            	    // InternalDataDescriptionLanguage.g:1990:5: ( ruleStringOrId )
            	    // InternalDataDescriptionLanguage.g:1991:6: ruleStringOrId
            	    {
            	    if ( state.backtracking==0 ) {

            	      						/* */
            	      					
            	    }
            	    if ( state.backtracking==0 ) {

            	      						if (current==null) {
            	      							current = createModelElement(grammarAccess.getAttributeReferenceRuleRule());
            	      						}
            	      					
            	    }
            	    if ( state.backtracking==0 ) {

            	      						newCompositeNode(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAttributeDefinitionCrossReference_3_2_0());
            	      					
            	    }
            	    pushFollow(FOLLOW_38);
            	    ruleStringOrId();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      						afterParserOrEnumRuleCall();
            	      					
            	    }

            	    }


            	    }


            	    }
            	    break;

            	default :
            	    break loop38;
                }
            } while (true);


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleAttributeReferenceRule"


    // $ANTLR start "entryRuleValueDefinitionReferenceRule"
    // InternalDataDescriptionLanguage.g:2013:1: entryRuleValueDefinitionReferenceRule returns [EObject current=null] : iv_ruleValueDefinitionReferenceRule= ruleValueDefinitionReferenceRule EOF ;
    public final EObject entryRuleValueDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleValueDefinitionReferenceRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2013:69: (iv_ruleValueDefinitionReferenceRule= ruleValueDefinitionReferenceRule EOF )
            // InternalDataDescriptionLanguage.g:2014:2: iv_ruleValueDefinitionReferenceRule= ruleValueDefinitionReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getValueDefinitionReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleValueDefinitionReferenceRule=ruleValueDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleValueDefinitionReferenceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleValueDefinitionReferenceRule"


    // $ANTLR start "ruleValueDefinitionReferenceRule"
    // InternalDataDescriptionLanguage.g:2020:1: ruleValueDefinitionReferenceRule returns [EObject current=null] : ( ( ruleQualifiedName ) ) ;
    public final EObject ruleValueDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2026:2: ( ( ( ruleQualifiedName ) ) )
            // InternalDataDescriptionLanguage.g:2027:2: ( ( ruleQualifiedName ) )
            {
            // InternalDataDescriptionLanguage.g:2027:2: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:2028:3: ( ruleQualifiedName )
            {
            // InternalDataDescriptionLanguage.g:2028:3: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:2029:4: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				if (current==null) {
              					current = createModelElement(grammarAccess.getValueDefinitionReferenceRuleRule());
              				}
              			
            }
            if ( state.backtracking==0 ) {

              				newCompositeNode(grammarAccess.getValueDefinitionReferenceRuleAccess().getDefinitionValueDefinitionCrossReference_0());
              			
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              				afterParserOrEnumRuleCall();
              			
            }

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleValueDefinitionReferenceRule"


    // $ANTLR start "entryRuleTypeDefinitionReferenceRule"
    // InternalDataDescriptionLanguage.g:2049:1: entryRuleTypeDefinitionReferenceRule returns [EObject current=null] : iv_ruleTypeDefinitionReferenceRule= ruleTypeDefinitionReferenceRule EOF ;
    public final EObject entryRuleTypeDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleTypeDefinitionReferenceRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2049:68: (iv_ruleTypeDefinitionReferenceRule= ruleTypeDefinitionReferenceRule EOF )
            // InternalDataDescriptionLanguage.g:2050:2: iv_ruleTypeDefinitionReferenceRule= ruleTypeDefinitionReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getTypeDefinitionReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleTypeDefinitionReferenceRule=ruleTypeDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleTypeDefinitionReferenceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleTypeDefinitionReferenceRule"


    // $ANTLR start "ruleTypeDefinitionReferenceRule"
    // InternalDataDescriptionLanguage.g:2056:1: ruleTypeDefinitionReferenceRule returns [EObject current=null] : (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule ) ;
    public final EObject ruleTypeDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject this_BaseDataReferenceRule_0 = null;

        EObject this_StructuredDataDescriptionReferenceRule_1 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2062:2: ( (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule ) )
            // InternalDataDescriptionLanguage.g:2063:2: (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule )
            {
            // InternalDataDescriptionLanguage.g:2063:2: (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule )
            int alt39=2;
            int LA39_0 = input.LA(1);

            if ( (LA39_0==19) ) {
                alt39=1;
            }
            else if ( (LA39_0==25) ) {
                alt39=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 39, 0, input);

                throw nvae;
            }
            switch (alt39) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:2064:3: this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getTypeDefinitionReferenceRuleAccess().getBaseDataReferenceRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_BaseDataReferenceRule_0=ruleBaseDataReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_BaseDataReferenceRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:2076:3: this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getTypeDefinitionReferenceRuleAccess().getStructuredDataDescriptionReferenceRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_StructuredDataDescriptionReferenceRule_1=ruleStructuredDataDescriptionReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_StructuredDataDescriptionReferenceRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleTypeDefinitionReferenceRule"


    // $ANTLR start "entryRuleBaseDataReferenceRule"
    // InternalDataDescriptionLanguage.g:2091:1: entryRuleBaseDataReferenceRule returns [EObject current=null] : iv_ruleBaseDataReferenceRule= ruleBaseDataReferenceRule EOF ;
    public final EObject entryRuleBaseDataReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleBaseDataReferenceRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2091:62: (iv_ruleBaseDataReferenceRule= ruleBaseDataReferenceRule EOF )
            // InternalDataDescriptionLanguage.g:2092:2: iv_ruleBaseDataReferenceRule= ruleBaseDataReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getBaseDataReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleBaseDataReferenceRule=ruleBaseDataReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleBaseDataReferenceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleBaseDataReferenceRule"


    // $ANTLR start "ruleBaseDataReferenceRule"
    // InternalDataDescriptionLanguage.g:2098:1: ruleBaseDataReferenceRule returns [EObject current=null] : (otherlv_0= 'data' ( ( ruleQualifiedName ) ) ) ;
    public final EObject ruleBaseDataReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2104:2: ( (otherlv_0= 'data' ( ( ruleQualifiedName ) ) ) )
            // InternalDataDescriptionLanguage.g:2105:2: (otherlv_0= 'data' ( ( ruleQualifiedName ) ) )
            {
            // InternalDataDescriptionLanguage.g:2105:2: (otherlv_0= 'data' ( ( ruleQualifiedName ) ) )
            // InternalDataDescriptionLanguage.g:2106:3: otherlv_0= 'data' ( ( ruleQualifiedName ) )
            {
            otherlv_0=(Token)match(input,19,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getBaseDataReferenceRuleAccess().getDataKeyword_0());
              		
            }
            // InternalDataDescriptionLanguage.g:2110:3: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:2111:4: ( ruleQualifiedName )
            {
            // InternalDataDescriptionLanguage.g:2111:4: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:2112:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getBaseDataReferenceRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getBaseDataReferenceRuleAccess().getDefinitionBaseDataDescriptionCrossReference_1_0());
              				
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleBaseDataReferenceRule"


    // $ANTLR start "entryRuleStructuredDataDescriptionReferenceRule"
    // InternalDataDescriptionLanguage.g:2133:1: entryRuleStructuredDataDescriptionReferenceRule returns [EObject current=null] : iv_ruleStructuredDataDescriptionReferenceRule= ruleStructuredDataDescriptionReferenceRule EOF ;
    public final EObject entryRuleStructuredDataDescriptionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleStructuredDataDescriptionReferenceRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2133:79: (iv_ruleStructuredDataDescriptionReferenceRule= ruleStructuredDataDescriptionReferenceRule EOF )
            // InternalDataDescriptionLanguage.g:2134:2: iv_ruleStructuredDataDescriptionReferenceRule= ruleStructuredDataDescriptionReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getStructuredDataDescriptionReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleStructuredDataDescriptionReferenceRule=ruleStructuredDataDescriptionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleStructuredDataDescriptionReferenceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleStructuredDataDescriptionReferenceRule"


    // $ANTLR start "ruleStructuredDataDescriptionReferenceRule"
    // InternalDataDescriptionLanguage.g:2140:1: ruleStructuredDataDescriptionReferenceRule returns [EObject current=null] : (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) ) ;
    public final EObject ruleStructuredDataDescriptionReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2146:2: ( (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) ) )
            // InternalDataDescriptionLanguage.g:2147:2: (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) )
            {
            // InternalDataDescriptionLanguage.g:2147:2: (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) )
            // InternalDataDescriptionLanguage.g:2148:3: otherlv_0= 'instance' ( ( ruleQualifiedName ) )
            {
            otherlv_0=(Token)match(input,25,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getInstanceKeyword_0());
              		
            }
            // InternalDataDescriptionLanguage.g:2152:3: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:2153:4: ( ruleQualifiedName )
            {
            // InternalDataDescriptionLanguage.g:2153:4: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:2154:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getStructuredDataDescriptionReferenceRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getDefinitionStructuredDataDescriptionCrossReference_1_0());
              				
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleStructuredDataDescriptionReferenceRule"


    // $ANTLR start "entryRuleLiteralRule"
    // InternalDataDescriptionLanguage.g:2175:1: entryRuleLiteralRule returns [EObject current=null] : iv_ruleLiteralRule= ruleLiteralRule EOF ;
    public final EObject entryRuleLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleLiteralRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2175:52: (iv_ruleLiteralRule= ruleLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:2176:2: iv_ruleLiteralRule= ruleLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleLiteralRule=ruleLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleLiteralRule"


    // $ANTLR start "ruleLiteralRule"
    // InternalDataDescriptionLanguage.g:2182:1: ruleLiteralRule returns [EObject current=null] : (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule ) ;
    public final EObject ruleLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject this_NumberLiteralRule_0 = null;

        EObject this_StringLiteralRule_1 = null;

        EObject this_BooleanLiteralRule_2 = null;

        EObject this_InstanceLiteralRule_3 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2188:2: ( (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule ) )
            // InternalDataDescriptionLanguage.g:2189:2: (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule )
            {
            // InternalDataDescriptionLanguage.g:2189:2: (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule )
            int alt40=4;
            switch ( input.LA(1) ) {
            case RULE_DOUBLE:
            case RULE_INT:
                {
                alt40=1;
                }
                break;
            case RULE_STRING:
                {
                alt40=2;
                }
                break;
            case 42:
            case 43:
                {
                alt40=3;
                }
                break;
            case RULE_ID:
            case RULE_QUOTED_ID:
                {
                alt40=4;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 40, 0, input);

                throw nvae;
            }

            switch (alt40) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:2190:3: this_NumberLiteralRule_0= ruleNumberLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getLiteralRuleAccess().getNumberLiteralRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_NumberLiteralRule_0=ruleNumberLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_NumberLiteralRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:2202:3: this_StringLiteralRule_1= ruleStringLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getLiteralRuleAccess().getStringLiteralRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_StringLiteralRule_1=ruleStringLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_StringLiteralRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:2214:3: this_BooleanLiteralRule_2= ruleBooleanLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getLiteralRuleAccess().getBooleanLiteralRuleParserRuleCall_2());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_BooleanLiteralRule_2=ruleBooleanLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_BooleanLiteralRule_2;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 4 :
                    // InternalDataDescriptionLanguage.g:2226:3: this_InstanceLiteralRule_3= ruleInstanceLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getLiteralRuleAccess().getInstanceLiteralRuleParserRuleCall_3());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_InstanceLiteralRule_3=ruleInstanceLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_InstanceLiteralRule_3;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleLiteralRule"


    // $ANTLR start "entryRuleInstanceLiteralRule"
    // InternalDataDescriptionLanguage.g:2241:1: entryRuleInstanceLiteralRule returns [EObject current=null] : iv_ruleInstanceLiteralRule= ruleInstanceLiteralRule EOF ;
    public final EObject entryRuleInstanceLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleInstanceLiteralRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2241:60: (iv_ruleInstanceLiteralRule= ruleInstanceLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:2242:2: iv_ruleInstanceLiteralRule= ruleInstanceLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getInstanceLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleInstanceLiteralRule=ruleInstanceLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleInstanceLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleInstanceLiteralRule"


    // $ANTLR start "ruleInstanceLiteralRule"
    // InternalDataDescriptionLanguage.g:2248:1: ruleInstanceLiteralRule returns [EObject current=null] : ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' ) ;
    public final EObject ruleInstanceLiteralRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        EObject lv_attributes_2_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2254:2: ( ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' ) )
            // InternalDataDescriptionLanguage.g:2255:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' )
            {
            // InternalDataDescriptionLanguage.g:2255:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' )
            // InternalDataDescriptionLanguage.g:2256:3: ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}'
            {
            // InternalDataDescriptionLanguage.g:2256:3: ( ( ruleQualifiedName ) )
            // InternalDataDescriptionLanguage.g:2257:4: ( ruleQualifiedName )
            {
            // InternalDataDescriptionLanguage.g:2257:4: ( ruleQualifiedName )
            // InternalDataDescriptionLanguage.g:2258:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getInstanceLiteralRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getInstanceLiteralRuleAccess().getDefinitionClassDefinitionCrossReference_0_0());
              				
            }
            pushFollow(FOLLOW_5);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_1=(Token)match(input,16,FOLLOW_10); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getInstanceLiteralRuleAccess().getLeftCurlyBracketKeyword_1());
              		
            }
            // InternalDataDescriptionLanguage.g:2279:3: ( (lv_attributes_2_0= ruleAttributeRule ) )*
            loop41:
            do {
                int alt41=2;
                int LA41_0 = input.LA(1);

                if ( ((LA41_0>=RULE_ID && LA41_0<=RULE_QUOTED_ID)) ) {
                    alt41=1;
                }


                switch (alt41) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:2280:4: (lv_attributes_2_0= ruleAttributeRule )
            	    {
            	    // InternalDataDescriptionLanguage.g:2280:4: (lv_attributes_2_0= ruleAttributeRule )
            	    // InternalDataDescriptionLanguage.g:2281:5: lv_attributes_2_0= ruleAttributeRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getInstanceLiteralRuleAccess().getAttributesAttributeRuleParserRuleCall_2_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_10);
            	    lv_attributes_2_0=ruleAttributeRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getInstanceLiteralRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"attributes",
            	      						lv_attributes_2_0,
            	      						"de.evoal.languages.base.dsl.BaseLanguage.AttributeRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop41;
                }
            } while (true);

            otherlv_3=(Token)match(input,22,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getInstanceLiteralRuleAccess().getRightCurlyBracketKeyword_3());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleInstanceLiteralRule"


    // $ANTLR start "entryRuleAttributeRule"
    // InternalDataDescriptionLanguage.g:2306:1: entryRuleAttributeRule returns [EObject current=null] : iv_ruleAttributeRule= ruleAttributeRule EOF ;
    public final EObject entryRuleAttributeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAttributeRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2306:54: (iv_ruleAttributeRule= ruleAttributeRule EOF )
            // InternalDataDescriptionLanguage.g:2307:2: iv_ruleAttributeRule= ruleAttributeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getAttributeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleAttributeRule=ruleAttributeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleAttributeRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleAttributeRule"


    // $ANTLR start "ruleAttributeRule"
    // InternalDataDescriptionLanguage.g:2313:1: ruleAttributeRule returns [EObject current=null] : ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' ) ;
    public final EObject ruleAttributeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        EObject lv_value_2_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2319:2: ( ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' ) )
            // InternalDataDescriptionLanguage.g:2320:2: ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' )
            {
            // InternalDataDescriptionLanguage.g:2320:2: ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' )
            // InternalDataDescriptionLanguage.g:2321:3: ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';'
            {
            // InternalDataDescriptionLanguage.g:2321:3: ( ( ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:2322:4: ( ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:2322:4: ( ruleStringOrId )
            // InternalDataDescriptionLanguage.g:2323:5: ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getAttributeRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAttributeRuleAccess().getDefinitionAttributeDefinitionCrossReference_0_0());
              				
            }
            pushFollow(FOLLOW_39);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_1=(Token)match(input,39,FOLLOW_22); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getAttributeRuleAccess().getColonEqualsSignKeyword_1());
              		
            }
            // InternalDataDescriptionLanguage.g:2344:3: ( (lv_value_2_0= ruleExpressionRule ) )
            // InternalDataDescriptionLanguage.g:2345:4: (lv_value_2_0= ruleExpressionRule )
            {
            // InternalDataDescriptionLanguage.g:2345:4: (lv_value_2_0= ruleExpressionRule )
            // InternalDataDescriptionLanguage.g:2346:5: lv_value_2_0= ruleExpressionRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAttributeRuleAccess().getValueExpressionRuleParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_11);
            lv_value_2_0=ruleExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getAttributeRuleRule());
              					}
              					set(
              						current,
              						"value",
              						lv_value_2_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_3=(Token)match(input,21,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getAttributeRuleAccess().getSemicolonKeyword_3());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleAttributeRule"


    // $ANTLR start "entryRuleNumberLiteralRule"
    // InternalDataDescriptionLanguage.g:2371:1: entryRuleNumberLiteralRule returns [EObject current=null] : iv_ruleNumberLiteralRule= ruleNumberLiteralRule EOF ;
    public final EObject entryRuleNumberLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleNumberLiteralRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2371:58: (iv_ruleNumberLiteralRule= ruleNumberLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:2372:2: iv_ruleNumberLiteralRule= ruleNumberLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getNumberLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleNumberLiteralRule=ruleNumberLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleNumberLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleNumberLiteralRule"


    // $ANTLR start "ruleNumberLiteralRule"
    // InternalDataDescriptionLanguage.g:2378:1: ruleNumberLiteralRule returns [EObject current=null] : (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule ) ;
    public final EObject ruleNumberLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject this_RealLiteralRule_0 = null;

        EObject this_IntegerLiteralRule_1 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2384:2: ( (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule ) )
            // InternalDataDescriptionLanguage.g:2385:2: (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule )
            {
            // InternalDataDescriptionLanguage.g:2385:2: (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule )
            int alt42=2;
            int LA42_0 = input.LA(1);

            if ( (LA42_0==RULE_DOUBLE) ) {
                alt42=1;
            }
            else if ( (LA42_0==RULE_INT) ) {
                alt42=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 42, 0, input);

                throw nvae;
            }
            switch (alt42) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:2386:3: this_RealLiteralRule_0= ruleRealLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getNumberLiteralRuleAccess().getRealLiteralRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_RealLiteralRule_0=ruleRealLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_RealLiteralRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:2398:3: this_IntegerLiteralRule_1= ruleIntegerLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getNumberLiteralRuleAccess().getIntegerLiteralRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_IntegerLiteralRule_1=ruleIntegerLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_IntegerLiteralRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleNumberLiteralRule"


    // $ANTLR start "entryRuleRealLiteralRule"
    // InternalDataDescriptionLanguage.g:2413:1: entryRuleRealLiteralRule returns [EObject current=null] : iv_ruleRealLiteralRule= ruleRealLiteralRule EOF ;
    public final EObject entryRuleRealLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleRealLiteralRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2413:56: (iv_ruleRealLiteralRule= ruleRealLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:2414:2: iv_ruleRealLiteralRule= ruleRealLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getRealLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleRealLiteralRule=ruleRealLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleRealLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleRealLiteralRule"


    // $ANTLR start "ruleRealLiteralRule"
    // InternalDataDescriptionLanguage.g:2420:1: ruleRealLiteralRule returns [EObject current=null] : ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) ;
    public final EObject ruleRealLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_0_0=null;
        AntlrDatatypeRuleToken lv_prefix_1_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2426:2: ( ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) )
            // InternalDataDescriptionLanguage.g:2427:2: ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            {
            // InternalDataDescriptionLanguage.g:2427:2: ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            // InternalDataDescriptionLanguage.g:2428:3: ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            {
            // InternalDataDescriptionLanguage.g:2428:3: ( (lv_literal_0_0= RULE_DOUBLE ) )
            // InternalDataDescriptionLanguage.g:2429:4: (lv_literal_0_0= RULE_DOUBLE )
            {
            // InternalDataDescriptionLanguage.g:2429:4: (lv_literal_0_0= RULE_DOUBLE )
            // InternalDataDescriptionLanguage.g:2430:5: lv_literal_0_0= RULE_DOUBLE
            {
            lv_literal_0_0=(Token)match(input,RULE_DOUBLE,FOLLOW_40); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					newLeafNode(lv_literal_0_0, grammarAccess.getRealLiteralRuleAccess().getLiteralDOUBLETerminalRuleCall_0_0());
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getRealLiteralRuleRule());
              					}
              					setWithLastConsumed(
              						current,
              						"literal",
              						lv_literal_0_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.DOUBLE");
              				
            }

            }


            }

            // InternalDataDescriptionLanguage.g:2446:3: ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            int alt43=2;
            int LA43_0 = input.LA(1);

            if ( (LA43_0==RULE_ID||(LA43_0>=40 && LA43_0<=41)) ) {
                alt43=1;
            }
            switch (alt43) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:2447:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    {
                    // InternalDataDescriptionLanguage.g:2447:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    // InternalDataDescriptionLanguage.g:2448:5: lv_prefix_1_0= ruleSiPrefixRule
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getRealLiteralRuleAccess().getPrefixSiPrefixRuleParserRuleCall_1_0());
                      				
                    }
                    pushFollow(FOLLOW_2);
                    lv_prefix_1_0=ruleSiPrefixRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getRealLiteralRuleRule());
                      					}
                      					set(
                      						current,
                      						"prefix",
                      						lv_prefix_1_0,
                      						"de.evoal.languages.base.dsl.BaseLanguage.SiPrefixRule");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleRealLiteralRule"


    // $ANTLR start "entryRuleIntegerLiteralRule"
    // InternalDataDescriptionLanguage.g:2469:1: entryRuleIntegerLiteralRule returns [EObject current=null] : iv_ruleIntegerLiteralRule= ruleIntegerLiteralRule EOF ;
    public final EObject entryRuleIntegerLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleIntegerLiteralRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2469:59: (iv_ruleIntegerLiteralRule= ruleIntegerLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:2470:2: iv_ruleIntegerLiteralRule= ruleIntegerLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getIntegerLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleIntegerLiteralRule=ruleIntegerLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleIntegerLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleIntegerLiteralRule"


    // $ANTLR start "ruleIntegerLiteralRule"
    // InternalDataDescriptionLanguage.g:2476:1: ruleIntegerLiteralRule returns [EObject current=null] : ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) ;
    public final EObject ruleIntegerLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_0_0=null;
        AntlrDatatypeRuleToken lv_prefix_1_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2482:2: ( ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) )
            // InternalDataDescriptionLanguage.g:2483:2: ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            {
            // InternalDataDescriptionLanguage.g:2483:2: ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            // InternalDataDescriptionLanguage.g:2484:3: ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            {
            // InternalDataDescriptionLanguage.g:2484:3: ( (lv_literal_0_0= RULE_INT ) )
            // InternalDataDescriptionLanguage.g:2485:4: (lv_literal_0_0= RULE_INT )
            {
            // InternalDataDescriptionLanguage.g:2485:4: (lv_literal_0_0= RULE_INT )
            // InternalDataDescriptionLanguage.g:2486:5: lv_literal_0_0= RULE_INT
            {
            lv_literal_0_0=(Token)match(input,RULE_INT,FOLLOW_40); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					newLeafNode(lv_literal_0_0, grammarAccess.getIntegerLiteralRuleAccess().getLiteralINTTerminalRuleCall_0_0());
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getIntegerLiteralRuleRule());
              					}
              					setWithLastConsumed(
              						current,
              						"literal",
              						lv_literal_0_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.INT");
              				
            }

            }


            }

            // InternalDataDescriptionLanguage.g:2502:3: ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            int alt44=2;
            int LA44_0 = input.LA(1);

            if ( (LA44_0==RULE_ID||(LA44_0>=40 && LA44_0<=41)) ) {
                alt44=1;
            }
            switch (alt44) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:2503:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    {
                    // InternalDataDescriptionLanguage.g:2503:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    // InternalDataDescriptionLanguage.g:2504:5: lv_prefix_1_0= ruleSiPrefixRule
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getIntegerLiteralRuleAccess().getPrefixSiPrefixRuleParserRuleCall_1_0());
                      				
                    }
                    pushFollow(FOLLOW_2);
                    lv_prefix_1_0=ruleSiPrefixRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getIntegerLiteralRuleRule());
                      					}
                      					set(
                      						current,
                      						"prefix",
                      						lv_prefix_1_0,
                      						"de.evoal.languages.base.dsl.BaseLanguage.SiPrefixRule");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleIntegerLiteralRule"


    // $ANTLR start "entryRuleStringLiteralRule"
    // InternalDataDescriptionLanguage.g:2525:1: entryRuleStringLiteralRule returns [EObject current=null] : iv_ruleStringLiteralRule= ruleStringLiteralRule EOF ;
    public final EObject entryRuleStringLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleStringLiteralRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2525:58: (iv_ruleStringLiteralRule= ruleStringLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:2526:2: iv_ruleStringLiteralRule= ruleStringLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getStringLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleStringLiteralRule=ruleStringLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleStringLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleStringLiteralRule"


    // $ANTLR start "ruleStringLiteralRule"
    // InternalDataDescriptionLanguage.g:2532:1: ruleStringLiteralRule returns [EObject current=null] : ( (lv_literal_0_0= RULE_STRING ) ) ;
    public final EObject ruleStringLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_0_0=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2538:2: ( ( (lv_literal_0_0= RULE_STRING ) ) )
            // InternalDataDescriptionLanguage.g:2539:2: ( (lv_literal_0_0= RULE_STRING ) )
            {
            // InternalDataDescriptionLanguage.g:2539:2: ( (lv_literal_0_0= RULE_STRING ) )
            // InternalDataDescriptionLanguage.g:2540:3: (lv_literal_0_0= RULE_STRING )
            {
            // InternalDataDescriptionLanguage.g:2540:3: (lv_literal_0_0= RULE_STRING )
            // InternalDataDescriptionLanguage.g:2541:4: lv_literal_0_0= RULE_STRING
            {
            lv_literal_0_0=(Token)match(input,RULE_STRING,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              				newLeafNode(lv_literal_0_0, grammarAccess.getStringLiteralRuleAccess().getLiteralSTRINGTerminalRuleCall_0());
              			
            }
            if ( state.backtracking==0 ) {

              				if (current==null) {
              					current = createModelElement(grammarAccess.getStringLiteralRuleRule());
              				}
              				setWithLastConsumed(
              					current,
              					"literal",
              					lv_literal_0_0,
              					"de.evoal.languages.base.dsl.BaseLanguage.STRING");
              			
            }

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleStringLiteralRule"


    // $ANTLR start "entryRuleSiPrefixRule"
    // InternalDataDescriptionLanguage.g:2560:1: entryRuleSiPrefixRule returns [String current=null] : iv_ruleSiPrefixRule= ruleSiPrefixRule EOF ;
    public final String entryRuleSiPrefixRule() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleSiPrefixRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2560:52: (iv_ruleSiPrefixRule= ruleSiPrefixRule EOF )
            // InternalDataDescriptionLanguage.g:2561:2: iv_ruleSiPrefixRule= ruleSiPrefixRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getSiPrefixRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleSiPrefixRule=ruleSiPrefixRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleSiPrefixRule.getText(); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleSiPrefixRule"


    // $ANTLR start "ruleSiPrefixRule"
    // InternalDataDescriptionLanguage.g:2567:1: ruleSiPrefixRule returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' ) ;
    public final AntlrDatatypeRuleToken ruleSiPrefixRule() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token this_ID_0=null;
        Token kw=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2573:2: ( (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' ) )
            // InternalDataDescriptionLanguage.g:2574:2: (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' )
            {
            // InternalDataDescriptionLanguage.g:2574:2: (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' )
            int alt45=3;
            switch ( input.LA(1) ) {
            case RULE_ID:
                {
                alt45=1;
                }
                break;
            case 40:
                {
                alt45=2;
                }
                break;
            case 41:
                {
                alt45=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 45, 0, input);

                throw nvae;
            }

            switch (alt45) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:2575:3: this_ID_0= RULE_ID
                    {
                    this_ID_0=(Token)match(input,RULE_ID,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current.merge(this_ID_0);
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newLeafNode(this_ID_0, grammarAccess.getSiPrefixRuleAccess().getIDTerminalRuleCall_0());
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:2583:3: kw= '\\u00B5'
                    {
                    kw=(Token)match(input,40,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current.merge(kw);
                      			newLeafNode(kw, grammarAccess.getSiPrefixRuleAccess().getMicroSignKeyword_1());
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:2589:3: kw= '\\u03BC'
                    {
                    kw=(Token)match(input,41,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current.merge(kw);
                      			newLeafNode(kw, grammarAccess.getSiPrefixRuleAccess().getGreekSmallLetterMuKeyword_2());
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleSiPrefixRule"


    // $ANTLR start "entryRuleBooleanLiteralRule"
    // InternalDataDescriptionLanguage.g:2598:1: entryRuleBooleanLiteralRule returns [EObject current=null] : iv_ruleBooleanLiteralRule= ruleBooleanLiteralRule EOF ;
    public final EObject entryRuleBooleanLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleBooleanLiteralRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2598:59: (iv_ruleBooleanLiteralRule= ruleBooleanLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:2599:2: iv_ruleBooleanLiteralRule= ruleBooleanLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getBooleanLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleBooleanLiteralRule=ruleBooleanLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleBooleanLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleBooleanLiteralRule"


    // $ANTLR start "ruleBooleanLiteralRule"
    // InternalDataDescriptionLanguage.g:2605:1: ruleBooleanLiteralRule returns [EObject current=null] : ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) ) ;
    public final EObject ruleBooleanLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_1_0=null;
        Token otherlv_2=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2611:2: ( ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) ) )
            // InternalDataDescriptionLanguage.g:2612:2: ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) )
            {
            // InternalDataDescriptionLanguage.g:2612:2: ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) )
            // InternalDataDescriptionLanguage.g:2613:3: () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' )
            {
            // InternalDataDescriptionLanguage.g:2613:3: ()
            // InternalDataDescriptionLanguage.g:2614:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getBooleanLiteralRuleAccess().getBooleanLiteralAction_0(),
              					current);
              			
            }

            }

            // InternalDataDescriptionLanguage.g:2623:3: ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' )
            int alt46=2;
            int LA46_0 = input.LA(1);

            if ( (LA46_0==42) ) {
                alt46=1;
            }
            else if ( (LA46_0==43) ) {
                alt46=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 46, 0, input);

                throw nvae;
            }
            switch (alt46) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:2624:4: ( (lv_literal_1_0= 'true' ) )
                    {
                    // InternalDataDescriptionLanguage.g:2624:4: ( (lv_literal_1_0= 'true' ) )
                    // InternalDataDescriptionLanguage.g:2625:5: (lv_literal_1_0= 'true' )
                    {
                    // InternalDataDescriptionLanguage.g:2625:5: (lv_literal_1_0= 'true' )
                    // InternalDataDescriptionLanguage.g:2626:6: lv_literal_1_0= 'true'
                    {
                    lv_literal_1_0=(Token)match(input,42,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						newLeafNode(lv_literal_1_0, grammarAccess.getBooleanLiteralRuleAccess().getLiteralTrueKeyword_1_0_0());
                      					
                    }
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElement(grammarAccess.getBooleanLiteralRuleRule());
                      						}
                      						setWithLastConsumed(current, "literal", lv_literal_1_0 != null, "true");
                      					
                    }

                    }


                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:2639:4: otherlv_2= 'false'
                    {
                    otherlv_2=(Token)match(input,43,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_2, grammarAccess.getBooleanLiteralRuleAccess().getFalseKeyword_1_1());
                      			
                    }

                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleBooleanLiteralRule"


    // $ANTLR start "entryRuleConstraintRule"
    // InternalDataDescriptionLanguage.g:2648:1: entryRuleConstraintRule returns [EObject current=null] : iv_ruleConstraintRule= ruleConstraintRule EOF ;
    public final EObject entryRuleConstraintRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleConstraintRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2648:55: (iv_ruleConstraintRule= ruleConstraintRule EOF )
            // InternalDataDescriptionLanguage.g:2649:2: iv_ruleConstraintRule= ruleConstraintRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getConstraintRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleConstraintRule=ruleConstraintRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleConstraintRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleConstraintRule"


    // $ANTLR start "ruleConstraintRule"
    // InternalDataDescriptionLanguage.g:2655:1: ruleConstraintRule returns [EObject current=null] : (otherlv_0= '@' this_InstanceLiteralRule_1= ruleInstanceLiteralRule ) ;
    public final EObject ruleConstraintRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        EObject this_InstanceLiteralRule_1 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2661:2: ( (otherlv_0= '@' this_InstanceLiteralRule_1= ruleInstanceLiteralRule ) )
            // InternalDataDescriptionLanguage.g:2662:2: (otherlv_0= '@' this_InstanceLiteralRule_1= ruleInstanceLiteralRule )
            {
            // InternalDataDescriptionLanguage.g:2662:2: (otherlv_0= '@' this_InstanceLiteralRule_1= ruleInstanceLiteralRule )
            // InternalDataDescriptionLanguage.g:2663:3: otherlv_0= '@' this_InstanceLiteralRule_1= ruleInstanceLiteralRule
            {
            otherlv_0=(Token)match(input,44,FOLLOW_41); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getConstraintRuleAccess().getCommercialAtKeyword_0());
              		
            }
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getConstraintRuleAccess().getInstanceLiteralRuleParserRuleCall_1());
              		
            }
            pushFollow(FOLLOW_2);
            this_InstanceLiteralRule_1=ruleInstanceLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_InstanceLiteralRule_1;
              			afterParserOrEnumRuleCall();
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleConstraintRule"


    // $ANTLR start "entryRuleEnumTypeDefinitionRule"
    // InternalDataDescriptionLanguage.g:2682:1: entryRuleEnumTypeDefinitionRule returns [EObject current=null] : iv_ruleEnumTypeDefinitionRule= ruleEnumTypeDefinitionRule EOF ;
    public final EObject entryRuleEnumTypeDefinitionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleEnumTypeDefinitionRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2682:63: (iv_ruleEnumTypeDefinitionRule= ruleEnumTypeDefinitionRule EOF )
            // InternalDataDescriptionLanguage.g:2683:2: iv_ruleEnumTypeDefinitionRule= ruleEnumTypeDefinitionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getEnumTypeDefinitionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleEnumTypeDefinitionRule=ruleEnumTypeDefinitionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleEnumTypeDefinitionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleEnumTypeDefinitionRule"


    // $ANTLR start "ruleEnumTypeDefinitionRule"
    // InternalDataDescriptionLanguage.g:2689:1: ruleEnumTypeDefinitionRule returns [EObject current=null] : ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleEnumScale ) ) otherlv_2= 'enum' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( (lv_literals_5_0= ruleEnumLiteralRule ) ) (otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) ) )* otherlv_8= ')' otherlv_9= ';' ) ;
    public final EObject ruleEnumTypeDefinitionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        Token otherlv_4=null;
        Token otherlv_6=null;
        Token otherlv_8=null;
        Token otherlv_9=null;
        EObject lv_constraints_0_0 = null;

        Enumerator lv_scale_1_0 = null;

        AntlrDatatypeRuleToken lv_name_3_0 = null;

        EObject lv_literals_5_0 = null;

        EObject lv_literals_7_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2695:2: ( ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleEnumScale ) ) otherlv_2= 'enum' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( (lv_literals_5_0= ruleEnumLiteralRule ) ) (otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) ) )* otherlv_8= ')' otherlv_9= ';' ) )
            // InternalDataDescriptionLanguage.g:2696:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleEnumScale ) ) otherlv_2= 'enum' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( (lv_literals_5_0= ruleEnumLiteralRule ) ) (otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) ) )* otherlv_8= ')' otherlv_9= ';' )
            {
            // InternalDataDescriptionLanguage.g:2696:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleEnumScale ) ) otherlv_2= 'enum' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( (lv_literals_5_0= ruleEnumLiteralRule ) ) (otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) ) )* otherlv_8= ')' otherlv_9= ';' )
            // InternalDataDescriptionLanguage.g:2697:3: ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleEnumScale ) ) otherlv_2= 'enum' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( (lv_literals_5_0= ruleEnumLiteralRule ) ) (otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) ) )* otherlv_8= ')' otherlv_9= ';'
            {
            // InternalDataDescriptionLanguage.g:2697:3: ( (lv_constraints_0_0= ruleConstraintRule ) )*
            loop47:
            do {
                int alt47=2;
                int LA47_0 = input.LA(1);

                if ( (LA47_0==44) ) {
                    alt47=1;
                }


                switch (alt47) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:2698:4: (lv_constraints_0_0= ruleConstraintRule )
            	    {
            	    // InternalDataDescriptionLanguage.g:2698:4: (lv_constraints_0_0= ruleConstraintRule )
            	    // InternalDataDescriptionLanguage.g:2699:5: lv_constraints_0_0= ruleConstraintRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getEnumTypeDefinitionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_12);
            	    lv_constraints_0_0=ruleConstraintRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getEnumTypeDefinitionRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"constraints",
            	      						lv_constraints_0_0,
            	      						"de.evoal.languages.base.dsl.BaseLanguage.ConstraintRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop47;
                }
            } while (true);

            // InternalDataDescriptionLanguage.g:2716:3: ( (lv_scale_1_0= ruleEnumScale ) )
            // InternalDataDescriptionLanguage.g:2717:4: (lv_scale_1_0= ruleEnumScale )
            {
            // InternalDataDescriptionLanguage.g:2717:4: (lv_scale_1_0= ruleEnumScale )
            // InternalDataDescriptionLanguage.g:2718:5: lv_scale_1_0= ruleEnumScale
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getEnumTypeDefinitionRuleAccess().getScaleEnumScaleEnumRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_19);
            lv_scale_1_0=ruleEnumScale();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getEnumTypeDefinitionRuleRule());
              					}
              					set(
              						current,
              						"scale",
              						lv_scale_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.EnumScale");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_2=(Token)match(input,45,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getEnumTypeDefinitionRuleAccess().getEnumKeyword_2());
              		
            }
            // InternalDataDescriptionLanguage.g:2739:3: ( (lv_name_3_0= ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:2740:4: (lv_name_3_0= ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:2740:4: (lv_name_3_0= ruleStringOrId )
            // InternalDataDescriptionLanguage.g:2741:5: lv_name_3_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getEnumTypeDefinitionRuleAccess().getNameStringOrIdParserRuleCall_3_0());
              				
            }
            pushFollow(FOLLOW_34);
            lv_name_3_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getEnumTypeDefinitionRuleRule());
              					}
              					set(
              						current,
              						"name",
              						lv_name_3_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.StringOrId");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_4=(Token)match(input,31,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_4, grammarAccess.getEnumTypeDefinitionRuleAccess().getLeftParenthesisKeyword_4());
              		
            }
            // InternalDataDescriptionLanguage.g:2762:3: ( (lv_literals_5_0= ruleEnumLiteralRule ) )
            // InternalDataDescriptionLanguage.g:2763:4: (lv_literals_5_0= ruleEnumLiteralRule )
            {
            // InternalDataDescriptionLanguage.g:2763:4: (lv_literals_5_0= ruleEnumLiteralRule )
            // InternalDataDescriptionLanguage.g:2764:5: lv_literals_5_0= ruleEnumLiteralRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getEnumTypeDefinitionRuleAccess().getLiteralsEnumLiteralRuleParserRuleCall_5_0());
              				
            }
            pushFollow(FOLLOW_36);
            lv_literals_5_0=ruleEnumLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getEnumTypeDefinitionRuleRule());
              					}
              					add(
              						current,
              						"literals",
              						lv_literals_5_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.EnumLiteralRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalDataDescriptionLanguage.g:2781:3: (otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) ) )*
            loop48:
            do {
                int alt48=2;
                int LA48_0 = input.LA(1);

                if ( (LA48_0==34) ) {
                    alt48=1;
                }


                switch (alt48) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:2782:4: otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) )
            	    {
            	    otherlv_6=(Token)match(input,34,FOLLOW_4); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				newLeafNode(otherlv_6, grammarAccess.getEnumTypeDefinitionRuleAccess().getCommaKeyword_6_0());
            	      			
            	    }
            	    // InternalDataDescriptionLanguage.g:2786:4: ( (lv_literals_7_0= ruleEnumLiteralRule ) )
            	    // InternalDataDescriptionLanguage.g:2787:5: (lv_literals_7_0= ruleEnumLiteralRule )
            	    {
            	    // InternalDataDescriptionLanguage.g:2787:5: (lv_literals_7_0= ruleEnumLiteralRule )
            	    // InternalDataDescriptionLanguage.g:2788:6: lv_literals_7_0= ruleEnumLiteralRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      						newCompositeNode(grammarAccess.getEnumTypeDefinitionRuleAccess().getLiteralsEnumLiteralRuleParserRuleCall_6_1_0());
            	      					
            	    }
            	    pushFollow(FOLLOW_36);
            	    lv_literals_7_0=ruleEnumLiteralRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      						if (current==null) {
            	      							current = createModelElementForParent(grammarAccess.getEnumTypeDefinitionRuleRule());
            	      						}
            	      						add(
            	      							current,
            	      							"literals",
            	      							lv_literals_7_0,
            	      							"de.evoal.languages.base.dsl.BaseLanguage.EnumLiteralRule");
            	      						afterParserOrEnumRuleCall();
            	      					
            	    }

            	    }


            	    }


            	    }
            	    break;

            	default :
            	    break loop48;
                }
            } while (true);

            otherlv_8=(Token)match(input,32,FOLLOW_11); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_8, grammarAccess.getEnumTypeDefinitionRuleAccess().getRightParenthesisKeyword_7());
              		
            }
            otherlv_9=(Token)match(input,21,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_9, grammarAccess.getEnumTypeDefinitionRuleAccess().getSemicolonKeyword_8());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleEnumTypeDefinitionRule"


    // $ANTLR start "entryRuleEnumLiteralRule"
    // InternalDataDescriptionLanguage.g:2818:1: entryRuleEnumLiteralRule returns [EObject current=null] : iv_ruleEnumLiteralRule= ruleEnumLiteralRule EOF ;
    public final EObject entryRuleEnumLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleEnumLiteralRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2818:56: (iv_ruleEnumLiteralRule= ruleEnumLiteralRule EOF )
            // InternalDataDescriptionLanguage.g:2819:2: iv_ruleEnumLiteralRule= ruleEnumLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getEnumLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleEnumLiteralRule=ruleEnumLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleEnumLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleEnumLiteralRule"


    // $ANTLR start "ruleEnumLiteralRule"
    // InternalDataDescriptionLanguage.g:2825:1: ruleEnumLiteralRule returns [EObject current=null] : ( (lv_name_0_0= ruleStringOrId ) ) ;
    public final EObject ruleEnumLiteralRule() throws RecognitionException {
        EObject current = null;

        AntlrDatatypeRuleToken lv_name_0_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2831:2: ( ( (lv_name_0_0= ruleStringOrId ) ) )
            // InternalDataDescriptionLanguage.g:2832:2: ( (lv_name_0_0= ruleStringOrId ) )
            {
            // InternalDataDescriptionLanguage.g:2832:2: ( (lv_name_0_0= ruleStringOrId ) )
            // InternalDataDescriptionLanguage.g:2833:3: (lv_name_0_0= ruleStringOrId )
            {
            // InternalDataDescriptionLanguage.g:2833:3: (lv_name_0_0= ruleStringOrId )
            // InternalDataDescriptionLanguage.g:2834:4: lv_name_0_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              				newCompositeNode(grammarAccess.getEnumLiteralRuleAccess().getNameStringOrIdParserRuleCall_0());
              			
            }
            pushFollow(FOLLOW_2);
            lv_name_0_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              				if (current==null) {
              					current = createModelElementForParent(grammarAccess.getEnumLiteralRuleRule());
              				}
              				set(
              					current,
              					"name",
              					lv_name_0_0,
              					"de.evoal.languages.base.dsl.BaseLanguage.StringOrId");
              				afterParserOrEnumRuleCall();
              			
            }

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleEnumLiteralRule"


    // $ANTLR start "entryRuleImportRule"
    // InternalDataDescriptionLanguage.g:2854:1: entryRuleImportRule returns [EObject current=null] : iv_ruleImportRule= ruleImportRule EOF ;
    public final EObject entryRuleImportRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleImportRule = null;


        try {
            // InternalDataDescriptionLanguage.g:2854:51: (iv_ruleImportRule= ruleImportRule EOF )
            // InternalDataDescriptionLanguage.g:2855:2: iv_ruleImportRule= ruleImportRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getImportRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleImportRule=ruleImportRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleImportRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleImportRule"


    // $ANTLR start "ruleImportRule"
    // InternalDataDescriptionLanguage.g:2861:1: ruleImportRule returns [EObject current=null] : (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';' ) ;
    public final EObject ruleImportRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token lv_language_1_0=null;
        Token otherlv_2=null;
        Token otherlv_4=null;
        AntlrDatatypeRuleToken lv_importedNamespace_3_0 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2867:2: ( (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';' ) )
            // InternalDataDescriptionLanguage.g:2868:2: (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';' )
            {
            // InternalDataDescriptionLanguage.g:2868:2: (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';' )
            // InternalDataDescriptionLanguage.g:2869:3: otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';'
            {
            otherlv_0=(Token)match(input,46,FOLLOW_33); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getImportRuleAccess().getImportKeyword_0());
              		
            }
            // InternalDataDescriptionLanguage.g:2873:3: ( (lv_language_1_0= RULE_STRING ) )
            // InternalDataDescriptionLanguage.g:2874:4: (lv_language_1_0= RULE_STRING )
            {
            // InternalDataDescriptionLanguage.g:2874:4: (lv_language_1_0= RULE_STRING )
            // InternalDataDescriptionLanguage.g:2875:5: lv_language_1_0= RULE_STRING
            {
            lv_language_1_0=(Token)match(input,RULE_STRING,FOLLOW_42); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					newLeafNode(lv_language_1_0, grammarAccess.getImportRuleAccess().getLanguageSTRINGTerminalRuleCall_1_0());
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getImportRuleRule());
              					}
              					setWithLastConsumed(
              						current,
              						"language",
              						lv_language_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.STRING");
              				
            }

            }


            }

            otherlv_2=(Token)match(input,47,FOLLOW_43); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getImportRuleAccess().getFromKeyword_2());
              		
            }
            // InternalDataDescriptionLanguage.g:2895:3: ( (lv_importedNamespace_3_0= ruleImportTarget ) )
            // InternalDataDescriptionLanguage.g:2896:4: (lv_importedNamespace_3_0= ruleImportTarget )
            {
            // InternalDataDescriptionLanguage.g:2896:4: (lv_importedNamespace_3_0= ruleImportTarget )
            // InternalDataDescriptionLanguage.g:2897:5: lv_importedNamespace_3_0= ruleImportTarget
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getImportRuleAccess().getImportedNamespaceImportTargetParserRuleCall_3_0());
              				
            }
            pushFollow(FOLLOW_11);
            lv_importedNamespace_3_0=ruleImportTarget();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getImportRuleRule());
              					}
              					set(
              						current,
              						"importedNamespace",
              						lv_importedNamespace_3_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.ImportTarget");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_4=(Token)match(input,21,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_4, grammarAccess.getImportRuleAccess().getSemicolonKeyword_4());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleImportRule"


    // $ANTLR start "entryRuleImportTarget"
    // InternalDataDescriptionLanguage.g:2922:1: entryRuleImportTarget returns [String current=null] : iv_ruleImportTarget= ruleImportTarget EOF ;
    public final String entryRuleImportTarget() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleImportTarget = null;


        try {
            // InternalDataDescriptionLanguage.g:2922:52: (iv_ruleImportTarget= ruleImportTarget EOF )
            // InternalDataDescriptionLanguage.g:2923:2: iv_ruleImportTarget= ruleImportTarget EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getImportTargetRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleImportTarget=ruleImportTarget();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleImportTarget.getText(); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleImportTarget"


    // $ANTLR start "ruleImportTarget"
    // InternalDataDescriptionLanguage.g:2929:1: ruleImportTarget returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : this_QUOTED_ID_0= RULE_QUOTED_ID ;
    public final AntlrDatatypeRuleToken ruleImportTarget() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token this_QUOTED_ID_0=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2935:2: (this_QUOTED_ID_0= RULE_QUOTED_ID )
            // InternalDataDescriptionLanguage.g:2936:2: this_QUOTED_ID_0= RULE_QUOTED_ID
            {
            this_QUOTED_ID_0=(Token)match(input,RULE_QUOTED_ID,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              		current.merge(this_QUOTED_ID_0);
              	
            }
            if ( state.backtracking==0 ) {

              		newLeafNode(this_QUOTED_ID_0, grammarAccess.getImportTargetAccess().getQUOTED_IDTerminalRuleCall());
              	
            }

            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleImportTarget"


    // $ANTLR start "entryRuleQualifiedName"
    // InternalDataDescriptionLanguage.g:2946:1: entryRuleQualifiedName returns [String current=null] : iv_ruleQualifiedName= ruleQualifiedName EOF ;
    public final String entryRuleQualifiedName() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleQualifiedName = null;


        try {
            // InternalDataDescriptionLanguage.g:2946:53: (iv_ruleQualifiedName= ruleQualifiedName EOF )
            // InternalDataDescriptionLanguage.g:2947:2: iv_ruleQualifiedName= ruleQualifiedName EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getQualifiedNameRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleQualifiedName=ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleQualifiedName.getText(); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleQualifiedName"


    // $ANTLR start "ruleQualifiedName"
    // InternalDataDescriptionLanguage.g:2953:1: ruleQualifiedName returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* ) ;
    public final AntlrDatatypeRuleToken ruleQualifiedName() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token kw=null;
        AntlrDatatypeRuleToken this_StringOrId_0 = null;

        AntlrDatatypeRuleToken this_StringOrId_2 = null;



        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:2959:2: ( (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* ) )
            // InternalDataDescriptionLanguage.g:2960:2: (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* )
            {
            // InternalDataDescriptionLanguage.g:2960:2: (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* )
            // InternalDataDescriptionLanguage.g:2961:3: this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )*
            {
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getQualifiedNameAccess().getStringOrIdParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_38);
            this_StringOrId_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current.merge(this_StringOrId_0);
              		
            }
            if ( state.backtracking==0 ) {

              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDataDescriptionLanguage.g:2971:3: (kw= '.' this_StringOrId_2= ruleStringOrId )*
            loop49:
            do {
                int alt49=2;
                int LA49_0 = input.LA(1);

                if ( (LA49_0==38) ) {
                    alt49=1;
                }


                switch (alt49) {
            	case 1 :
            	    // InternalDataDescriptionLanguage.g:2972:4: kw= '.' this_StringOrId_2= ruleStringOrId
            	    {
            	    kw=(Token)match(input,38,FOLLOW_4); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				current.merge(kw);
            	      				newLeafNode(kw, grammarAccess.getQualifiedNameAccess().getFullStopKeyword_1_0());
            	      			
            	    }
            	    if ( state.backtracking==0 ) {

            	      				newCompositeNode(grammarAccess.getQualifiedNameAccess().getStringOrIdParserRuleCall_1_1());
            	      			
            	    }
            	    pushFollow(FOLLOW_38);
            	    this_StringOrId_2=ruleStringOrId();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				current.merge(this_StringOrId_2);
            	      			
            	    }
            	    if ( state.backtracking==0 ) {

            	      				afterParserOrEnumRuleCall();
            	      			
            	    }

            	    }
            	    break;

            	default :
            	    break loop49;
                }
            } while (true);


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleQualifiedName"


    // $ANTLR start "entryRuleStringOrId"
    // InternalDataDescriptionLanguage.g:2992:1: entryRuleStringOrId returns [String current=null] : iv_ruleStringOrId= ruleStringOrId EOF ;
    public final String entryRuleStringOrId() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleStringOrId = null;


        try {
            // InternalDataDescriptionLanguage.g:2992:50: (iv_ruleStringOrId= ruleStringOrId EOF )
            // InternalDataDescriptionLanguage.g:2993:2: iv_ruleStringOrId= ruleStringOrId EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getStringOrIdRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleStringOrId=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleStringOrId.getText(); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleStringOrId"


    // $ANTLR start "ruleStringOrId"
    // InternalDataDescriptionLanguage.g:2999:1: ruleStringOrId returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID ) ;
    public final AntlrDatatypeRuleToken ruleStringOrId() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token this_QUOTED_ID_0=null;
        Token this_ID_1=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:3005:2: ( (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID ) )
            // InternalDataDescriptionLanguage.g:3006:2: (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID )
            {
            // InternalDataDescriptionLanguage.g:3006:2: (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID )
            int alt50=2;
            int LA50_0 = input.LA(1);

            if ( (LA50_0==RULE_QUOTED_ID) ) {
                alt50=1;
            }
            else if ( (LA50_0==RULE_ID) ) {
                alt50=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 50, 0, input);

                throw nvae;
            }
            switch (alt50) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3007:3: this_QUOTED_ID_0= RULE_QUOTED_ID
                    {
                    this_QUOTED_ID_0=(Token)match(input,RULE_QUOTED_ID,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current.merge(this_QUOTED_ID_0);
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newLeafNode(this_QUOTED_ID_0, grammarAccess.getStringOrIdAccess().getQUOTED_IDTerminalRuleCall_0());
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:3015:3: this_ID_1= RULE_ID
                    {
                    this_ID_1=(Token)match(input,RULE_ID,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current.merge(this_ID_1);
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newLeafNode(this_ID_1, grammarAccess.getStringOrIdAccess().getIDTerminalRuleCall_1());
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleStringOrId"


    // $ANTLR start "ruleRepresentationType"
    // InternalDataDescriptionLanguage.g:3026:1: ruleRepresentationType returns [Enumerator current=null] : ( (enumLiteral_0= 'real' ) | (enumLiteral_1= 'integer' ) | (enumLiteral_2= 'boolean' ) | (enumLiteral_3= 'string' ) ) ;
    public final Enumerator ruleRepresentationType() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;
        Token enumLiteral_2=null;
        Token enumLiteral_3=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:3032:2: ( ( (enumLiteral_0= 'real' ) | (enumLiteral_1= 'integer' ) | (enumLiteral_2= 'boolean' ) | (enumLiteral_3= 'string' ) ) )
            // InternalDataDescriptionLanguage.g:3033:2: ( (enumLiteral_0= 'real' ) | (enumLiteral_1= 'integer' ) | (enumLiteral_2= 'boolean' ) | (enumLiteral_3= 'string' ) )
            {
            // InternalDataDescriptionLanguage.g:3033:2: ( (enumLiteral_0= 'real' ) | (enumLiteral_1= 'integer' ) | (enumLiteral_2= 'boolean' ) | (enumLiteral_3= 'string' ) )
            int alt51=4;
            switch ( input.LA(1) ) {
            case 48:
                {
                alt51=1;
                }
                break;
            case 49:
                {
                alt51=2;
                }
                break;
            case 50:
                {
                alt51=3;
                }
                break;
            case 51:
                {
                alt51=4;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 51, 0, input);

                throw nvae;
            }

            switch (alt51) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3034:3: (enumLiteral_0= 'real' )
                    {
                    // InternalDataDescriptionLanguage.g:3034:3: (enumLiteral_0= 'real' )
                    // InternalDataDescriptionLanguage.g:3035:4: enumLiteral_0= 'real'
                    {
                    enumLiteral_0=(Token)match(input,48,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getRepresentationTypeAccess().getRealEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getRepresentationTypeAccess().getRealEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:3042:3: (enumLiteral_1= 'integer' )
                    {
                    // InternalDataDescriptionLanguage.g:3042:3: (enumLiteral_1= 'integer' )
                    // InternalDataDescriptionLanguage.g:3043:4: enumLiteral_1= 'integer'
                    {
                    enumLiteral_1=(Token)match(input,49,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getRepresentationTypeAccess().getIntegerEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getRepresentationTypeAccess().getIntegerEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:3050:3: (enumLiteral_2= 'boolean' )
                    {
                    // InternalDataDescriptionLanguage.g:3050:3: (enumLiteral_2= 'boolean' )
                    // InternalDataDescriptionLanguage.g:3051:4: enumLiteral_2= 'boolean'
                    {
                    enumLiteral_2=(Token)match(input,50,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getRepresentationTypeAccess().getBooleanEnumLiteralDeclaration_2().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_2, grammarAccess.getRepresentationTypeAccess().getBooleanEnumLiteralDeclaration_2());
                      			
                    }

                    }


                    }
                    break;
                case 4 :
                    // InternalDataDescriptionLanguage.g:3058:3: (enumLiteral_3= 'string' )
                    {
                    // InternalDataDescriptionLanguage.g:3058:3: (enumLiteral_3= 'string' )
                    // InternalDataDescriptionLanguage.g:3059:4: enumLiteral_3= 'string'
                    {
                    enumLiteral_3=(Token)match(input,51,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getRepresentationTypeAccess().getStringEnumLiteralDeclaration_3().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_3, grammarAccess.getRepresentationTypeAccess().getStringEnumLiteralDeclaration_3());
                      			
                    }

                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleRepresentationType"


    // $ANTLR start "ruleScaleType"
    // InternalDataDescriptionLanguage.g:3069:1: ruleScaleType returns [Enumerator current=null] : ( (enumLiteral_0= 'nominal' ) | (enumLiteral_1= 'ordinal' ) | (enumLiteral_2= 'cardinal' ) | (enumLiteral_3= 'quotient' ) ) ;
    public final Enumerator ruleScaleType() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;
        Token enumLiteral_2=null;
        Token enumLiteral_3=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:3075:2: ( ( (enumLiteral_0= 'nominal' ) | (enumLiteral_1= 'ordinal' ) | (enumLiteral_2= 'cardinal' ) | (enumLiteral_3= 'quotient' ) ) )
            // InternalDataDescriptionLanguage.g:3076:2: ( (enumLiteral_0= 'nominal' ) | (enumLiteral_1= 'ordinal' ) | (enumLiteral_2= 'cardinal' ) | (enumLiteral_3= 'quotient' ) )
            {
            // InternalDataDescriptionLanguage.g:3076:2: ( (enumLiteral_0= 'nominal' ) | (enumLiteral_1= 'ordinal' ) | (enumLiteral_2= 'cardinal' ) | (enumLiteral_3= 'quotient' ) )
            int alt52=4;
            switch ( input.LA(1) ) {
            case 52:
                {
                alt52=1;
                }
                break;
            case 53:
                {
                alt52=2;
                }
                break;
            case 54:
                {
                alt52=3;
                }
                break;
            case 55:
                {
                alt52=4;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 52, 0, input);

                throw nvae;
            }

            switch (alt52) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3077:3: (enumLiteral_0= 'nominal' )
                    {
                    // InternalDataDescriptionLanguage.g:3077:3: (enumLiteral_0= 'nominal' )
                    // InternalDataDescriptionLanguage.g:3078:4: enumLiteral_0= 'nominal'
                    {
                    enumLiteral_0=(Token)match(input,52,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getScaleTypeAccess().getNominalEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getScaleTypeAccess().getNominalEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:3085:3: (enumLiteral_1= 'ordinal' )
                    {
                    // InternalDataDescriptionLanguage.g:3085:3: (enumLiteral_1= 'ordinal' )
                    // InternalDataDescriptionLanguage.g:3086:4: enumLiteral_1= 'ordinal'
                    {
                    enumLiteral_1=(Token)match(input,53,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getScaleTypeAccess().getOrdinalEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getScaleTypeAccess().getOrdinalEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:3093:3: (enumLiteral_2= 'cardinal' )
                    {
                    // InternalDataDescriptionLanguage.g:3093:3: (enumLiteral_2= 'cardinal' )
                    // InternalDataDescriptionLanguage.g:3094:4: enumLiteral_2= 'cardinal'
                    {
                    enumLiteral_2=(Token)match(input,54,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getScaleTypeAccess().getCardinalEnumLiteralDeclaration_2().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_2, grammarAccess.getScaleTypeAccess().getCardinalEnumLiteralDeclaration_2());
                      			
                    }

                    }


                    }
                    break;
                case 4 :
                    // InternalDataDescriptionLanguage.g:3101:3: (enumLiteral_3= 'quotient' )
                    {
                    // InternalDataDescriptionLanguage.g:3101:3: (enumLiteral_3= 'quotient' )
                    // InternalDataDescriptionLanguage.g:3102:4: enumLiteral_3= 'quotient'
                    {
                    enumLiteral_3=(Token)match(input,55,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getScaleTypeAccess().getQuotientEnumLiteralDeclaration_3().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_3, grammarAccess.getScaleTypeAccess().getQuotientEnumLiteralDeclaration_3());
                      			
                    }

                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleScaleType"


    // $ANTLR start "ruleEnumRepresentation"
    // InternalDataDescriptionLanguage.g:3112:1: ruleEnumRepresentation returns [Enumerator current=null] : (enumLiteral_0= 'enum' ) ;
    public final Enumerator ruleEnumRepresentation() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:3118:2: ( (enumLiteral_0= 'enum' ) )
            // InternalDataDescriptionLanguage.g:3119:2: (enumLiteral_0= 'enum' )
            {
            // InternalDataDescriptionLanguage.g:3119:2: (enumLiteral_0= 'enum' )
            // InternalDataDescriptionLanguage.g:3120:3: enumLiteral_0= 'enum'
            {
            enumLiteral_0=(Token)match(input,45,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = grammarAccess.getEnumRepresentationAccess().getEnumEnumLiteralDeclaration().getEnumLiteral().getInstance();
              			newLeafNode(enumLiteral_0, grammarAccess.getEnumRepresentationAccess().getEnumEnumLiteralDeclaration());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleEnumRepresentation"


    // $ANTLR start "ruleComparisonOperatorRule"
    // InternalDataDescriptionLanguage.g:3129:1: ruleComparisonOperatorRule returns [Enumerator current=null] : ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) ) ;
    public final Enumerator ruleComparisonOperatorRule() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;
        Token enumLiteral_2=null;
        Token enumLiteral_3=null;
        Token enumLiteral_4=null;
        Token enumLiteral_5=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:3135:2: ( ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) ) )
            // InternalDataDescriptionLanguage.g:3136:2: ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) )
            {
            // InternalDataDescriptionLanguage.g:3136:2: ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) )
            int alt53=6;
            switch ( input.LA(1) ) {
            case 56:
                {
                alt53=1;
                }
                break;
            case 57:
                {
                alt53=2;
                }
                break;
            case 58:
                {
                alt53=3;
                }
                break;
            case 59:
                {
                alt53=4;
                }
                break;
            case 60:
                {
                alt53=5;
                }
                break;
            case 61:
                {
                alt53=6;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 53, 0, input);

                throw nvae;
            }

            switch (alt53) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3137:3: (enumLiteral_0= '>' )
                    {
                    // InternalDataDescriptionLanguage.g:3137:3: (enumLiteral_0= '>' )
                    // InternalDataDescriptionLanguage.g:3138:4: enumLiteral_0= '>'
                    {
                    enumLiteral_0=(Token)match(input,56,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getGreaterThanEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getComparisonOperatorRuleAccess().getGreaterThanEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:3145:3: (enumLiteral_1= '>=' )
                    {
                    // InternalDataDescriptionLanguage.g:3145:3: (enumLiteral_1= '>=' )
                    // InternalDataDescriptionLanguage.g:3146:4: enumLiteral_1= '>='
                    {
                    enumLiteral_1=(Token)match(input,57,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getGreaterEqualEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getComparisonOperatorRuleAccess().getGreaterEqualEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:3153:3: (enumLiteral_2= '=' )
                    {
                    // InternalDataDescriptionLanguage.g:3153:3: (enumLiteral_2= '=' )
                    // InternalDataDescriptionLanguage.g:3154:4: enumLiteral_2= '='
                    {
                    enumLiteral_2=(Token)match(input,58,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getEqualEnumLiteralDeclaration_2().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_2, grammarAccess.getComparisonOperatorRuleAccess().getEqualEnumLiteralDeclaration_2());
                      			
                    }

                    }


                    }
                    break;
                case 4 :
                    // InternalDataDescriptionLanguage.g:3161:3: (enumLiteral_3= '!=' )
                    {
                    // InternalDataDescriptionLanguage.g:3161:3: (enumLiteral_3= '!=' )
                    // InternalDataDescriptionLanguage.g:3162:4: enumLiteral_3= '!='
                    {
                    enumLiteral_3=(Token)match(input,59,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getUnequalEnumLiteralDeclaration_3().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_3, grammarAccess.getComparisonOperatorRuleAccess().getUnequalEnumLiteralDeclaration_3());
                      			
                    }

                    }


                    }
                    break;
                case 5 :
                    // InternalDataDescriptionLanguage.g:3169:3: (enumLiteral_4= '<=' )
                    {
                    // InternalDataDescriptionLanguage.g:3169:3: (enumLiteral_4= '<=' )
                    // InternalDataDescriptionLanguage.g:3170:4: enumLiteral_4= '<='
                    {
                    enumLiteral_4=(Token)match(input,60,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getLessEqualEnumLiteralDeclaration_4().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_4, grammarAccess.getComparisonOperatorRuleAccess().getLessEqualEnumLiteralDeclaration_4());
                      			
                    }

                    }


                    }
                    break;
                case 6 :
                    // InternalDataDescriptionLanguage.g:3177:3: (enumLiteral_5= '<' )
                    {
                    // InternalDataDescriptionLanguage.g:3177:3: (enumLiteral_5= '<' )
                    // InternalDataDescriptionLanguage.g:3178:4: enumLiteral_5= '<'
                    {
                    enumLiteral_5=(Token)match(input,61,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getLessThanEnumLiteralDeclaration_5().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_5, grammarAccess.getComparisonOperatorRuleAccess().getLessThanEnumLiteralDeclaration_5());
                      			
                    }

                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleComparisonOperatorRule"


    // $ANTLR start "ruleAddOrSubtractOperatorRule"
    // InternalDataDescriptionLanguage.g:3188:1: ruleAddOrSubtractOperatorRule returns [Enumerator current=null] : ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) ) ;
    public final Enumerator ruleAddOrSubtractOperatorRule() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:3194:2: ( ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) ) )
            // InternalDataDescriptionLanguage.g:3195:2: ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) )
            {
            // InternalDataDescriptionLanguage.g:3195:2: ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) )
            int alt54=2;
            int LA54_0 = input.LA(1);

            if ( (LA54_0==62) ) {
                alt54=1;
            }
            else if ( (LA54_0==63) ) {
                alt54=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 54, 0, input);

                throw nvae;
            }
            switch (alt54) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3196:3: (enumLiteral_0= '+' )
                    {
                    // InternalDataDescriptionLanguage.g:3196:3: (enumLiteral_0= '+' )
                    // InternalDataDescriptionLanguage.g:3197:4: enumLiteral_0= '+'
                    {
                    enumLiteral_0=(Token)match(input,62,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getAddOrSubtractOperatorRuleAccess().getAddEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getAddOrSubtractOperatorRuleAccess().getAddEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:3204:3: (enumLiteral_1= '-' )
                    {
                    // InternalDataDescriptionLanguage.g:3204:3: (enumLiteral_1= '-' )
                    // InternalDataDescriptionLanguage.g:3205:4: enumLiteral_1= '-'
                    {
                    enumLiteral_1=(Token)match(input,63,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getAddOrSubtractOperatorRuleAccess().getSubtractEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getAddOrSubtractOperatorRuleAccess().getSubtractEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleAddOrSubtractOperatorRule"


    // $ANTLR start "ruleMultiplyDivideModuloOperatorRule"
    // InternalDataDescriptionLanguage.g:3215:1: ruleMultiplyDivideModuloOperatorRule returns [Enumerator current=null] : ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) ) ;
    public final Enumerator ruleMultiplyDivideModuloOperatorRule() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;
        Token enumLiteral_2=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:3221:2: ( ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) ) )
            // InternalDataDescriptionLanguage.g:3222:2: ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) )
            {
            // InternalDataDescriptionLanguage.g:3222:2: ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) )
            int alt55=3;
            switch ( input.LA(1) ) {
            case 64:
                {
                alt55=1;
                }
                break;
            case 65:
                {
                alt55=2;
                }
                break;
            case 66:
                {
                alt55=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 55, 0, input);

                throw nvae;
            }

            switch (alt55) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3223:3: (enumLiteral_0= '*' )
                    {
                    // InternalDataDescriptionLanguage.g:3223:3: (enumLiteral_0= '*' )
                    // InternalDataDescriptionLanguage.g:3224:4: enumLiteral_0= '*'
                    {
                    enumLiteral_0=(Token)match(input,64,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getMultiplyEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getMultiplyEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:3231:3: (enumLiteral_1= '/' )
                    {
                    // InternalDataDescriptionLanguage.g:3231:3: (enumLiteral_1= '/' )
                    // InternalDataDescriptionLanguage.g:3232:4: enumLiteral_1= '/'
                    {
                    enumLiteral_1=(Token)match(input,65,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getDivideEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getDivideEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDataDescriptionLanguage.g:3239:3: (enumLiteral_2= '%' )
                    {
                    // InternalDataDescriptionLanguage.g:3239:3: (enumLiteral_2= '%' )
                    // InternalDataDescriptionLanguage.g:3240:4: enumLiteral_2= '%'
                    {
                    enumLiteral_2=(Token)match(input,66,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getModuloEnumLiteralDeclaration_2().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_2, grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getModuloEnumLiteralDeclaration_2());
                      			
                    }

                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleMultiplyDivideModuloOperatorRule"


    // $ANTLR start "ruleEnumScale"
    // InternalDataDescriptionLanguage.g:3250:1: ruleEnumScale returns [Enumerator current=null] : ( (enumLiteral_0= 'nominal' ) | (enumLiteral_1= 'ordinal' ) ) ;
    public final Enumerator ruleEnumScale() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;


        	enterRule();

        try {
            // InternalDataDescriptionLanguage.g:3256:2: ( ( (enumLiteral_0= 'nominal' ) | (enumLiteral_1= 'ordinal' ) ) )
            // InternalDataDescriptionLanguage.g:3257:2: ( (enumLiteral_0= 'nominal' ) | (enumLiteral_1= 'ordinal' ) )
            {
            // InternalDataDescriptionLanguage.g:3257:2: ( (enumLiteral_0= 'nominal' ) | (enumLiteral_1= 'ordinal' ) )
            int alt56=2;
            int LA56_0 = input.LA(1);

            if ( (LA56_0==52) ) {
                alt56=1;
            }
            else if ( (LA56_0==53) ) {
                alt56=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 56, 0, input);

                throw nvae;
            }
            switch (alt56) {
                case 1 :
                    // InternalDataDescriptionLanguage.g:3258:3: (enumLiteral_0= 'nominal' )
                    {
                    // InternalDataDescriptionLanguage.g:3258:3: (enumLiteral_0= 'nominal' )
                    // InternalDataDescriptionLanguage.g:3259:4: enumLiteral_0= 'nominal'
                    {
                    enumLiteral_0=(Token)match(input,52,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getEnumScaleAccess().getNominalEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getEnumScaleAccess().getNominalEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDataDescriptionLanguage.g:3266:3: (enumLiteral_1= 'ordinal' )
                    {
                    // InternalDataDescriptionLanguage.g:3266:3: (enumLiteral_1= 'ordinal' )
                    // InternalDataDescriptionLanguage.g:3267:4: enumLiteral_1= 'ordinal'
                    {
                    enumLiteral_1=(Token)match(input,53,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getEnumScaleAccess().getOrdinalEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getEnumScaleAccess().getOrdinalEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleEnumScale"

    // $ANTLR start synpred8_InternalDataDescriptionLanguage
    public final void synpred8_InternalDataDescriptionLanguage_fragment() throws RecognitionException {   
        EObject this_BaseDataTypeTypeDefinitionRule_0 = null;


        // InternalDataDescriptionLanguage.g:249:3: (this_BaseDataTypeTypeDefinitionRule_0= ruleBaseDataTypeTypeDefinitionRule )
        // InternalDataDescriptionLanguage.g:249:3: this_BaseDataTypeTypeDefinitionRule_0= ruleBaseDataTypeTypeDefinitionRule
        {
        if ( state.backtracking==0 ) {

          			/* */
          		
        }
        pushFollow(FOLLOW_2);
        this_BaseDataTypeTypeDefinitionRule_0=ruleBaseDataTypeTypeDefinitionRule();

        state._fsp--;
        if (state.failed) return ;

        }
    }
    // $ANTLR end synpred8_InternalDataDescriptionLanguage

    // $ANTLR start synpred10_InternalDataDescriptionLanguage
    public final void synpred10_InternalDataDescriptionLanguage_fragment() throws RecognitionException {   
        EObject this_TypedBaseDataDescriptionRule_0 = null;


        // InternalDataDescriptionLanguage.g:375:3: (this_TypedBaseDataDescriptionRule_0= ruleTypedBaseDataDescriptionRule )
        // InternalDataDescriptionLanguage.g:375:3: this_TypedBaseDataDescriptionRule_0= ruleTypedBaseDataDescriptionRule
        {
        if ( state.backtracking==0 ) {

          			/* */
          		
        }
        pushFollow(FOLLOW_2);
        this_TypedBaseDataDescriptionRule_0=ruleTypedBaseDataDescriptionRule();

        state._fsp--;
        if (state.failed) return ;

        }
    }
    // $ANTLR end synpred10_InternalDataDescriptionLanguage

    // $ANTLR start synpred11_InternalDataDescriptionLanguage
    public final void synpred11_InternalDataDescriptionLanguage_fragment() throws RecognitionException {   
        EObject this_UntypedBaseDataDescriptionRule_1 = null;


        // InternalDataDescriptionLanguage.g:387:3: (this_UntypedBaseDataDescriptionRule_1= ruleUntypedBaseDataDescriptionRule )
        // InternalDataDescriptionLanguage.g:387:3: this_UntypedBaseDataDescriptionRule_1= ruleUntypedBaseDataDescriptionRule
        {
        if ( state.backtracking==0 ) {

          			/* */
          		
        }
        pushFollow(FOLLOW_2);
        this_UntypedBaseDataDescriptionRule_1=ruleUntypedBaseDataDescriptionRule();

        state._fsp--;
        if (state.failed) return ;

        }
    }
    // $ANTLR end synpred11_InternalDataDescriptionLanguage

    // $ANTLR start synpred12_InternalDataDescriptionLanguage
    public final void synpred12_InternalDataDescriptionLanguage_fragment() throws RecognitionException {   
        EObject this_EnumDataDescriptionRule_2 = null;


        // InternalDataDescriptionLanguage.g:399:3: (this_EnumDataDescriptionRule_2= ruleEnumDataDescriptionRule )
        // InternalDataDescriptionLanguage.g:399:3: this_EnumDataDescriptionRule_2= ruleEnumDataDescriptionRule
        {
        if ( state.backtracking==0 ) {

          			/* */
          		
        }
        pushFollow(FOLLOW_2);
        this_EnumDataDescriptionRule_2=ruleEnumDataDescriptionRule();

        state._fsp--;
        if (state.failed) return ;

        }
    }
    // $ANTLR end synpred12_InternalDataDescriptionLanguage

    // Delegated rules

    public final boolean synpred12_InternalDataDescriptionLanguage() {
        state.backtracking++;
        int start = input.mark();
        try {
            synpred12_InternalDataDescriptionLanguage_fragment(); // can never throw exception
        } catch (RecognitionException re) {
            System.err.println("impossible: "+re);
        }
        boolean success = !state.failed;
        input.rewind(start);
        state.backtracking--;
        state.failed=false;
        return success;
    }
    public final boolean synpred8_InternalDataDescriptionLanguage() {
        state.backtracking++;
        int start = input.mark();
        try {
            synpred8_InternalDataDescriptionLanguage_fragment(); // can never throw exception
        } catch (RecognitionException re) {
            System.err.println("impossible: "+re);
        }
        boolean success = !state.failed;
        input.rewind(start);
        state.backtracking--;
        state.failed=false;
        return success;
    }
    public final boolean synpred11_InternalDataDescriptionLanguage() {
        state.backtracking++;
        int start = input.mark();
        try {
            synpred11_InternalDataDescriptionLanguage_fragment(); // can never throw exception
        } catch (RecognitionException re) {
            System.err.println("impossible: "+re);
        }
        boolean success = !state.failed;
        input.rewind(start);
        state.backtracking--;
        state.failed=false;
        return success;
    }
    public final boolean synpred10_InternalDataDescriptionLanguage() {
        state.backtracking++;
        int start = input.mark();
        try {
            synpred10_InternalDataDescriptionLanguage_fragment(); // can never throw exception
        } catch (RecognitionException re) {
            System.err.println("impossible: "+re);
        }
        boolean success = !state.failed;
        input.rewind(start);
        state.backtracking--;
        state.failed=false;
        return success;
    }


    protected DFA10 dfa10 = new DFA10(this);
    protected DFA32 dfa32 = new DFA32(this);
    static final String dfa_1s = "\16\uffff";
    static final String dfa_2s = "\1\23\5\0\4\uffff\1\0\3\uffff";
    static final String dfa_3s = "\1\67\5\0\4\uffff\1\0\3\uffff";
    static final String dfa_4s = "\6\uffff\1\2\4\uffff\1\1\1\3\1\4";
    static final String dfa_5s = "\1\uffff\1\0\1\1\1\2\1\3\1\4\4\uffff\1\5\3\uffff}>";
    static final String[] dfa_6s = {
            "\1\12\30\uffff\1\1\3\uffff\1\2\1\3\1\4\1\5\4\6",
            "\1\uffff",
            "\1\uffff",
            "\1\uffff",
            "\1\uffff",
            "\1\uffff",
            "",
            "",
            "",
            "",
            "\1\uffff",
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

    class DFA10 extends DFA {

        public DFA10(BaseRecognizer recognizer) {
            this.recognizer = recognizer;
            this.decisionNumber = 10;
            this.eot = dfa_1;
            this.eof = dfa_1;
            this.min = dfa_2;
            this.max = dfa_3;
            this.accept = dfa_4;
            this.special = dfa_5;
            this.transition = dfa_6;
        }
        public String getDescription() {
            return "374:2: (this_TypedBaseDataDescriptionRule_0= ruleTypedBaseDataDescriptionRule | this_UntypedBaseDataDescriptionRule_1= ruleUntypedBaseDataDescriptionRule | this_EnumDataDescriptionRule_2= ruleEnumDataDescriptionRule | this_StructuredDataDescriptionRule_3= ruleStructuredDataDescriptionRule )";
        }
        public int specialStateTransition(int s, IntStream _input) throws NoViableAltException {
            TokenStream input = (TokenStream)_input;
        	int _s = s;
            switch ( s ) {
                    case 0 : 
                        int LA10_1 = input.LA(1);

                         
                        int index10_1 = input.index();
                        input.rewind();
                        s = -1;
                        if ( (synpred10_InternalDataDescriptionLanguage()) ) {s = 11;}

                        else if ( (synpred11_InternalDataDescriptionLanguage()) ) {s = 6;}

                        else if ( (synpred12_InternalDataDescriptionLanguage()) ) {s = 12;}

                        else if ( (true) ) {s = 13;}

                         
                        input.seek(index10_1);
                        if ( s>=0 ) return s;
                        break;
                    case 1 : 
                        int LA10_2 = input.LA(1);

                         
                        int index10_2 = input.index();
                        input.rewind();
                        s = -1;
                        if ( (synpred10_InternalDataDescriptionLanguage()) ) {s = 11;}

                        else if ( (synpred11_InternalDataDescriptionLanguage()) ) {s = 6;}

                         
                        input.seek(index10_2);
                        if ( s>=0 ) return s;
                        break;
                    case 2 : 
                        int LA10_3 = input.LA(1);

                         
                        int index10_3 = input.index();
                        input.rewind();
                        s = -1;
                        if ( (synpred10_InternalDataDescriptionLanguage()) ) {s = 11;}

                        else if ( (synpred11_InternalDataDescriptionLanguage()) ) {s = 6;}

                         
                        input.seek(index10_3);
                        if ( s>=0 ) return s;
                        break;
                    case 3 : 
                        int LA10_4 = input.LA(1);

                         
                        int index10_4 = input.index();
                        input.rewind();
                        s = -1;
                        if ( (synpred10_InternalDataDescriptionLanguage()) ) {s = 11;}

                        else if ( (synpred11_InternalDataDescriptionLanguage()) ) {s = 6;}

                         
                        input.seek(index10_4);
                        if ( s>=0 ) return s;
                        break;
                    case 4 : 
                        int LA10_5 = input.LA(1);

                         
                        int index10_5 = input.index();
                        input.rewind();
                        s = -1;
                        if ( (synpred10_InternalDataDescriptionLanguage()) ) {s = 11;}

                        else if ( (synpred11_InternalDataDescriptionLanguage()) ) {s = 6;}

                         
                        input.seek(index10_5);
                        if ( s>=0 ) return s;
                        break;
                    case 5 : 
                        int LA10_10 = input.LA(1);

                         
                        int index10_10 = input.index();
                        input.rewind();
                        s = -1;
                        if ( (synpred12_InternalDataDescriptionLanguage()) ) {s = 12;}

                        else if ( (true) ) {s = 13;}

                         
                        input.seek(index10_10);
                        if ( s>=0 ) return s;
                        break;
            }
            if (state.backtracking>0) {state.failed=true; return -1;}
            NoViableAltException nvae =
                new NoViableAltException(getDescription(), 10, _s, input);
            error(nvae);
            throw nvae;
        }
    }
    static final String dfa_7s = "\14\uffff";
    static final String dfa_8s = "\2\uffff\2\7\6\uffff\2\7";
    static final String dfa_9s = "\1\4\1\uffff\2\20\4\uffff\1\7\1\uffff\2\20";
    static final String dfa_10s = "\1\53\1\uffff\2\102\4\uffff\1\10\1\uffff\2\102";
    static final String dfa_11s = "\1\uffff\1\1\2\uffff\1\3\1\4\1\5\1\6\1\uffff\1\2\2\uffff";
    static final String dfa_12s = "\14\uffff}>";
    static final String[] dfa_13s = {
            "\3\4\1\3\1\2\12\uffff\1\7\5\uffff\1\7\5\uffff\1\5\1\uffff\1\1\2\uffff\1\6\1\7\4\uffff\2\4",
            "",
            "\1\4\4\uffff\1\7\4\uffff\3\7\1\uffff\1\7\1\11\1\7\1\uffff\2\7\2\uffff\1\10\21\uffff\13\7",
            "\1\4\4\uffff\1\7\4\uffff\3\7\1\uffff\1\7\1\11\1\7\1\uffff\2\7\2\uffff\1\10\21\uffff\13\7",
            "",
            "",
            "",
            "",
            "\1\13\1\12",
            "",
            "\1\4\4\uffff\1\7\4\uffff\3\7\1\uffff\1\7\1\11\1\7\1\uffff\2\7\2\uffff\1\10\21\uffff\13\7",
            "\1\4\4\uffff\1\7\4\uffff\3\7\1\uffff\1\7\1\11\1\7\1\uffff\2\7\2\uffff\1\10\21\uffff\13\7"
    };

    static final short[] dfa_7 = DFA.unpackEncodedString(dfa_7s);
    static final short[] dfa_8 = DFA.unpackEncodedString(dfa_8s);
    static final char[] dfa_9 = DFA.unpackEncodedStringToUnsignedChars(dfa_9s);
    static final char[] dfa_10 = DFA.unpackEncodedStringToUnsignedChars(dfa_10s);
    static final short[] dfa_11 = DFA.unpackEncodedString(dfa_11s);
    static final short[] dfa_12 = DFA.unpackEncodedString(dfa_12s);
    static final short[][] dfa_13 = unpackEncodedStringArray(dfa_13s);

    class DFA32 extends DFA {

        public DFA32(BaseRecognizer recognizer) {
            this.recognizer = recognizer;
            this.decisionNumber = 32;
            this.eot = dfa_7;
            this.eof = dfa_8;
            this.min = dfa_9;
            this.max = dfa_10;
            this.accept = dfa_11;
            this.special = dfa_12;
            this.transition = dfa_13;
        }
        public String getDescription() {
            return "1576:2: (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule )";
        }
    }
 

    public static final BitSet FOLLOW_1 = new BitSet(new long[]{0x0000000000000000L});
    public static final BitSet FOLLOW_2 = new BitSet(new long[]{0x0000000000000002L});
    public static final BitSet FOLLOW_3 = new BitSet(new long[]{0x0000400000008000L});
    public static final BitSet FOLLOW_4 = new BitSet(new long[]{0x0000000000000180L});
    public static final BitSet FOLLOW_5 = new BitSet(new long[]{0x0000000000010000L});
    public static final BitSet FOLLOW_6 = new BitSet(new long[]{0x00000000005A0000L});
    public static final BitSet FOLLOW_7 = new BitSet(new long[]{0x0000000000040000L});
    public static final BitSet FOLLOW_8 = new BitSet(new long[]{0x00F0100000580000L});
    public static final BitSet FOLLOW_9 = new BitSet(new long[]{0x00FF100000580000L});
    public static final BitSet FOLLOW_10 = new BitSet(new long[]{0x0000000000400180L});
    public static final BitSet FOLLOW_11 = new BitSet(new long[]{0x0000000000200000L});
    public static final BitSet FOLLOW_12 = new BitSet(new long[]{0x00F0100000000000L});
    public static final BitSet FOLLOW_13 = new BitSet(new long[]{0x0000000000800000L});
    public static final BitSet FOLLOW_14 = new BitSet(new long[]{0x000F100000000000L});
    public static final BitSet FOLLOW_15 = new BitSet(new long[]{0x0000000000080000L});
    public static final BitSet FOLLOW_16 = new BitSet(new long[]{0x0000000001000000L});
    public static final BitSet FOLLOW_17 = new BitSet(new long[]{0x00FF100000000000L});
    public static final BitSet FOLLOW_18 = new BitSet(new long[]{0x0000100000080000L});
    public static final BitSet FOLLOW_19 = new BitSet(new long[]{0x0000200000000000L});
    public static final BitSet FOLLOW_20 = new BitSet(new long[]{0x0000000002000000L});
    public static final BitSet FOLLOW_21 = new BitSet(new long[]{0x0000000004000002L});
    public static final BitSet FOLLOW_22 = new BitSet(new long[]{0xC0000C32A20801F0L});
    public static final BitSet FOLLOW_23 = new BitSet(new long[]{0x0000000008000002L});
    public static final BitSet FOLLOW_24 = new BitSet(new long[]{0x0000000010000002L});
    public static final BitSet FOLLOW_25 = new BitSet(new long[]{0xC0000C32820801F0L});
    public static final BitSet FOLLOW_26 = new BitSet(new long[]{0x3F00000000000002L});
    public static final BitSet FOLLOW_27 = new BitSet(new long[]{0xC0000C32820801F2L});
    public static final BitSet FOLLOW_28 = new BitSet(new long[]{0x0000000000000002L,0x0000000000000007L});
    public static final BitSet FOLLOW_29 = new BitSet(new long[]{0x0000000040000002L});
    public static final BitSet FOLLOW_30 = new BitSet(new long[]{0x0000000100000000L});
    public static final BitSet FOLLOW_31 = new BitSet(new long[]{0xC0000C3AA20801F0L});
    public static final BitSet FOLLOW_32 = new BitSet(new long[]{0x0000000C00000000L});
    public static final BitSet FOLLOW_33 = new BitSet(new long[]{0x0000000000000010L});
    public static final BitSet FOLLOW_34 = new BitSet(new long[]{0x0000000080000000L});
    public static final BitSet FOLLOW_35 = new BitSet(new long[]{0xC0000C33A20801F0L});
    public static final BitSet FOLLOW_36 = new BitSet(new long[]{0x0000000500000000L});
    public static final BitSet FOLLOW_37 = new BitSet(new long[]{0x0000004000000000L});
    public static final BitSet FOLLOW_38 = new BitSet(new long[]{0x0000004000000002L});
    public static final BitSet FOLLOW_39 = new BitSet(new long[]{0x0000008000000000L});
    public static final BitSet FOLLOW_40 = new BitSet(new long[]{0x0000030000000082L});
    public static final BitSet FOLLOW_41 = new BitSet(new long[]{0x00000C00000001F0L});
    public static final BitSet FOLLOW_42 = new BitSet(new long[]{0x0000800000000000L});
    public static final BitSet FOLLOW_43 = new BitSet(new long[]{0x0000000000000100L});

}