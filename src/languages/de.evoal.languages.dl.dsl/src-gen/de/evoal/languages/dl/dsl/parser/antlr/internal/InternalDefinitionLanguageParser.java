package de.evoal.languages.dl.dsl.parser.antlr.internal;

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
import de.evoal.languages.dl.dsl.services.DefinitionLanguageGrammarAccess;



import org.antlr.runtime.*;
import java.util.Stack;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
@SuppressWarnings("all")
public class InternalDefinitionLanguageParser extends AbstractInternalAntlrParser {
    public static final String[] tokenNames = new String[] {
        "<invalid>", "<EOR>", "<DOWN>", "<UP>", "RULE_STRING", "RULE_DOUBLE", "RULE_INT", "RULE_ID", "RULE_QUOTED_ID", "RULE_DIGIT", "RULE_EXPONENT", "RULE_ML_COMMENT", "RULE_SL_COMMENT", "RULE_WS", "RULE_ANY_OTHER", "'module'", "'{'", "'}'", "'abstract'", "'type'", "'extends'", "':'", "'optional'", "':='", "';'", "'enum'", "'instance'", "'literal'", "'data'", "'path'", "'string'", "'expression'", "'int'", "'real'", "'boolean'", "'void'", "'array'", "'def'", "'('", "','", "')'", "'const'", "'OR'", "'XOR'", "'AND'", "'!'", "'^'", "'['", "']'", "'self'", "'.'", "'\\u00B5'", "'\\u03BC'", "'true'", "'false'", "'@'", "'import'", "'from'", "'>'", "'>='", "'='", "'!='", "'<='", "'<'", "'+'", "'-'", "'*'", "'/'", "'%'", "'nominal'", "'ordinal'", "'cardinal'", "'quotient'"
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
    public static final int T__67=67;
    public static final int T__24=24;
    public static final int T__68=68;
    public static final int T__25=25;
    public static final int T__69=69;
    public static final int T__62=62;
    public static final int T__63=63;
    public static final int T__20=20;
    public static final int T__64=64;
    public static final int T__21=21;
    public static final int T__65=65;
    public static final int T__70=70;
    public static final int T__71=71;
    public static final int T__72=72;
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


        public InternalDefinitionLanguageParser(TokenStream input) {
            this(input, new RecognizerSharedState());
        }
        public InternalDefinitionLanguageParser(TokenStream input, RecognizerSharedState state) {
            super(input, state);
             
        }
        

    public String[] getTokenNames() { return InternalDefinitionLanguageParser.tokenNames; }
    public String getGrammarFileName() { return "InternalDefinitionLanguage.g"; }



    /*
      This grammar contains a lot of empty actions to work around a bug in ANTLR.
      Otherwise the ANTLR tool will create synpreds that cannot be compiled in some rare cases.
    */

     	private DefinitionLanguageGrammarAccess grammarAccess;

        public InternalDefinitionLanguageParser(TokenStream input, DefinitionLanguageGrammarAccess grammarAccess) {
            this(input);
            this.grammarAccess = grammarAccess;
            registerRules(grammarAccess.getGrammar());
        }

        @Override
        protected String getFirstRuleName() {
        	return "DefinitionModelRule";
       	}

       	@Override
       	protected DefinitionLanguageGrammarAccess getGrammarAccess() {
       		return grammarAccess;
       	}




    // $ANTLR start "entryRuleDefinitionModelRule"
    // InternalDefinitionLanguage.g:72:1: entryRuleDefinitionModelRule returns [EObject current=null] : iv_ruleDefinitionModelRule= ruleDefinitionModelRule EOF ;
    public final EObject entryRuleDefinitionModelRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleDefinitionModelRule = null;


        try {
            // InternalDefinitionLanguage.g:72:60: (iv_ruleDefinitionModelRule= ruleDefinitionModelRule EOF )
            // InternalDefinitionLanguage.g:73:2: iv_ruleDefinitionModelRule= ruleDefinitionModelRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getDefinitionModelRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleDefinitionModelRule=ruleDefinitionModelRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleDefinitionModelRule; 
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
    // $ANTLR end "entryRuleDefinitionModelRule"


    // $ANTLR start "ruleDefinitionModelRule"
    // InternalDefinitionLanguage.g:79:1: ruleDefinitionModelRule returns [EObject current=null] : ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( ( (lv_enums_4_0= ruleEnumTypeDefinitionRule ) ) | ( (lv_types_5_0= ruleClassDefinitionRule ) ) | ( (lv_functions_6_0= ruleFunctionDefinitionRule ) ) | ( (lv_constants_7_0= ruleConstantDefinitionRule ) ) )* otherlv_8= '}' ) ;
    public final EObject ruleDefinitionModelRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_8=null;
        EObject lv_imports_0_0 = null;

        AntlrDatatypeRuleToken lv_name_2_0 = null;

        EObject lv_enums_4_0 = null;

        EObject lv_types_5_0 = null;

        EObject lv_functions_6_0 = null;

        EObject lv_constants_7_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:85:2: ( ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( ( (lv_enums_4_0= ruleEnumTypeDefinitionRule ) ) | ( (lv_types_5_0= ruleClassDefinitionRule ) ) | ( (lv_functions_6_0= ruleFunctionDefinitionRule ) ) | ( (lv_constants_7_0= ruleConstantDefinitionRule ) ) )* otherlv_8= '}' ) )
            // InternalDefinitionLanguage.g:86:2: ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( ( (lv_enums_4_0= ruleEnumTypeDefinitionRule ) ) | ( (lv_types_5_0= ruleClassDefinitionRule ) ) | ( (lv_functions_6_0= ruleFunctionDefinitionRule ) ) | ( (lv_constants_7_0= ruleConstantDefinitionRule ) ) )* otherlv_8= '}' )
            {
            // InternalDefinitionLanguage.g:86:2: ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( ( (lv_enums_4_0= ruleEnumTypeDefinitionRule ) ) | ( (lv_types_5_0= ruleClassDefinitionRule ) ) | ( (lv_functions_6_0= ruleFunctionDefinitionRule ) ) | ( (lv_constants_7_0= ruleConstantDefinitionRule ) ) )* otherlv_8= '}' )
            // InternalDefinitionLanguage.g:87:3: ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( ( (lv_enums_4_0= ruleEnumTypeDefinitionRule ) ) | ( (lv_types_5_0= ruleClassDefinitionRule ) ) | ( (lv_functions_6_0= ruleFunctionDefinitionRule ) ) | ( (lv_constants_7_0= ruleConstantDefinitionRule ) ) )* otherlv_8= '}'
            {
            // InternalDefinitionLanguage.g:87:3: ( (lv_imports_0_0= ruleImportRule ) )*
            loop1:
            do {
                int alt1=2;
                int LA1_0 = input.LA(1);

                if ( (LA1_0==56) ) {
                    alt1=1;
                }


                switch (alt1) {
            	case 1 :
            	    // InternalDefinitionLanguage.g:88:4: (lv_imports_0_0= ruleImportRule )
            	    {
            	    // InternalDefinitionLanguage.g:88:4: (lv_imports_0_0= ruleImportRule )
            	    // InternalDefinitionLanguage.g:89:5: lv_imports_0_0= ruleImportRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getDefinitionModelRuleAccess().getImportsImportRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_3);
            	    lv_imports_0_0=ruleImportRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getDefinitionModelRuleRule());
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

              			newLeafNode(otherlv_1, grammarAccess.getDefinitionModelRuleAccess().getModuleKeyword_1());
              		
            }
            // InternalDefinitionLanguage.g:110:3: ( (lv_name_2_0= ruleQualifiedName ) )
            // InternalDefinitionLanguage.g:111:4: (lv_name_2_0= ruleQualifiedName )
            {
            // InternalDefinitionLanguage.g:111:4: (lv_name_2_0= ruleQualifiedName )
            // InternalDefinitionLanguage.g:112:5: lv_name_2_0= ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getDefinitionModelRuleAccess().getNameQualifiedNameParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_5);
            lv_name_2_0=ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getDefinitionModelRuleRule());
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

              			newLeafNode(otherlv_3, grammarAccess.getDefinitionModelRuleAccess().getLeftCurlyBracketKeyword_3());
              		
            }
            // InternalDefinitionLanguage.g:133:3: ( ( (lv_enums_4_0= ruleEnumTypeDefinitionRule ) ) | ( (lv_types_5_0= ruleClassDefinitionRule ) ) | ( (lv_functions_6_0= ruleFunctionDefinitionRule ) ) | ( (lv_constants_7_0= ruleConstantDefinitionRule ) ) )*
            loop2:
            do {
                int alt2=5;
                alt2 = dfa2.predict(input);
                switch (alt2) {
            	case 1 :
            	    // InternalDefinitionLanguage.g:134:4: ( (lv_enums_4_0= ruleEnumTypeDefinitionRule ) )
            	    {
            	    // InternalDefinitionLanguage.g:134:4: ( (lv_enums_4_0= ruleEnumTypeDefinitionRule ) )
            	    // InternalDefinitionLanguage.g:135:5: (lv_enums_4_0= ruleEnumTypeDefinitionRule )
            	    {
            	    // InternalDefinitionLanguage.g:135:5: (lv_enums_4_0= ruleEnumTypeDefinitionRule )
            	    // InternalDefinitionLanguage.g:136:6: lv_enums_4_0= ruleEnumTypeDefinitionRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      						newCompositeNode(grammarAccess.getDefinitionModelRuleAccess().getEnumsEnumTypeDefinitionRuleParserRuleCall_4_0_0());
            	      					
            	    }
            	    pushFollow(FOLLOW_6);
            	    lv_enums_4_0=ruleEnumTypeDefinitionRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      						if (current==null) {
            	      							current = createModelElementForParent(grammarAccess.getDefinitionModelRuleRule());
            	      						}
            	      						add(
            	      							current,
            	      							"enums",
            	      							lv_enums_4_0,
            	      							"de.evoal.languages.base.dsl.BaseLanguage.EnumTypeDefinitionRule");
            	      						afterParserOrEnumRuleCall();
            	      					
            	    }

            	    }


            	    }


            	    }
            	    break;
            	case 2 :
            	    // InternalDefinitionLanguage.g:154:4: ( (lv_types_5_0= ruleClassDefinitionRule ) )
            	    {
            	    // InternalDefinitionLanguage.g:154:4: ( (lv_types_5_0= ruleClassDefinitionRule ) )
            	    // InternalDefinitionLanguage.g:155:5: (lv_types_5_0= ruleClassDefinitionRule )
            	    {
            	    // InternalDefinitionLanguage.g:155:5: (lv_types_5_0= ruleClassDefinitionRule )
            	    // InternalDefinitionLanguage.g:156:6: lv_types_5_0= ruleClassDefinitionRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      						newCompositeNode(grammarAccess.getDefinitionModelRuleAccess().getTypesClassDefinitionRuleParserRuleCall_4_1_0());
            	      					
            	    }
            	    pushFollow(FOLLOW_6);
            	    lv_types_5_0=ruleClassDefinitionRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      						if (current==null) {
            	      							current = createModelElementForParent(grammarAccess.getDefinitionModelRuleRule());
            	      						}
            	      						add(
            	      							current,
            	      							"types",
            	      							lv_types_5_0,
            	      							"de.evoal.languages.dl.dsl.DefinitionLanguage.ClassDefinitionRule");
            	      						afterParserOrEnumRuleCall();
            	      					
            	    }

            	    }


            	    }


            	    }
            	    break;
            	case 3 :
            	    // InternalDefinitionLanguage.g:174:4: ( (lv_functions_6_0= ruleFunctionDefinitionRule ) )
            	    {
            	    // InternalDefinitionLanguage.g:174:4: ( (lv_functions_6_0= ruleFunctionDefinitionRule ) )
            	    // InternalDefinitionLanguage.g:175:5: (lv_functions_6_0= ruleFunctionDefinitionRule )
            	    {
            	    // InternalDefinitionLanguage.g:175:5: (lv_functions_6_0= ruleFunctionDefinitionRule )
            	    // InternalDefinitionLanguage.g:176:6: lv_functions_6_0= ruleFunctionDefinitionRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      						newCompositeNode(grammarAccess.getDefinitionModelRuleAccess().getFunctionsFunctionDefinitionRuleParserRuleCall_4_2_0());
            	      					
            	    }
            	    pushFollow(FOLLOW_6);
            	    lv_functions_6_0=ruleFunctionDefinitionRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      						if (current==null) {
            	      							current = createModelElementForParent(grammarAccess.getDefinitionModelRuleRule());
            	      						}
            	      						add(
            	      							current,
            	      							"functions",
            	      							lv_functions_6_0,
            	      							"de.evoal.languages.dl.dsl.DefinitionLanguage.FunctionDefinitionRule");
            	      						afterParserOrEnumRuleCall();
            	      					
            	    }

            	    }


            	    }


            	    }
            	    break;
            	case 4 :
            	    // InternalDefinitionLanguage.g:194:4: ( (lv_constants_7_0= ruleConstantDefinitionRule ) )
            	    {
            	    // InternalDefinitionLanguage.g:194:4: ( (lv_constants_7_0= ruleConstantDefinitionRule ) )
            	    // InternalDefinitionLanguage.g:195:5: (lv_constants_7_0= ruleConstantDefinitionRule )
            	    {
            	    // InternalDefinitionLanguage.g:195:5: (lv_constants_7_0= ruleConstantDefinitionRule )
            	    // InternalDefinitionLanguage.g:196:6: lv_constants_7_0= ruleConstantDefinitionRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      						newCompositeNode(grammarAccess.getDefinitionModelRuleAccess().getConstantsConstantDefinitionRuleParserRuleCall_4_3_0());
            	      					
            	    }
            	    pushFollow(FOLLOW_6);
            	    lv_constants_7_0=ruleConstantDefinitionRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      						if (current==null) {
            	      							current = createModelElementForParent(grammarAccess.getDefinitionModelRuleRule());
            	      						}
            	      						add(
            	      							current,
            	      							"constants",
            	      							lv_constants_7_0,
            	      							"de.evoal.languages.dl.dsl.DefinitionLanguage.ConstantDefinitionRule");
            	      						afterParserOrEnumRuleCall();
            	      					
            	    }

            	    }


            	    }


            	    }
            	    break;

            	default :
            	    break loop2;
                }
            } while (true);

            otherlv_8=(Token)match(input,17,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_8, grammarAccess.getDefinitionModelRuleAccess().getRightCurlyBracketKeyword_5());
              		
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
    // $ANTLR end "ruleDefinitionModelRule"


    // $ANTLR start "entryRuleClassDefinitionRule"
    // InternalDefinitionLanguage.g:222:1: entryRuleClassDefinitionRule returns [EObject current=null] : iv_ruleClassDefinitionRule= ruleClassDefinitionRule EOF ;
    public final EObject entryRuleClassDefinitionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleClassDefinitionRule = null;


        try {
            // InternalDefinitionLanguage.g:222:60: (iv_ruleClassDefinitionRule= ruleClassDefinitionRule EOF )
            // InternalDefinitionLanguage.g:223:2: iv_ruleClassDefinitionRule= ruleClassDefinitionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getClassDefinitionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleClassDefinitionRule=ruleClassDefinitionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleClassDefinitionRule; 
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
    // $ANTLR end "entryRuleClassDefinitionRule"


    // $ANTLR start "ruleClassDefinitionRule"
    // InternalDefinitionLanguage.g:229:1: ruleClassDefinitionRule returns [EObject current=null] : ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_abstract_1_0= 'abstract' ) )? otherlv_2= 'type' ( (lv_name_3_0= ruleStringOrId ) ) (otherlv_4= 'extends' ( ( ruleQualifiedName ) ) )? otherlv_6= '{' ( (lv_attributes_7_0= ruleAttributeDefinitionRule ) )* otherlv_8= '}' ) ;
    public final EObject ruleClassDefinitionRule() throws RecognitionException {
        EObject current = null;

        Token lv_abstract_1_0=null;
        Token otherlv_2=null;
        Token otherlv_4=null;
        Token otherlv_6=null;
        Token otherlv_8=null;
        EObject lv_constraints_0_0 = null;

        AntlrDatatypeRuleToken lv_name_3_0 = null;

        EObject lv_attributes_7_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:235:2: ( ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_abstract_1_0= 'abstract' ) )? otherlv_2= 'type' ( (lv_name_3_0= ruleStringOrId ) ) (otherlv_4= 'extends' ( ( ruleQualifiedName ) ) )? otherlv_6= '{' ( (lv_attributes_7_0= ruleAttributeDefinitionRule ) )* otherlv_8= '}' ) )
            // InternalDefinitionLanguage.g:236:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_abstract_1_0= 'abstract' ) )? otherlv_2= 'type' ( (lv_name_3_0= ruleStringOrId ) ) (otherlv_4= 'extends' ( ( ruleQualifiedName ) ) )? otherlv_6= '{' ( (lv_attributes_7_0= ruleAttributeDefinitionRule ) )* otherlv_8= '}' )
            {
            // InternalDefinitionLanguage.g:236:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_abstract_1_0= 'abstract' ) )? otherlv_2= 'type' ( (lv_name_3_0= ruleStringOrId ) ) (otherlv_4= 'extends' ( ( ruleQualifiedName ) ) )? otherlv_6= '{' ( (lv_attributes_7_0= ruleAttributeDefinitionRule ) )* otherlv_8= '}' )
            // InternalDefinitionLanguage.g:237:3: ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_abstract_1_0= 'abstract' ) )? otherlv_2= 'type' ( (lv_name_3_0= ruleStringOrId ) ) (otherlv_4= 'extends' ( ( ruleQualifiedName ) ) )? otherlv_6= '{' ( (lv_attributes_7_0= ruleAttributeDefinitionRule ) )* otherlv_8= '}'
            {
            // InternalDefinitionLanguage.g:237:3: ( (lv_constraints_0_0= ruleConstraintRule ) )*
            loop3:
            do {
                int alt3=2;
                int LA3_0 = input.LA(1);

                if ( (LA3_0==55) ) {
                    alt3=1;
                }


                switch (alt3) {
            	case 1 :
            	    // InternalDefinitionLanguage.g:238:4: (lv_constraints_0_0= ruleConstraintRule )
            	    {
            	    // InternalDefinitionLanguage.g:238:4: (lv_constraints_0_0= ruleConstraintRule )
            	    // InternalDefinitionLanguage.g:239:5: lv_constraints_0_0= ruleConstraintRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getClassDefinitionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_7);
            	    lv_constraints_0_0=ruleConstraintRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getClassDefinitionRuleRule());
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
            	    break loop3;
                }
            } while (true);

            // InternalDefinitionLanguage.g:256:3: ( (lv_abstract_1_0= 'abstract' ) )?
            int alt4=2;
            int LA4_0 = input.LA(1);

            if ( (LA4_0==18) ) {
                alt4=1;
            }
            switch (alt4) {
                case 1 :
                    // InternalDefinitionLanguage.g:257:4: (lv_abstract_1_0= 'abstract' )
                    {
                    // InternalDefinitionLanguage.g:257:4: (lv_abstract_1_0= 'abstract' )
                    // InternalDefinitionLanguage.g:258:5: lv_abstract_1_0= 'abstract'
                    {
                    lv_abstract_1_0=(Token)match(input,18,FOLLOW_8); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					newLeafNode(lv_abstract_1_0, grammarAccess.getClassDefinitionRuleAccess().getAbstractAbstractKeyword_1_0());
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElement(grammarAccess.getClassDefinitionRuleRule());
                      					}
                      					setWithLastConsumed(current, "abstract", lv_abstract_1_0 != null, "abstract");
                      				
                    }

                    }


                    }
                    break;

            }

            otherlv_2=(Token)match(input,19,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getClassDefinitionRuleAccess().getTypeKeyword_2());
              		
            }
            // InternalDefinitionLanguage.g:274:3: ( (lv_name_3_0= ruleStringOrId ) )
            // InternalDefinitionLanguage.g:275:4: (lv_name_3_0= ruleStringOrId )
            {
            // InternalDefinitionLanguage.g:275:4: (lv_name_3_0= ruleStringOrId )
            // InternalDefinitionLanguage.g:276:5: lv_name_3_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getClassDefinitionRuleAccess().getNameStringOrIdParserRuleCall_3_0());
              				
            }
            pushFollow(FOLLOW_9);
            lv_name_3_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getClassDefinitionRuleRule());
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

            // InternalDefinitionLanguage.g:293:3: (otherlv_4= 'extends' ( ( ruleQualifiedName ) ) )?
            int alt5=2;
            int LA5_0 = input.LA(1);

            if ( (LA5_0==20) ) {
                alt5=1;
            }
            switch (alt5) {
                case 1 :
                    // InternalDefinitionLanguage.g:294:4: otherlv_4= 'extends' ( ( ruleQualifiedName ) )
                    {
                    otherlv_4=(Token)match(input,20,FOLLOW_4); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_4, grammarAccess.getClassDefinitionRuleAccess().getExtendsKeyword_4_0());
                      			
                    }
                    // InternalDefinitionLanguage.g:298:4: ( ( ruleQualifiedName ) )
                    // InternalDefinitionLanguage.g:299:5: ( ruleQualifiedName )
                    {
                    // InternalDefinitionLanguage.g:299:5: ( ruleQualifiedName )
                    // InternalDefinitionLanguage.g:300:6: ruleQualifiedName
                    {
                    if ( state.backtracking==0 ) {

                      						/* */
                      					
                    }
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElement(grammarAccess.getClassDefinitionRuleRule());
                      						}
                      					
                    }
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getClassDefinitionRuleAccess().getSuperTypeClassDefinitionCrossReference_4_1_0());
                      					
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


                    }
                    break;

            }

            otherlv_6=(Token)match(input,16,FOLLOW_10); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_6, grammarAccess.getClassDefinitionRuleAccess().getLeftCurlyBracketKeyword_5());
              		
            }
            // InternalDefinitionLanguage.g:322:3: ( (lv_attributes_7_0= ruleAttributeDefinitionRule ) )*
            loop6:
            do {
                int alt6=2;
                int LA6_0 = input.LA(1);

                if ( ((LA6_0>=RULE_ID && LA6_0<=RULE_QUOTED_ID)||LA6_0==55) ) {
                    alt6=1;
                }


                switch (alt6) {
            	case 1 :
            	    // InternalDefinitionLanguage.g:323:4: (lv_attributes_7_0= ruleAttributeDefinitionRule )
            	    {
            	    // InternalDefinitionLanguage.g:323:4: (lv_attributes_7_0= ruleAttributeDefinitionRule )
            	    // InternalDefinitionLanguage.g:324:5: lv_attributes_7_0= ruleAttributeDefinitionRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getClassDefinitionRuleAccess().getAttributesAttributeDefinitionRuleParserRuleCall_6_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_10);
            	    lv_attributes_7_0=ruleAttributeDefinitionRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getClassDefinitionRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"attributes",
            	      						lv_attributes_7_0,
            	      						"de.evoal.languages.dl.dsl.DefinitionLanguage.AttributeDefinitionRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop6;
                }
            } while (true);

            otherlv_8=(Token)match(input,17,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_8, grammarAccess.getClassDefinitionRuleAccess().getRightCurlyBracketKeyword_7());
              		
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
    // $ANTLR end "ruleClassDefinitionRule"


    // $ANTLR start "entryRuleAttributeDefinitionRule"
    // InternalDefinitionLanguage.g:349:1: entryRuleAttributeDefinitionRule returns [EObject current=null] : iv_ruleAttributeDefinitionRule= ruleAttributeDefinitionRule EOF ;
    public final EObject entryRuleAttributeDefinitionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAttributeDefinitionRule = null;


        try {
            // InternalDefinitionLanguage.g:349:64: (iv_ruleAttributeDefinitionRule= ruleAttributeDefinitionRule EOF )
            // InternalDefinitionLanguage.g:350:2: iv_ruleAttributeDefinitionRule= ruleAttributeDefinitionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getAttributeDefinitionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleAttributeDefinitionRule=ruleAttributeDefinitionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleAttributeDefinitionRule; 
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
    // $ANTLR end "entryRuleAttributeDefinitionRule"


    // $ANTLR start "ruleAttributeDefinitionRule"
    // InternalDefinitionLanguage.g:356:1: ruleAttributeDefinitionRule returns [EObject current=null] : ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_name_1_0= ruleStringOrId ) ) otherlv_2= ':' ( (lv_optional_3_0= 'optional' ) )? ( (lv_type_4_0= ruleTypeRule ) ) (otherlv_5= ':=' ( (lv_initialisation_6_0= ruleExpressionRule ) ) )? otherlv_7= ';' ) ;
    public final EObject ruleAttributeDefinitionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        Token lv_optional_3_0=null;
        Token otherlv_5=null;
        Token otherlv_7=null;
        EObject lv_constraints_0_0 = null;

        AntlrDatatypeRuleToken lv_name_1_0 = null;

        EObject lv_type_4_0 = null;

        EObject lv_initialisation_6_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:362:2: ( ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_name_1_0= ruleStringOrId ) ) otherlv_2= ':' ( (lv_optional_3_0= 'optional' ) )? ( (lv_type_4_0= ruleTypeRule ) ) (otherlv_5= ':=' ( (lv_initialisation_6_0= ruleExpressionRule ) ) )? otherlv_7= ';' ) )
            // InternalDefinitionLanguage.g:363:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_name_1_0= ruleStringOrId ) ) otherlv_2= ':' ( (lv_optional_3_0= 'optional' ) )? ( (lv_type_4_0= ruleTypeRule ) ) (otherlv_5= ':=' ( (lv_initialisation_6_0= ruleExpressionRule ) ) )? otherlv_7= ';' )
            {
            // InternalDefinitionLanguage.g:363:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_name_1_0= ruleStringOrId ) ) otherlv_2= ':' ( (lv_optional_3_0= 'optional' ) )? ( (lv_type_4_0= ruleTypeRule ) ) (otherlv_5= ':=' ( (lv_initialisation_6_0= ruleExpressionRule ) ) )? otherlv_7= ';' )
            // InternalDefinitionLanguage.g:364:3: ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_name_1_0= ruleStringOrId ) ) otherlv_2= ':' ( (lv_optional_3_0= 'optional' ) )? ( (lv_type_4_0= ruleTypeRule ) ) (otherlv_5= ':=' ( (lv_initialisation_6_0= ruleExpressionRule ) ) )? otherlv_7= ';'
            {
            // InternalDefinitionLanguage.g:364:3: ( (lv_constraints_0_0= ruleConstraintRule ) )*
            loop7:
            do {
                int alt7=2;
                int LA7_0 = input.LA(1);

                if ( (LA7_0==55) ) {
                    alt7=1;
                }


                switch (alt7) {
            	case 1 :
            	    // InternalDefinitionLanguage.g:365:4: (lv_constraints_0_0= ruleConstraintRule )
            	    {
            	    // InternalDefinitionLanguage.g:365:4: (lv_constraints_0_0= ruleConstraintRule )
            	    // InternalDefinitionLanguage.g:366:5: lv_constraints_0_0= ruleConstraintRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getAttributeDefinitionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_11);
            	    lv_constraints_0_0=ruleConstraintRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getAttributeDefinitionRuleRule());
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
            	    break loop7;
                }
            } while (true);

            // InternalDefinitionLanguage.g:383:3: ( (lv_name_1_0= ruleStringOrId ) )
            // InternalDefinitionLanguage.g:384:4: (lv_name_1_0= ruleStringOrId )
            {
            // InternalDefinitionLanguage.g:384:4: (lv_name_1_0= ruleStringOrId )
            // InternalDefinitionLanguage.g:385:5: lv_name_1_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAttributeDefinitionRuleAccess().getNameStringOrIdParserRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_12);
            lv_name_1_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getAttributeDefinitionRuleRule());
              					}
              					set(
              						current,
              						"name",
              						lv_name_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.StringOrId");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_2=(Token)match(input,21,FOLLOW_13); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getAttributeDefinitionRuleAccess().getColonKeyword_2());
              		
            }
            // InternalDefinitionLanguage.g:406:3: ( (lv_optional_3_0= 'optional' ) )?
            int alt8=2;
            int LA8_0 = input.LA(1);

            if ( (LA8_0==22) ) {
                alt8=1;
            }
            switch (alt8) {
                case 1 :
                    // InternalDefinitionLanguage.g:407:4: (lv_optional_3_0= 'optional' )
                    {
                    // InternalDefinitionLanguage.g:407:4: (lv_optional_3_0= 'optional' )
                    // InternalDefinitionLanguage.g:408:5: lv_optional_3_0= 'optional'
                    {
                    lv_optional_3_0=(Token)match(input,22,FOLLOW_13); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					newLeafNode(lv_optional_3_0, grammarAccess.getAttributeDefinitionRuleAccess().getOptionalOptionalKeyword_3_0());
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElement(grammarAccess.getAttributeDefinitionRuleRule());
                      					}
                      					setWithLastConsumed(current, "optional", lv_optional_3_0 != null, "optional");
                      				
                    }

                    }


                    }
                    break;

            }

            // InternalDefinitionLanguage.g:420:3: ( (lv_type_4_0= ruleTypeRule ) )
            // InternalDefinitionLanguage.g:421:4: (lv_type_4_0= ruleTypeRule )
            {
            // InternalDefinitionLanguage.g:421:4: (lv_type_4_0= ruleTypeRule )
            // InternalDefinitionLanguage.g:422:5: lv_type_4_0= ruleTypeRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAttributeDefinitionRuleAccess().getTypeTypeRuleParserRuleCall_4_0());
              				
            }
            pushFollow(FOLLOW_14);
            lv_type_4_0=ruleTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getAttributeDefinitionRuleRule());
              					}
              					set(
              						current,
              						"type",
              						lv_type_4_0,
              						"de.evoal.languages.dl.dsl.DefinitionLanguage.TypeRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalDefinitionLanguage.g:439:3: (otherlv_5= ':=' ( (lv_initialisation_6_0= ruleExpressionRule ) ) )?
            int alt9=2;
            int LA9_0 = input.LA(1);

            if ( (LA9_0==23) ) {
                alt9=1;
            }
            switch (alt9) {
                case 1 :
                    // InternalDefinitionLanguage.g:440:4: otherlv_5= ':=' ( (lv_initialisation_6_0= ruleExpressionRule ) )
                    {
                    otherlv_5=(Token)match(input,23,FOLLOW_15); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_5, grammarAccess.getAttributeDefinitionRuleAccess().getColonEqualsSignKeyword_5_0());
                      			
                    }
                    // InternalDefinitionLanguage.g:444:4: ( (lv_initialisation_6_0= ruleExpressionRule ) )
                    // InternalDefinitionLanguage.g:445:5: (lv_initialisation_6_0= ruleExpressionRule )
                    {
                    // InternalDefinitionLanguage.g:445:5: (lv_initialisation_6_0= ruleExpressionRule )
                    // InternalDefinitionLanguage.g:446:6: lv_initialisation_6_0= ruleExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getAttributeDefinitionRuleAccess().getInitialisationExpressionRuleParserRuleCall_5_1_0());
                      					
                    }
                    pushFollow(FOLLOW_16);
                    lv_initialisation_6_0=ruleExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getAttributeDefinitionRuleRule());
                      						}
                      						set(
                      							current,
                      							"initialisation",
                      							lv_initialisation_6_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }


                    }
                    break;

            }

            otherlv_7=(Token)match(input,24,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_7, grammarAccess.getAttributeDefinitionRuleAccess().getSemicolonKeyword_6());
              		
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
    // $ANTLR end "ruleAttributeDefinitionRule"


    // $ANTLR start "entryRuleTypeRule"
    // InternalDefinitionLanguage.g:472:1: entryRuleTypeRule returns [EObject current=null] : iv_ruleTypeRule= ruleTypeRule EOF ;
    public final EObject entryRuleTypeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleTypeRule = null;


        try {
            // InternalDefinitionLanguage.g:472:49: (iv_ruleTypeRule= ruleTypeRule EOF )
            // InternalDefinitionLanguage.g:473:2: iv_ruleTypeRule= ruleTypeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getTypeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleTypeRule=ruleTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleTypeRule; 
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
    // $ANTLR end "entryRuleTypeRule"


    // $ANTLR start "ruleTypeRule"
    // InternalDefinitionLanguage.g:479:1: ruleTypeRule returns [EObject current=null] : (this_ArrayTypeRule_0= ruleArrayTypeRule | this_BaseTypeRule_1= ruleBaseTypeRule | this_TypeReferenceRule_2= ruleTypeReferenceRule | this_EnumReferenceRule_3= ruleEnumReferenceRule | this_ExpressionTypeRule_4= ruleExpressionTypeRule | this_LiteralTypeRule_5= ruleLiteralTypeRule | this_DataTypeRule_6= ruleDataTypeRule | this_PathTypeRule_7= rulePathTypeRule ) ;
    public final EObject ruleTypeRule() throws RecognitionException {
        EObject current = null;

        EObject this_ArrayTypeRule_0 = null;

        EObject this_BaseTypeRule_1 = null;

        EObject this_TypeReferenceRule_2 = null;

        EObject this_EnumReferenceRule_3 = null;

        EObject this_ExpressionTypeRule_4 = null;

        EObject this_LiteralTypeRule_5 = null;

        EObject this_DataTypeRule_6 = null;

        EObject this_PathTypeRule_7 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:485:2: ( (this_ArrayTypeRule_0= ruleArrayTypeRule | this_BaseTypeRule_1= ruleBaseTypeRule | this_TypeReferenceRule_2= ruleTypeReferenceRule | this_EnumReferenceRule_3= ruleEnumReferenceRule | this_ExpressionTypeRule_4= ruleExpressionTypeRule | this_LiteralTypeRule_5= ruleLiteralTypeRule | this_DataTypeRule_6= ruleDataTypeRule | this_PathTypeRule_7= rulePathTypeRule ) )
            // InternalDefinitionLanguage.g:486:2: (this_ArrayTypeRule_0= ruleArrayTypeRule | this_BaseTypeRule_1= ruleBaseTypeRule | this_TypeReferenceRule_2= ruleTypeReferenceRule | this_EnumReferenceRule_3= ruleEnumReferenceRule | this_ExpressionTypeRule_4= ruleExpressionTypeRule | this_LiteralTypeRule_5= ruleLiteralTypeRule | this_DataTypeRule_6= ruleDataTypeRule | this_PathTypeRule_7= rulePathTypeRule )
            {
            // InternalDefinitionLanguage.g:486:2: (this_ArrayTypeRule_0= ruleArrayTypeRule | this_BaseTypeRule_1= ruleBaseTypeRule | this_TypeReferenceRule_2= ruleTypeReferenceRule | this_EnumReferenceRule_3= ruleEnumReferenceRule | this_ExpressionTypeRule_4= ruleExpressionTypeRule | this_LiteralTypeRule_5= ruleLiteralTypeRule | this_DataTypeRule_6= ruleDataTypeRule | this_PathTypeRule_7= rulePathTypeRule )
            int alt10=8;
            switch ( input.LA(1) ) {
            case 36:
                {
                alt10=1;
                }
                break;
            case 30:
            case 32:
            case 33:
            case 34:
            case 35:
                {
                alt10=2;
                }
                break;
            case 26:
                {
                alt10=3;
                }
                break;
            case 25:
                {
                alt10=4;
                }
                break;
            case 31:
                {
                alt10=5;
                }
                break;
            case 27:
                {
                alt10=6;
                }
                break;
            case 28:
                {
                alt10=7;
                }
                break;
            case 29:
                {
                alt10=8;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 10, 0, input);

                throw nvae;
            }

            switch (alt10) {
                case 1 :
                    // InternalDefinitionLanguage.g:487:3: this_ArrayTypeRule_0= ruleArrayTypeRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getTypeRuleAccess().getArrayTypeRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_ArrayTypeRule_0=ruleArrayTypeRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_ArrayTypeRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDefinitionLanguage.g:499:3: this_BaseTypeRule_1= ruleBaseTypeRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getTypeRuleAccess().getBaseTypeRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_BaseTypeRule_1=ruleBaseTypeRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_BaseTypeRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalDefinitionLanguage.g:511:3: this_TypeReferenceRule_2= ruleTypeReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getTypeRuleAccess().getTypeReferenceRuleParserRuleCall_2());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_TypeReferenceRule_2=ruleTypeReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_TypeReferenceRule_2;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 4 :
                    // InternalDefinitionLanguage.g:523:3: this_EnumReferenceRule_3= ruleEnumReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getTypeRuleAccess().getEnumReferenceRuleParserRuleCall_3());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_EnumReferenceRule_3=ruleEnumReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_EnumReferenceRule_3;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 5 :
                    // InternalDefinitionLanguage.g:535:3: this_ExpressionTypeRule_4= ruleExpressionTypeRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getTypeRuleAccess().getExpressionTypeRuleParserRuleCall_4());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_ExpressionTypeRule_4=ruleExpressionTypeRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_ExpressionTypeRule_4;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 6 :
                    // InternalDefinitionLanguage.g:547:3: this_LiteralTypeRule_5= ruleLiteralTypeRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getTypeRuleAccess().getLiteralTypeRuleParserRuleCall_5());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_LiteralTypeRule_5=ruleLiteralTypeRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_LiteralTypeRule_5;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 7 :
                    // InternalDefinitionLanguage.g:559:3: this_DataTypeRule_6= ruleDataTypeRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getTypeRuleAccess().getDataTypeRuleParserRuleCall_6());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_DataTypeRule_6=ruleDataTypeRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_DataTypeRule_6;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 8 :
                    // InternalDefinitionLanguage.g:571:3: this_PathTypeRule_7= rulePathTypeRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getTypeRuleAccess().getPathTypeRuleParserRuleCall_7());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_PathTypeRule_7=rulePathTypeRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_PathTypeRule_7;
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
    // $ANTLR end "ruleTypeRule"


    // $ANTLR start "entryRuleBaseTypeRule"
    // InternalDefinitionLanguage.g:586:1: entryRuleBaseTypeRule returns [EObject current=null] : iv_ruleBaseTypeRule= ruleBaseTypeRule EOF ;
    public final EObject entryRuleBaseTypeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleBaseTypeRule = null;


        try {
            // InternalDefinitionLanguage.g:586:53: (iv_ruleBaseTypeRule= ruleBaseTypeRule EOF )
            // InternalDefinitionLanguage.g:587:2: iv_ruleBaseTypeRule= ruleBaseTypeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getBaseTypeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleBaseTypeRule=ruleBaseTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleBaseTypeRule; 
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
    // $ANTLR end "entryRuleBaseTypeRule"


    // $ANTLR start "ruleBaseTypeRule"
    // InternalDefinitionLanguage.g:593:1: ruleBaseTypeRule returns [EObject current=null] : (this_StringTypeRule_0= ruleStringTypeRule | this_IntTypeRule_1= ruleIntTypeRule | this_RealTypeRule_2= ruleRealTypeRule | this_BooleanTypeRule_3= ruleBooleanTypeRule | this_VoidTypeRule_4= ruleVoidTypeRule ) ;
    public final EObject ruleBaseTypeRule() throws RecognitionException {
        EObject current = null;

        EObject this_StringTypeRule_0 = null;

        EObject this_IntTypeRule_1 = null;

        EObject this_RealTypeRule_2 = null;

        EObject this_BooleanTypeRule_3 = null;

        EObject this_VoidTypeRule_4 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:599:2: ( (this_StringTypeRule_0= ruleStringTypeRule | this_IntTypeRule_1= ruleIntTypeRule | this_RealTypeRule_2= ruleRealTypeRule | this_BooleanTypeRule_3= ruleBooleanTypeRule | this_VoidTypeRule_4= ruleVoidTypeRule ) )
            // InternalDefinitionLanguage.g:600:2: (this_StringTypeRule_0= ruleStringTypeRule | this_IntTypeRule_1= ruleIntTypeRule | this_RealTypeRule_2= ruleRealTypeRule | this_BooleanTypeRule_3= ruleBooleanTypeRule | this_VoidTypeRule_4= ruleVoidTypeRule )
            {
            // InternalDefinitionLanguage.g:600:2: (this_StringTypeRule_0= ruleStringTypeRule | this_IntTypeRule_1= ruleIntTypeRule | this_RealTypeRule_2= ruleRealTypeRule | this_BooleanTypeRule_3= ruleBooleanTypeRule | this_VoidTypeRule_4= ruleVoidTypeRule )
            int alt11=5;
            switch ( input.LA(1) ) {
            case 30:
                {
                alt11=1;
                }
                break;
            case 32:
                {
                alt11=2;
                }
                break;
            case 33:
                {
                alt11=3;
                }
                break;
            case 34:
                {
                alt11=4;
                }
                break;
            case 35:
                {
                alt11=5;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 11, 0, input);

                throw nvae;
            }

            switch (alt11) {
                case 1 :
                    // InternalDefinitionLanguage.g:601:3: this_StringTypeRule_0= ruleStringTypeRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getBaseTypeRuleAccess().getStringTypeRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_StringTypeRule_0=ruleStringTypeRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_StringTypeRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalDefinitionLanguage.g:613:3: this_IntTypeRule_1= ruleIntTypeRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getBaseTypeRuleAccess().getIntTypeRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_IntTypeRule_1=ruleIntTypeRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_IntTypeRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalDefinitionLanguage.g:625:3: this_RealTypeRule_2= ruleRealTypeRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getBaseTypeRuleAccess().getRealTypeRuleParserRuleCall_2());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_RealTypeRule_2=ruleRealTypeRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_RealTypeRule_2;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 4 :
                    // InternalDefinitionLanguage.g:637:3: this_BooleanTypeRule_3= ruleBooleanTypeRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getBaseTypeRuleAccess().getBooleanTypeRuleParserRuleCall_3());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_BooleanTypeRule_3=ruleBooleanTypeRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_BooleanTypeRule_3;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 5 :
                    // InternalDefinitionLanguage.g:649:3: this_VoidTypeRule_4= ruleVoidTypeRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getBaseTypeRuleAccess().getVoidTypeRuleParserRuleCall_4());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_VoidTypeRule_4=ruleVoidTypeRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_VoidTypeRule_4;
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
    // $ANTLR end "ruleBaseTypeRule"


    // $ANTLR start "entryRuleEnumReferenceRule"
    // InternalDefinitionLanguage.g:664:1: entryRuleEnumReferenceRule returns [EObject current=null] : iv_ruleEnumReferenceRule= ruleEnumReferenceRule EOF ;
    public final EObject entryRuleEnumReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleEnumReferenceRule = null;


        try {
            // InternalDefinitionLanguage.g:664:58: (iv_ruleEnumReferenceRule= ruleEnumReferenceRule EOF )
            // InternalDefinitionLanguage.g:665:2: iv_ruleEnumReferenceRule= ruleEnumReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getEnumReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleEnumReferenceRule=ruleEnumReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleEnumReferenceRule; 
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
    // $ANTLR end "entryRuleEnumReferenceRule"


    // $ANTLR start "ruleEnumReferenceRule"
    // InternalDefinitionLanguage.g:671:1: ruleEnumReferenceRule returns [EObject current=null] : (otherlv_0= 'enum' ( ( ruleQualifiedName ) ) ) ;
    public final EObject ruleEnumReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:677:2: ( (otherlv_0= 'enum' ( ( ruleQualifiedName ) ) ) )
            // InternalDefinitionLanguage.g:678:2: (otherlv_0= 'enum' ( ( ruleQualifiedName ) ) )
            {
            // InternalDefinitionLanguage.g:678:2: (otherlv_0= 'enum' ( ( ruleQualifiedName ) ) )
            // InternalDefinitionLanguage.g:679:3: otherlv_0= 'enum' ( ( ruleQualifiedName ) )
            {
            otherlv_0=(Token)match(input,25,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getEnumReferenceRuleAccess().getEnumKeyword_0());
              		
            }
            // InternalDefinitionLanguage.g:683:3: ( ( ruleQualifiedName ) )
            // InternalDefinitionLanguage.g:684:4: ( ruleQualifiedName )
            {
            // InternalDefinitionLanguage.g:684:4: ( ruleQualifiedName )
            // InternalDefinitionLanguage.g:685:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getEnumReferenceRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getEnumReferenceRuleAccess().getDefinitionEnumDefinitionCrossReference_1_0());
              				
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
    // $ANTLR end "ruleEnumReferenceRule"


    // $ANTLR start "entryRuleTypeReferenceRule"
    // InternalDefinitionLanguage.g:706:1: entryRuleTypeReferenceRule returns [EObject current=null] : iv_ruleTypeReferenceRule= ruleTypeReferenceRule EOF ;
    public final EObject entryRuleTypeReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleTypeReferenceRule = null;


        try {
            // InternalDefinitionLanguage.g:706:58: (iv_ruleTypeReferenceRule= ruleTypeReferenceRule EOF )
            // InternalDefinitionLanguage.g:707:2: iv_ruleTypeReferenceRule= ruleTypeReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getTypeReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleTypeReferenceRule=ruleTypeReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleTypeReferenceRule; 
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
    // $ANTLR end "entryRuleTypeReferenceRule"


    // $ANTLR start "ruleTypeReferenceRule"
    // InternalDefinitionLanguage.g:713:1: ruleTypeReferenceRule returns [EObject current=null] : (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) ) ;
    public final EObject ruleTypeReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:719:2: ( (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) ) )
            // InternalDefinitionLanguage.g:720:2: (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) )
            {
            // InternalDefinitionLanguage.g:720:2: (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) )
            // InternalDefinitionLanguage.g:721:3: otherlv_0= 'instance' ( ( ruleQualifiedName ) )
            {
            otherlv_0=(Token)match(input,26,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getTypeReferenceRuleAccess().getInstanceKeyword_0());
              		
            }
            // InternalDefinitionLanguage.g:725:3: ( ( ruleQualifiedName ) )
            // InternalDefinitionLanguage.g:726:4: ( ruleQualifiedName )
            {
            // InternalDefinitionLanguage.g:726:4: ( ruleQualifiedName )
            // InternalDefinitionLanguage.g:727:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getTypeReferenceRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getTypeReferenceRuleAccess().getDefinitionClassDefinitionCrossReference_1_0());
              				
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
    // $ANTLR end "ruleTypeReferenceRule"


    // $ANTLR start "entryRuleLiteralTypeRule"
    // InternalDefinitionLanguage.g:748:1: entryRuleLiteralTypeRule returns [EObject current=null] : iv_ruleLiteralTypeRule= ruleLiteralTypeRule EOF ;
    public final EObject entryRuleLiteralTypeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleLiteralTypeRule = null;


        try {
            // InternalDefinitionLanguage.g:748:56: (iv_ruleLiteralTypeRule= ruleLiteralTypeRule EOF )
            // InternalDefinitionLanguage.g:749:2: iv_ruleLiteralTypeRule= ruleLiteralTypeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getLiteralTypeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleLiteralTypeRule=ruleLiteralTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleLiteralTypeRule; 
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
    // $ANTLR end "entryRuleLiteralTypeRule"


    // $ANTLR start "ruleLiteralTypeRule"
    // InternalDefinitionLanguage.g:755:1: ruleLiteralTypeRule returns [EObject current=null] : ( () otherlv_1= 'literal' ) ;
    public final EObject ruleLiteralTypeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:761:2: ( ( () otherlv_1= 'literal' ) )
            // InternalDefinitionLanguage.g:762:2: ( () otherlv_1= 'literal' )
            {
            // InternalDefinitionLanguage.g:762:2: ( () otherlv_1= 'literal' )
            // InternalDefinitionLanguage.g:763:3: () otherlv_1= 'literal'
            {
            // InternalDefinitionLanguage.g:763:3: ()
            // InternalDefinitionLanguage.g:764:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getLiteralTypeRuleAccess().getLiteralTypeAction_0(),
              					current);
              			
            }

            }

            otherlv_1=(Token)match(input,27,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getLiteralTypeRuleAccess().getLiteralKeyword_1());
              		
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
    // $ANTLR end "ruleLiteralTypeRule"


    // $ANTLR start "entryRuleDataTypeRule"
    // InternalDefinitionLanguage.g:781:1: entryRuleDataTypeRule returns [EObject current=null] : iv_ruleDataTypeRule= ruleDataTypeRule EOF ;
    public final EObject entryRuleDataTypeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleDataTypeRule = null;


        try {
            // InternalDefinitionLanguage.g:781:53: (iv_ruleDataTypeRule= ruleDataTypeRule EOF )
            // InternalDefinitionLanguage.g:782:2: iv_ruleDataTypeRule= ruleDataTypeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getDataTypeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleDataTypeRule=ruleDataTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleDataTypeRule; 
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
    // $ANTLR end "entryRuleDataTypeRule"


    // $ANTLR start "ruleDataTypeRule"
    // InternalDefinitionLanguage.g:788:1: ruleDataTypeRule returns [EObject current=null] : ( () otherlv_1= 'data' ) ;
    public final EObject ruleDataTypeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:794:2: ( ( () otherlv_1= 'data' ) )
            // InternalDefinitionLanguage.g:795:2: ( () otherlv_1= 'data' )
            {
            // InternalDefinitionLanguage.g:795:2: ( () otherlv_1= 'data' )
            // InternalDefinitionLanguage.g:796:3: () otherlv_1= 'data'
            {
            // InternalDefinitionLanguage.g:796:3: ()
            // InternalDefinitionLanguage.g:797:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getDataTypeRuleAccess().getDataTypeAction_0(),
              					current);
              			
            }

            }

            otherlv_1=(Token)match(input,28,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getDataTypeRuleAccess().getDataKeyword_1());
              		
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
    // $ANTLR end "ruleDataTypeRule"


    // $ANTLR start "entryRulePathTypeRule"
    // InternalDefinitionLanguage.g:814:1: entryRulePathTypeRule returns [EObject current=null] : iv_rulePathTypeRule= rulePathTypeRule EOF ;
    public final EObject entryRulePathTypeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePathTypeRule = null;


        try {
            // InternalDefinitionLanguage.g:814:53: (iv_rulePathTypeRule= rulePathTypeRule EOF )
            // InternalDefinitionLanguage.g:815:2: iv_rulePathTypeRule= rulePathTypeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getPathTypeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_rulePathTypeRule=rulePathTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_rulePathTypeRule; 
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
    // $ANTLR end "entryRulePathTypeRule"


    // $ANTLR start "rulePathTypeRule"
    // InternalDefinitionLanguage.g:821:1: rulePathTypeRule returns [EObject current=null] : ( () otherlv_1= 'path' ) ;
    public final EObject rulePathTypeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:827:2: ( ( () otherlv_1= 'path' ) )
            // InternalDefinitionLanguage.g:828:2: ( () otherlv_1= 'path' )
            {
            // InternalDefinitionLanguage.g:828:2: ( () otherlv_1= 'path' )
            // InternalDefinitionLanguage.g:829:3: () otherlv_1= 'path'
            {
            // InternalDefinitionLanguage.g:829:3: ()
            // InternalDefinitionLanguage.g:830:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getPathTypeRuleAccess().getPathTypeAction_0(),
              					current);
              			
            }

            }

            otherlv_1=(Token)match(input,29,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getPathTypeRuleAccess().getPathKeyword_1());
              		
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
    // $ANTLR end "rulePathTypeRule"


    // $ANTLR start "entryRuleStringTypeRule"
    // InternalDefinitionLanguage.g:847:1: entryRuleStringTypeRule returns [EObject current=null] : iv_ruleStringTypeRule= ruleStringTypeRule EOF ;
    public final EObject entryRuleStringTypeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleStringTypeRule = null;


        try {
            // InternalDefinitionLanguage.g:847:55: (iv_ruleStringTypeRule= ruleStringTypeRule EOF )
            // InternalDefinitionLanguage.g:848:2: iv_ruleStringTypeRule= ruleStringTypeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getStringTypeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleStringTypeRule=ruleStringTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleStringTypeRule; 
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
    // $ANTLR end "entryRuleStringTypeRule"


    // $ANTLR start "ruleStringTypeRule"
    // InternalDefinitionLanguage.g:854:1: ruleStringTypeRule returns [EObject current=null] : ( () otherlv_1= 'string' ) ;
    public final EObject ruleStringTypeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:860:2: ( ( () otherlv_1= 'string' ) )
            // InternalDefinitionLanguage.g:861:2: ( () otherlv_1= 'string' )
            {
            // InternalDefinitionLanguage.g:861:2: ( () otherlv_1= 'string' )
            // InternalDefinitionLanguage.g:862:3: () otherlv_1= 'string'
            {
            // InternalDefinitionLanguage.g:862:3: ()
            // InternalDefinitionLanguage.g:863:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getStringTypeRuleAccess().getStringTypeAction_0(),
              					current);
              			
            }

            }

            otherlv_1=(Token)match(input,30,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getStringTypeRuleAccess().getStringKeyword_1());
              		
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
    // $ANTLR end "ruleStringTypeRule"


    // $ANTLR start "entryRuleExpressionTypeRule"
    // InternalDefinitionLanguage.g:880:1: entryRuleExpressionTypeRule returns [EObject current=null] : iv_ruleExpressionTypeRule= ruleExpressionTypeRule EOF ;
    public final EObject entryRuleExpressionTypeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleExpressionTypeRule = null;


        try {
            // InternalDefinitionLanguage.g:880:59: (iv_ruleExpressionTypeRule= ruleExpressionTypeRule EOF )
            // InternalDefinitionLanguage.g:881:2: iv_ruleExpressionTypeRule= ruleExpressionTypeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getExpressionTypeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleExpressionTypeRule=ruleExpressionTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleExpressionTypeRule; 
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
    // $ANTLR end "entryRuleExpressionTypeRule"


    // $ANTLR start "ruleExpressionTypeRule"
    // InternalDefinitionLanguage.g:887:1: ruleExpressionTypeRule returns [EObject current=null] : ( () otherlv_1= 'expression' ) ;
    public final EObject ruleExpressionTypeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:893:2: ( ( () otherlv_1= 'expression' ) )
            // InternalDefinitionLanguage.g:894:2: ( () otherlv_1= 'expression' )
            {
            // InternalDefinitionLanguage.g:894:2: ( () otherlv_1= 'expression' )
            // InternalDefinitionLanguage.g:895:3: () otherlv_1= 'expression'
            {
            // InternalDefinitionLanguage.g:895:3: ()
            // InternalDefinitionLanguage.g:896:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getExpressionTypeRuleAccess().getExpressionTypeAction_0(),
              					current);
              			
            }

            }

            otherlv_1=(Token)match(input,31,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getExpressionTypeRuleAccess().getExpressionKeyword_1());
              		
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
    // $ANTLR end "ruleExpressionTypeRule"


    // $ANTLR start "entryRuleIntTypeRule"
    // InternalDefinitionLanguage.g:913:1: entryRuleIntTypeRule returns [EObject current=null] : iv_ruleIntTypeRule= ruleIntTypeRule EOF ;
    public final EObject entryRuleIntTypeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleIntTypeRule = null;


        try {
            // InternalDefinitionLanguage.g:913:52: (iv_ruleIntTypeRule= ruleIntTypeRule EOF )
            // InternalDefinitionLanguage.g:914:2: iv_ruleIntTypeRule= ruleIntTypeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getIntTypeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleIntTypeRule=ruleIntTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleIntTypeRule; 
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
    // $ANTLR end "entryRuleIntTypeRule"


    // $ANTLR start "ruleIntTypeRule"
    // InternalDefinitionLanguage.g:920:1: ruleIntTypeRule returns [EObject current=null] : ( () otherlv_1= 'int' ) ;
    public final EObject ruleIntTypeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:926:2: ( ( () otherlv_1= 'int' ) )
            // InternalDefinitionLanguage.g:927:2: ( () otherlv_1= 'int' )
            {
            // InternalDefinitionLanguage.g:927:2: ( () otherlv_1= 'int' )
            // InternalDefinitionLanguage.g:928:3: () otherlv_1= 'int'
            {
            // InternalDefinitionLanguage.g:928:3: ()
            // InternalDefinitionLanguage.g:929:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getIntTypeRuleAccess().getIntTypeAction_0(),
              					current);
              			
            }

            }

            otherlv_1=(Token)match(input,32,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getIntTypeRuleAccess().getIntKeyword_1());
              		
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
    // $ANTLR end "ruleIntTypeRule"


    // $ANTLR start "entryRuleRealTypeRule"
    // InternalDefinitionLanguage.g:946:1: entryRuleRealTypeRule returns [EObject current=null] : iv_ruleRealTypeRule= ruleRealTypeRule EOF ;
    public final EObject entryRuleRealTypeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleRealTypeRule = null;


        try {
            // InternalDefinitionLanguage.g:946:53: (iv_ruleRealTypeRule= ruleRealTypeRule EOF )
            // InternalDefinitionLanguage.g:947:2: iv_ruleRealTypeRule= ruleRealTypeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getRealTypeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleRealTypeRule=ruleRealTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleRealTypeRule; 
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
    // $ANTLR end "entryRuleRealTypeRule"


    // $ANTLR start "ruleRealTypeRule"
    // InternalDefinitionLanguage.g:953:1: ruleRealTypeRule returns [EObject current=null] : ( () otherlv_1= 'real' ) ;
    public final EObject ruleRealTypeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:959:2: ( ( () otherlv_1= 'real' ) )
            // InternalDefinitionLanguage.g:960:2: ( () otherlv_1= 'real' )
            {
            // InternalDefinitionLanguage.g:960:2: ( () otherlv_1= 'real' )
            // InternalDefinitionLanguage.g:961:3: () otherlv_1= 'real'
            {
            // InternalDefinitionLanguage.g:961:3: ()
            // InternalDefinitionLanguage.g:962:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getRealTypeRuleAccess().getRealTypeAction_0(),
              					current);
              			
            }

            }

            otherlv_1=(Token)match(input,33,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getRealTypeRuleAccess().getRealKeyword_1());
              		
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
    // $ANTLR end "ruleRealTypeRule"


    // $ANTLR start "entryRuleBooleanTypeRule"
    // InternalDefinitionLanguage.g:979:1: entryRuleBooleanTypeRule returns [EObject current=null] : iv_ruleBooleanTypeRule= ruleBooleanTypeRule EOF ;
    public final EObject entryRuleBooleanTypeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleBooleanTypeRule = null;


        try {
            // InternalDefinitionLanguage.g:979:56: (iv_ruleBooleanTypeRule= ruleBooleanTypeRule EOF )
            // InternalDefinitionLanguage.g:980:2: iv_ruleBooleanTypeRule= ruleBooleanTypeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getBooleanTypeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleBooleanTypeRule=ruleBooleanTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleBooleanTypeRule; 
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
    // $ANTLR end "entryRuleBooleanTypeRule"


    // $ANTLR start "ruleBooleanTypeRule"
    // InternalDefinitionLanguage.g:986:1: ruleBooleanTypeRule returns [EObject current=null] : ( () otherlv_1= 'boolean' ) ;
    public final EObject ruleBooleanTypeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:992:2: ( ( () otherlv_1= 'boolean' ) )
            // InternalDefinitionLanguage.g:993:2: ( () otherlv_1= 'boolean' )
            {
            // InternalDefinitionLanguage.g:993:2: ( () otherlv_1= 'boolean' )
            // InternalDefinitionLanguage.g:994:3: () otherlv_1= 'boolean'
            {
            // InternalDefinitionLanguage.g:994:3: ()
            // InternalDefinitionLanguage.g:995:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getBooleanTypeRuleAccess().getBooleanTypeAction_0(),
              					current);
              			
            }

            }

            otherlv_1=(Token)match(input,34,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getBooleanTypeRuleAccess().getBooleanKeyword_1());
              		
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
    // $ANTLR end "ruleBooleanTypeRule"


    // $ANTLR start "entryRuleVoidTypeRule"
    // InternalDefinitionLanguage.g:1012:1: entryRuleVoidTypeRule returns [EObject current=null] : iv_ruleVoidTypeRule= ruleVoidTypeRule EOF ;
    public final EObject entryRuleVoidTypeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleVoidTypeRule = null;


        try {
            // InternalDefinitionLanguage.g:1012:53: (iv_ruleVoidTypeRule= ruleVoidTypeRule EOF )
            // InternalDefinitionLanguage.g:1013:2: iv_ruleVoidTypeRule= ruleVoidTypeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getVoidTypeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleVoidTypeRule=ruleVoidTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleVoidTypeRule; 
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
    // $ANTLR end "entryRuleVoidTypeRule"


    // $ANTLR start "ruleVoidTypeRule"
    // InternalDefinitionLanguage.g:1019:1: ruleVoidTypeRule returns [EObject current=null] : ( () otherlv_1= 'void' ) ;
    public final EObject ruleVoidTypeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1025:2: ( ( () otherlv_1= 'void' ) )
            // InternalDefinitionLanguage.g:1026:2: ( () otherlv_1= 'void' )
            {
            // InternalDefinitionLanguage.g:1026:2: ( () otherlv_1= 'void' )
            // InternalDefinitionLanguage.g:1027:3: () otherlv_1= 'void'
            {
            // InternalDefinitionLanguage.g:1027:3: ()
            // InternalDefinitionLanguage.g:1028:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getVoidTypeRuleAccess().getVoidTypeAction_0(),
              					current);
              			
            }

            }

            otherlv_1=(Token)match(input,35,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getVoidTypeRuleAccess().getVoidKeyword_1());
              		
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
    // $ANTLR end "ruleVoidTypeRule"


    // $ANTLR start "entryRuleArrayTypeRule"
    // InternalDefinitionLanguage.g:1045:1: entryRuleArrayTypeRule returns [EObject current=null] : iv_ruleArrayTypeRule= ruleArrayTypeRule EOF ;
    public final EObject entryRuleArrayTypeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleArrayTypeRule = null;


        try {
            // InternalDefinitionLanguage.g:1045:54: (iv_ruleArrayTypeRule= ruleArrayTypeRule EOF )
            // InternalDefinitionLanguage.g:1046:2: iv_ruleArrayTypeRule= ruleArrayTypeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getArrayTypeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleArrayTypeRule=ruleArrayTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleArrayTypeRule; 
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
    // $ANTLR end "entryRuleArrayTypeRule"


    // $ANTLR start "ruleArrayTypeRule"
    // InternalDefinitionLanguage.g:1052:1: ruleArrayTypeRule returns [EObject current=null] : (otherlv_0= 'array' ( (lv_elements_1_0= ruleTypeRule ) ) ) ;
    public final EObject ruleArrayTypeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        EObject lv_elements_1_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1058:2: ( (otherlv_0= 'array' ( (lv_elements_1_0= ruleTypeRule ) ) ) )
            // InternalDefinitionLanguage.g:1059:2: (otherlv_0= 'array' ( (lv_elements_1_0= ruleTypeRule ) ) )
            {
            // InternalDefinitionLanguage.g:1059:2: (otherlv_0= 'array' ( (lv_elements_1_0= ruleTypeRule ) ) )
            // InternalDefinitionLanguage.g:1060:3: otherlv_0= 'array' ( (lv_elements_1_0= ruleTypeRule ) )
            {
            otherlv_0=(Token)match(input,36,FOLLOW_13); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getArrayTypeRuleAccess().getArrayKeyword_0());
              		
            }
            // InternalDefinitionLanguage.g:1064:3: ( (lv_elements_1_0= ruleTypeRule ) )
            // InternalDefinitionLanguage.g:1065:4: (lv_elements_1_0= ruleTypeRule )
            {
            // InternalDefinitionLanguage.g:1065:4: (lv_elements_1_0= ruleTypeRule )
            // InternalDefinitionLanguage.g:1066:5: lv_elements_1_0= ruleTypeRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getArrayTypeRuleAccess().getElementsTypeRuleParserRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_2);
            lv_elements_1_0=ruleTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getArrayTypeRuleRule());
              					}
              					set(
              						current,
              						"elements",
              						lv_elements_1_0,
              						"de.evoal.languages.dl.dsl.DefinitionLanguage.TypeRule");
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
    // $ANTLR end "ruleArrayTypeRule"


    // $ANTLR start "entryRuleFunctionDefinitionRule"
    // InternalDefinitionLanguage.g:1087:1: entryRuleFunctionDefinitionRule returns [EObject current=null] : iv_ruleFunctionDefinitionRule= ruleFunctionDefinitionRule EOF ;
    public final EObject entryRuleFunctionDefinitionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleFunctionDefinitionRule = null;


        try {
            // InternalDefinitionLanguage.g:1087:63: (iv_ruleFunctionDefinitionRule= ruleFunctionDefinitionRule EOF )
            // InternalDefinitionLanguage.g:1088:2: iv_ruleFunctionDefinitionRule= ruleFunctionDefinitionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getFunctionDefinitionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleFunctionDefinitionRule=ruleFunctionDefinitionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleFunctionDefinitionRule; 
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
    // $ANTLR end "entryRuleFunctionDefinitionRule"


    // $ANTLR start "ruleFunctionDefinitionRule"
    // InternalDefinitionLanguage.g:1094:1: ruleFunctionDefinitionRule returns [EObject current=null] : ( ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'def' ( (lv_type_2_0= ruleTypeRule ) ) ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( ( (lv_parameters_5_0= ruleParameterRule ) ) (otherlv_6= ',' ( (lv_parameters_7_0= ruleParameterRule ) ) )* )? otherlv_8= ')' otherlv_9= ';' ) ;
    public final EObject ruleFunctionDefinitionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_4=null;
        Token otherlv_6=null;
        Token otherlv_8=null;
        Token otherlv_9=null;
        EObject lv_constraints_0_0 = null;

        EObject lv_type_2_0 = null;

        AntlrDatatypeRuleToken lv_name_3_0 = null;

        EObject lv_parameters_5_0 = null;

        EObject lv_parameters_7_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1100:2: ( ( ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'def' ( (lv_type_2_0= ruleTypeRule ) ) ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( ( (lv_parameters_5_0= ruleParameterRule ) ) (otherlv_6= ',' ( (lv_parameters_7_0= ruleParameterRule ) ) )* )? otherlv_8= ')' otherlv_9= ';' ) )
            // InternalDefinitionLanguage.g:1101:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'def' ( (lv_type_2_0= ruleTypeRule ) ) ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( ( (lv_parameters_5_0= ruleParameterRule ) ) (otherlv_6= ',' ( (lv_parameters_7_0= ruleParameterRule ) ) )* )? otherlv_8= ')' otherlv_9= ';' )
            {
            // InternalDefinitionLanguage.g:1101:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'def' ( (lv_type_2_0= ruleTypeRule ) ) ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( ( (lv_parameters_5_0= ruleParameterRule ) ) (otherlv_6= ',' ( (lv_parameters_7_0= ruleParameterRule ) ) )* )? otherlv_8= ')' otherlv_9= ';' )
            // InternalDefinitionLanguage.g:1102:3: ( (lv_constraints_0_0= ruleConstraintRule ) )* otherlv_1= 'def' ( (lv_type_2_0= ruleTypeRule ) ) ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( ( (lv_parameters_5_0= ruleParameterRule ) ) (otherlv_6= ',' ( (lv_parameters_7_0= ruleParameterRule ) ) )* )? otherlv_8= ')' otherlv_9= ';'
            {
            // InternalDefinitionLanguage.g:1102:3: ( (lv_constraints_0_0= ruleConstraintRule ) )*
            loop12:
            do {
                int alt12=2;
                int LA12_0 = input.LA(1);

                if ( (LA12_0==55) ) {
                    alt12=1;
                }


                switch (alt12) {
            	case 1 :
            	    // InternalDefinitionLanguage.g:1103:4: (lv_constraints_0_0= ruleConstraintRule )
            	    {
            	    // InternalDefinitionLanguage.g:1103:4: (lv_constraints_0_0= ruleConstraintRule )
            	    // InternalDefinitionLanguage.g:1104:5: lv_constraints_0_0= ruleConstraintRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getFunctionDefinitionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_17);
            	    lv_constraints_0_0=ruleConstraintRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getFunctionDefinitionRuleRule());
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

            otherlv_1=(Token)match(input,37,FOLLOW_13); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getFunctionDefinitionRuleAccess().getDefKeyword_1());
              		
            }
            // InternalDefinitionLanguage.g:1125:3: ( (lv_type_2_0= ruleTypeRule ) )
            // InternalDefinitionLanguage.g:1126:4: (lv_type_2_0= ruleTypeRule )
            {
            // InternalDefinitionLanguage.g:1126:4: (lv_type_2_0= ruleTypeRule )
            // InternalDefinitionLanguage.g:1127:5: lv_type_2_0= ruleTypeRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getFunctionDefinitionRuleAccess().getTypeTypeRuleParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_4);
            lv_type_2_0=ruleTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getFunctionDefinitionRuleRule());
              					}
              					set(
              						current,
              						"type",
              						lv_type_2_0,
              						"de.evoal.languages.dl.dsl.DefinitionLanguage.TypeRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalDefinitionLanguage.g:1144:3: ( (lv_name_3_0= ruleStringOrId ) )
            // InternalDefinitionLanguage.g:1145:4: (lv_name_3_0= ruleStringOrId )
            {
            // InternalDefinitionLanguage.g:1145:4: (lv_name_3_0= ruleStringOrId )
            // InternalDefinitionLanguage.g:1146:5: lv_name_3_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getFunctionDefinitionRuleAccess().getNameStringOrIdParserRuleCall_3_0());
              				
            }
            pushFollow(FOLLOW_18);
            lv_name_3_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getFunctionDefinitionRuleRule());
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

            otherlv_4=(Token)match(input,38,FOLLOW_19); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_4, grammarAccess.getFunctionDefinitionRuleAccess().getLeftParenthesisKeyword_4());
              		
            }
            // InternalDefinitionLanguage.g:1167:3: ( ( (lv_parameters_5_0= ruleParameterRule ) ) (otherlv_6= ',' ( (lv_parameters_7_0= ruleParameterRule ) ) )* )?
            int alt14=2;
            int LA14_0 = input.LA(1);

            if ( ((LA14_0>=25 && LA14_0<=36)||LA14_0==55) ) {
                alt14=1;
            }
            switch (alt14) {
                case 1 :
                    // InternalDefinitionLanguage.g:1168:4: ( (lv_parameters_5_0= ruleParameterRule ) ) (otherlv_6= ',' ( (lv_parameters_7_0= ruleParameterRule ) ) )*
                    {
                    // InternalDefinitionLanguage.g:1168:4: ( (lv_parameters_5_0= ruleParameterRule ) )
                    // InternalDefinitionLanguage.g:1169:5: (lv_parameters_5_0= ruleParameterRule )
                    {
                    // InternalDefinitionLanguage.g:1169:5: (lv_parameters_5_0= ruleParameterRule )
                    // InternalDefinitionLanguage.g:1170:6: lv_parameters_5_0= ruleParameterRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getFunctionDefinitionRuleAccess().getParametersParameterRuleParserRuleCall_5_0_0());
                      					
                    }
                    pushFollow(FOLLOW_20);
                    lv_parameters_5_0=ruleParameterRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getFunctionDefinitionRuleRule());
                      						}
                      						add(
                      							current,
                      							"parameters",
                      							lv_parameters_5_0,
                      							"de.evoal.languages.dl.dsl.DefinitionLanguage.ParameterRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }

                    // InternalDefinitionLanguage.g:1187:4: (otherlv_6= ',' ( (lv_parameters_7_0= ruleParameterRule ) ) )*
                    loop13:
                    do {
                        int alt13=2;
                        int LA13_0 = input.LA(1);

                        if ( (LA13_0==39) ) {
                            alt13=1;
                        }


                        switch (alt13) {
                    	case 1 :
                    	    // InternalDefinitionLanguage.g:1188:5: otherlv_6= ',' ( (lv_parameters_7_0= ruleParameterRule ) )
                    	    {
                    	    otherlv_6=(Token)match(input,39,FOLLOW_21); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_6, grammarAccess.getFunctionDefinitionRuleAccess().getCommaKeyword_5_1_0());
                    	      				
                    	    }
                    	    // InternalDefinitionLanguage.g:1192:5: ( (lv_parameters_7_0= ruleParameterRule ) )
                    	    // InternalDefinitionLanguage.g:1193:6: (lv_parameters_7_0= ruleParameterRule )
                    	    {
                    	    // InternalDefinitionLanguage.g:1193:6: (lv_parameters_7_0= ruleParameterRule )
                    	    // InternalDefinitionLanguage.g:1194:7: lv_parameters_7_0= ruleParameterRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getFunctionDefinitionRuleAccess().getParametersParameterRuleParserRuleCall_5_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_20);
                    	    lv_parameters_7_0=ruleParameterRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getFunctionDefinitionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"parameters",
                    	      								lv_parameters_7_0,
                    	      								"de.evoal.languages.dl.dsl.DefinitionLanguage.ParameterRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    break loop13;
                        }
                    } while (true);


                    }
                    break;

            }

            otherlv_8=(Token)match(input,40,FOLLOW_16); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_8, grammarAccess.getFunctionDefinitionRuleAccess().getRightParenthesisKeyword_6());
              		
            }
            otherlv_9=(Token)match(input,24,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_9, grammarAccess.getFunctionDefinitionRuleAccess().getSemicolonKeyword_7());
              		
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
    // $ANTLR end "ruleFunctionDefinitionRule"


    // $ANTLR start "entryRuleConstantDefinitionRule"
    // InternalDefinitionLanguage.g:1225:1: entryRuleConstantDefinitionRule returns [EObject current=null] : iv_ruleConstantDefinitionRule= ruleConstantDefinitionRule EOF ;
    public final EObject entryRuleConstantDefinitionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleConstantDefinitionRule = null;


        try {
            // InternalDefinitionLanguage.g:1225:63: (iv_ruleConstantDefinitionRule= ruleConstantDefinitionRule EOF )
            // InternalDefinitionLanguage.g:1226:2: iv_ruleConstantDefinitionRule= ruleConstantDefinitionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getConstantDefinitionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleConstantDefinitionRule=ruleConstantDefinitionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleConstantDefinitionRule; 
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
    // $ANTLR end "entryRuleConstantDefinitionRule"


    // $ANTLR start "ruleConstantDefinitionRule"
    // InternalDefinitionLanguage.g:1232:1: ruleConstantDefinitionRule returns [EObject current=null] : (otherlv_0= 'const' ( (lv_type_1_0= ruleTypeRule ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= ':=' ( (lv_value_4_0= ruleExpressionRule ) ) otherlv_5= ';' ) ;
    public final EObject ruleConstantDefinitionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_3=null;
        Token otherlv_5=null;
        EObject lv_type_1_0 = null;

        AntlrDatatypeRuleToken lv_name_2_0 = null;

        EObject lv_value_4_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1238:2: ( (otherlv_0= 'const' ( (lv_type_1_0= ruleTypeRule ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= ':=' ( (lv_value_4_0= ruleExpressionRule ) ) otherlv_5= ';' ) )
            // InternalDefinitionLanguage.g:1239:2: (otherlv_0= 'const' ( (lv_type_1_0= ruleTypeRule ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= ':=' ( (lv_value_4_0= ruleExpressionRule ) ) otherlv_5= ';' )
            {
            // InternalDefinitionLanguage.g:1239:2: (otherlv_0= 'const' ( (lv_type_1_0= ruleTypeRule ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= ':=' ( (lv_value_4_0= ruleExpressionRule ) ) otherlv_5= ';' )
            // InternalDefinitionLanguage.g:1240:3: otherlv_0= 'const' ( (lv_type_1_0= ruleTypeRule ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= ':=' ( (lv_value_4_0= ruleExpressionRule ) ) otherlv_5= ';'
            {
            otherlv_0=(Token)match(input,41,FOLLOW_13); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getConstantDefinitionRuleAccess().getConstKeyword_0());
              		
            }
            // InternalDefinitionLanguage.g:1244:3: ( (lv_type_1_0= ruleTypeRule ) )
            // InternalDefinitionLanguage.g:1245:4: (lv_type_1_0= ruleTypeRule )
            {
            // InternalDefinitionLanguage.g:1245:4: (lv_type_1_0= ruleTypeRule )
            // InternalDefinitionLanguage.g:1246:5: lv_type_1_0= ruleTypeRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getConstantDefinitionRuleAccess().getTypeTypeRuleParserRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_4);
            lv_type_1_0=ruleTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getConstantDefinitionRuleRule());
              					}
              					set(
              						current,
              						"type",
              						lv_type_1_0,
              						"de.evoal.languages.dl.dsl.DefinitionLanguage.TypeRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalDefinitionLanguage.g:1263:3: ( (lv_name_2_0= ruleStringOrId ) )
            // InternalDefinitionLanguage.g:1264:4: (lv_name_2_0= ruleStringOrId )
            {
            // InternalDefinitionLanguage.g:1264:4: (lv_name_2_0= ruleStringOrId )
            // InternalDefinitionLanguage.g:1265:5: lv_name_2_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getConstantDefinitionRuleAccess().getNameStringOrIdParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_22);
            lv_name_2_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getConstantDefinitionRuleRule());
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

            otherlv_3=(Token)match(input,23,FOLLOW_15); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getConstantDefinitionRuleAccess().getColonEqualsSignKeyword_3());
              		
            }
            // InternalDefinitionLanguage.g:1286:3: ( (lv_value_4_0= ruleExpressionRule ) )
            // InternalDefinitionLanguage.g:1287:4: (lv_value_4_0= ruleExpressionRule )
            {
            // InternalDefinitionLanguage.g:1287:4: (lv_value_4_0= ruleExpressionRule )
            // InternalDefinitionLanguage.g:1288:5: lv_value_4_0= ruleExpressionRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getConstantDefinitionRuleAccess().getValueExpressionRuleParserRuleCall_4_0());
              				
            }
            pushFollow(FOLLOW_16);
            lv_value_4_0=ruleExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getConstantDefinitionRuleRule());
              					}
              					set(
              						current,
              						"value",
              						lv_value_4_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_5=(Token)match(input,24,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_5, grammarAccess.getConstantDefinitionRuleAccess().getSemicolonKeyword_5());
              		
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
    // $ANTLR end "ruleConstantDefinitionRule"


    // $ANTLR start "entryRuleParameterRule"
    // InternalDefinitionLanguage.g:1313:1: entryRuleParameterRule returns [EObject current=null] : iv_ruleParameterRule= ruleParameterRule EOF ;
    public final EObject entryRuleParameterRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleParameterRule = null;


        try {
            // InternalDefinitionLanguage.g:1313:54: (iv_ruleParameterRule= ruleParameterRule EOF )
            // InternalDefinitionLanguage.g:1314:2: iv_ruleParameterRule= ruleParameterRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getParameterRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleParameterRule=ruleParameterRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleParameterRule; 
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
    // $ANTLR end "entryRuleParameterRule"


    // $ANTLR start "ruleParameterRule"
    // InternalDefinitionLanguage.g:1320:1: ruleParameterRule returns [EObject current=null] : ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_type_1_0= ruleTypeRule ) ) ( (lv_name_2_0= ruleStringOrId ) ) ) ;
    public final EObject ruleParameterRule() throws RecognitionException {
        EObject current = null;

        EObject lv_constraints_0_0 = null;

        EObject lv_type_1_0 = null;

        AntlrDatatypeRuleToken lv_name_2_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1326:2: ( ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_type_1_0= ruleTypeRule ) ) ( (lv_name_2_0= ruleStringOrId ) ) ) )
            // InternalDefinitionLanguage.g:1327:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_type_1_0= ruleTypeRule ) ) ( (lv_name_2_0= ruleStringOrId ) ) )
            {
            // InternalDefinitionLanguage.g:1327:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_type_1_0= ruleTypeRule ) ) ( (lv_name_2_0= ruleStringOrId ) ) )
            // InternalDefinitionLanguage.g:1328:3: ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_type_1_0= ruleTypeRule ) ) ( (lv_name_2_0= ruleStringOrId ) )
            {
            // InternalDefinitionLanguage.g:1328:3: ( (lv_constraints_0_0= ruleConstraintRule ) )*
            loop15:
            do {
                int alt15=2;
                int LA15_0 = input.LA(1);

                if ( (LA15_0==55) ) {
                    alt15=1;
                }


                switch (alt15) {
            	case 1 :
            	    // InternalDefinitionLanguage.g:1329:4: (lv_constraints_0_0= ruleConstraintRule )
            	    {
            	    // InternalDefinitionLanguage.g:1329:4: (lv_constraints_0_0= ruleConstraintRule )
            	    // InternalDefinitionLanguage.g:1330:5: lv_constraints_0_0= ruleConstraintRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getParameterRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_21);
            	    lv_constraints_0_0=ruleConstraintRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getParameterRuleRule());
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

            // InternalDefinitionLanguage.g:1347:3: ( (lv_type_1_0= ruleTypeRule ) )
            // InternalDefinitionLanguage.g:1348:4: (lv_type_1_0= ruleTypeRule )
            {
            // InternalDefinitionLanguage.g:1348:4: (lv_type_1_0= ruleTypeRule )
            // InternalDefinitionLanguage.g:1349:5: lv_type_1_0= ruleTypeRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getParameterRuleAccess().getTypeTypeRuleParserRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_4);
            lv_type_1_0=ruleTypeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getParameterRuleRule());
              					}
              					set(
              						current,
              						"type",
              						lv_type_1_0,
              						"de.evoal.languages.dl.dsl.DefinitionLanguage.TypeRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalDefinitionLanguage.g:1366:3: ( (lv_name_2_0= ruleStringOrId ) )
            // InternalDefinitionLanguage.g:1367:4: (lv_name_2_0= ruleStringOrId )
            {
            // InternalDefinitionLanguage.g:1367:4: (lv_name_2_0= ruleStringOrId )
            // InternalDefinitionLanguage.g:1368:5: lv_name_2_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getParameterRuleAccess().getNameStringOrIdParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_2);
            lv_name_2_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getParameterRuleRule());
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
    // $ANTLR end "ruleParameterRule"


    // $ANTLR start "entryRuleExpressionRule"
    // InternalDefinitionLanguage.g:1389:1: entryRuleExpressionRule returns [EObject current=null] : iv_ruleExpressionRule= ruleExpressionRule EOF ;
    public final EObject entryRuleExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:1389:55: (iv_ruleExpressionRule= ruleExpressionRule EOF )
            // InternalDefinitionLanguage.g:1390:2: iv_ruleExpressionRule= ruleExpressionRule EOF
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
    // InternalDefinitionLanguage.g:1396:1: ruleExpressionRule returns [EObject current=null] : this_OrExpressionRule_0= ruleOrExpressionRule ;
    public final EObject ruleExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_OrExpressionRule_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1402:2: (this_OrExpressionRule_0= ruleOrExpressionRule )
            // InternalDefinitionLanguage.g:1403:2: this_OrExpressionRule_0= ruleOrExpressionRule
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
    // InternalDefinitionLanguage.g:1417:1: entryRuleOrExpressionRule returns [EObject current=null] : iv_ruleOrExpressionRule= ruleOrExpressionRule EOF ;
    public final EObject entryRuleOrExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleOrExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:1417:57: (iv_ruleOrExpressionRule= ruleOrExpressionRule EOF )
            // InternalDefinitionLanguage.g:1418:2: iv_ruleOrExpressionRule= ruleOrExpressionRule EOF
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
    // InternalDefinitionLanguage.g:1424:1: ruleOrExpressionRule returns [EObject current=null] : (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? ) ;
    public final EObject ruleOrExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_XorExpressionRule_0 = null;

        EObject lv_subExpressions_3_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1430:2: ( (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? ) )
            // InternalDefinitionLanguage.g:1431:2: (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? )
            {
            // InternalDefinitionLanguage.g:1431:2: (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? )
            // InternalDefinitionLanguage.g:1432:3: this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getOrExpressionRuleAccess().getXorExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_23);
            this_XorExpressionRule_0=ruleXorExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_XorExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDefinitionLanguage.g:1443:3: ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )?
            int alt17=2;
            int LA17_0 = input.LA(1);

            if ( (LA17_0==42) ) {
                alt17=1;
            }
            switch (alt17) {
                case 1 :
                    // InternalDefinitionLanguage.g:1444:4: () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+
                    {
                    // InternalDefinitionLanguage.g:1444:4: ()
                    // InternalDefinitionLanguage.g:1445:5: 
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

                    // InternalDefinitionLanguage.g:1454:4: (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+
                    int cnt16=0;
                    loop16:
                    do {
                        int alt16=2;
                        int LA16_0 = input.LA(1);

                        if ( (LA16_0==42) ) {
                            alt16=1;
                        }


                        switch (alt16) {
                    	case 1 :
                    	    // InternalDefinitionLanguage.g:1455:5: otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) )
                    	    {
                    	    otherlv_2=(Token)match(input,42,FOLLOW_15); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_2, grammarAccess.getOrExpressionRuleAccess().getORKeyword_1_1_0());
                    	      				
                    	    }
                    	    // InternalDefinitionLanguage.g:1459:5: ( (lv_subExpressions_3_0= ruleXorExpressionRule ) )
                    	    // InternalDefinitionLanguage.g:1460:6: (lv_subExpressions_3_0= ruleXorExpressionRule )
                    	    {
                    	    // InternalDefinitionLanguage.g:1460:6: (lv_subExpressions_3_0= ruleXorExpressionRule )
                    	    // InternalDefinitionLanguage.g:1461:7: lv_subExpressions_3_0= ruleXorExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getOrExpressionRuleAccess().getSubExpressionsXorExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_23);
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
    // InternalDefinitionLanguage.g:1484:1: entryRuleXorExpressionRule returns [EObject current=null] : iv_ruleXorExpressionRule= ruleXorExpressionRule EOF ;
    public final EObject entryRuleXorExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleXorExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:1484:58: (iv_ruleXorExpressionRule= ruleXorExpressionRule EOF )
            // InternalDefinitionLanguage.g:1485:2: iv_ruleXorExpressionRule= ruleXorExpressionRule EOF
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
    // InternalDefinitionLanguage.g:1491:1: ruleXorExpressionRule returns [EObject current=null] : (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? ) ;
    public final EObject ruleXorExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_AndExpressionRule_0 = null;

        EObject lv_subExpressions_3_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1497:2: ( (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? ) )
            // InternalDefinitionLanguage.g:1498:2: (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? )
            {
            // InternalDefinitionLanguage.g:1498:2: (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? )
            // InternalDefinitionLanguage.g:1499:3: this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getXorExpressionRuleAccess().getAndExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_24);
            this_AndExpressionRule_0=ruleAndExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_AndExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDefinitionLanguage.g:1510:3: ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )?
            int alt19=2;
            int LA19_0 = input.LA(1);

            if ( (LA19_0==43) ) {
                alt19=1;
            }
            switch (alt19) {
                case 1 :
                    // InternalDefinitionLanguage.g:1511:4: () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+
                    {
                    // InternalDefinitionLanguage.g:1511:4: ()
                    // InternalDefinitionLanguage.g:1512:5: 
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

                    // InternalDefinitionLanguage.g:1521:4: (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+
                    int cnt18=0;
                    loop18:
                    do {
                        int alt18=2;
                        int LA18_0 = input.LA(1);

                        if ( (LA18_0==43) ) {
                            alt18=1;
                        }


                        switch (alt18) {
                    	case 1 :
                    	    // InternalDefinitionLanguage.g:1522:5: otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) )
                    	    {
                    	    otherlv_2=(Token)match(input,43,FOLLOW_15); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_2, grammarAccess.getXorExpressionRuleAccess().getXORKeyword_1_1_0());
                    	      				
                    	    }
                    	    // InternalDefinitionLanguage.g:1526:5: ( (lv_subExpressions_3_0= ruleAndExpressionRule ) )
                    	    // InternalDefinitionLanguage.g:1527:6: (lv_subExpressions_3_0= ruleAndExpressionRule )
                    	    {
                    	    // InternalDefinitionLanguage.g:1527:6: (lv_subExpressions_3_0= ruleAndExpressionRule )
                    	    // InternalDefinitionLanguage.g:1528:7: lv_subExpressions_3_0= ruleAndExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getXorExpressionRuleAccess().getSubExpressionsAndExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_24);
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
    // InternalDefinitionLanguage.g:1551:1: entryRuleAndExpressionRule returns [EObject current=null] : iv_ruleAndExpressionRule= ruleAndExpressionRule EOF ;
    public final EObject entryRuleAndExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAndExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:1551:58: (iv_ruleAndExpressionRule= ruleAndExpressionRule EOF )
            // InternalDefinitionLanguage.g:1552:2: iv_ruleAndExpressionRule= ruleAndExpressionRule EOF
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
    // InternalDefinitionLanguage.g:1558:1: ruleAndExpressionRule returns [EObject current=null] : (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? ) ;
    public final EObject ruleAndExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_NotExpressionRule_0 = null;

        EObject lv_subExpressions_3_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1564:2: ( (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? ) )
            // InternalDefinitionLanguage.g:1565:2: (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? )
            {
            // InternalDefinitionLanguage.g:1565:2: (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? )
            // InternalDefinitionLanguage.g:1566:3: this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getAndExpressionRuleAccess().getNotExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_25);
            this_NotExpressionRule_0=ruleNotExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_NotExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDefinitionLanguage.g:1577:3: ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )?
            int alt21=2;
            int LA21_0 = input.LA(1);

            if ( (LA21_0==44) ) {
                alt21=1;
            }
            switch (alt21) {
                case 1 :
                    // InternalDefinitionLanguage.g:1578:4: () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+
                    {
                    // InternalDefinitionLanguage.g:1578:4: ()
                    // InternalDefinitionLanguage.g:1579:5: 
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

                    // InternalDefinitionLanguage.g:1588:4: (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+
                    int cnt20=0;
                    loop20:
                    do {
                        int alt20=2;
                        int LA20_0 = input.LA(1);

                        if ( (LA20_0==44) ) {
                            alt20=1;
                        }


                        switch (alt20) {
                    	case 1 :
                    	    // InternalDefinitionLanguage.g:1589:5: otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) )
                    	    {
                    	    otherlv_2=(Token)match(input,44,FOLLOW_15); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_2, grammarAccess.getAndExpressionRuleAccess().getANDKeyword_1_1_0());
                    	      				
                    	    }
                    	    // InternalDefinitionLanguage.g:1593:5: ( (lv_subExpressions_3_0= ruleNotExpressionRule ) )
                    	    // InternalDefinitionLanguage.g:1594:6: (lv_subExpressions_3_0= ruleNotExpressionRule )
                    	    {
                    	    // InternalDefinitionLanguage.g:1594:6: (lv_subExpressions_3_0= ruleNotExpressionRule )
                    	    // InternalDefinitionLanguage.g:1595:7: lv_subExpressions_3_0= ruleNotExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getAndExpressionRuleAccess().getSubExpressionsNotExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_25);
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
    // InternalDefinitionLanguage.g:1618:1: entryRuleNotExpressionRule returns [EObject current=null] : iv_ruleNotExpressionRule= ruleNotExpressionRule EOF ;
    public final EObject entryRuleNotExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleNotExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:1618:58: (iv_ruleNotExpressionRule= ruleNotExpressionRule EOF )
            // InternalDefinitionLanguage.g:1619:2: iv_ruleNotExpressionRule= ruleNotExpressionRule EOF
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
    // InternalDefinitionLanguage.g:1625:1: ruleNotExpressionRule returns [EObject current=null] : (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) ) ;
    public final EObject ruleNotExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_ComparisonExpressionRule_0 = null;

        EObject lv_operand_3_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1631:2: ( (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) ) )
            // InternalDefinitionLanguage.g:1632:2: (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) )
            {
            // InternalDefinitionLanguage.g:1632:2: (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) )
            int alt22=2;
            int LA22_0 = input.LA(1);

            if ( ((LA22_0>=RULE_STRING && LA22_0<=RULE_QUOTED_ID)||LA22_0==26||(LA22_0>=28 && LA22_0<=29)||LA22_0==38||LA22_0==47||LA22_0==49||(LA22_0>=53 && LA22_0<=54)||(LA22_0>=64 && LA22_0<=65)) ) {
                alt22=1;
            }
            else if ( (LA22_0==45) ) {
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
                    // InternalDefinitionLanguage.g:1633:3: this_ComparisonExpressionRule_0= ruleComparisonExpressionRule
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
                    // InternalDefinitionLanguage.g:1645:3: ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) )
                    {
                    // InternalDefinitionLanguage.g:1645:3: ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) )
                    // InternalDefinitionLanguage.g:1646:4: () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) )
                    {
                    // InternalDefinitionLanguage.g:1646:4: ()
                    // InternalDefinitionLanguage.g:1647:5: 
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

                    otherlv_2=(Token)match(input,45,FOLLOW_26); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_2, grammarAccess.getNotExpressionRuleAccess().getExclamationMarkKeyword_1_1());
                      			
                    }
                    // InternalDefinitionLanguage.g:1660:4: ( (lv_operand_3_0= ruleComparisonExpressionRule ) )
                    // InternalDefinitionLanguage.g:1661:5: (lv_operand_3_0= ruleComparisonExpressionRule )
                    {
                    // InternalDefinitionLanguage.g:1661:5: (lv_operand_3_0= ruleComparisonExpressionRule )
                    // InternalDefinitionLanguage.g:1662:6: lv_operand_3_0= ruleComparisonExpressionRule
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
    // InternalDefinitionLanguage.g:1684:1: entryRuleComparisonExpressionRule returns [EObject current=null] : iv_ruleComparisonExpressionRule= ruleComparisonExpressionRule EOF ;
    public final EObject entryRuleComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleComparisonExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:1684:65: (iv_ruleComparisonExpressionRule= ruleComparisonExpressionRule EOF )
            // InternalDefinitionLanguage.g:1685:2: iv_ruleComparisonExpressionRule= ruleComparisonExpressionRule EOF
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
    // InternalDefinitionLanguage.g:1691:1: ruleComparisonExpressionRule returns [EObject current=null] : (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? ) ;
    public final EObject ruleComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_AddOrSubtractExpressionRule_0 = null;

        EObject lv_comparison_2_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1697:2: ( (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? ) )
            // InternalDefinitionLanguage.g:1698:2: (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? )
            {
            // InternalDefinitionLanguage.g:1698:2: (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? )
            // InternalDefinitionLanguage.g:1699:3: this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getComparisonExpressionRuleAccess().getAddOrSubtractExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_27);
            this_AddOrSubtractExpressionRule_0=ruleAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_AddOrSubtractExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDefinitionLanguage.g:1710:3: ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )?
            int alt24=2;
            int LA24_0 = input.LA(1);

            if ( ((LA24_0>=58 && LA24_0<=63)) ) {
                alt24=1;
            }
            switch (alt24) {
                case 1 :
                    // InternalDefinitionLanguage.g:1711:4: () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+
                    {
                    // InternalDefinitionLanguage.g:1711:4: ()
                    // InternalDefinitionLanguage.g:1712:5: 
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

                    // InternalDefinitionLanguage.g:1721:4: ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+
                    int cnt23=0;
                    loop23:
                    do {
                        int alt23=2;
                        int LA23_0 = input.LA(1);

                        if ( ((LA23_0>=58 && LA23_0<=63)) ) {
                            alt23=1;
                        }


                        switch (alt23) {
                    	case 1 :
                    	    // InternalDefinitionLanguage.g:1722:5: (lv_comparison_2_0= rulePartialComparisonExpressionRule )
                    	    {
                    	    // InternalDefinitionLanguage.g:1722:5: (lv_comparison_2_0= rulePartialComparisonExpressionRule )
                    	    // InternalDefinitionLanguage.g:1723:6: lv_comparison_2_0= rulePartialComparisonExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      						newCompositeNode(grammarAccess.getComparisonExpressionRuleAccess().getComparisonPartialComparisonExpressionRuleParserRuleCall_1_1_0());
                    	      					
                    	    }
                    	    pushFollow(FOLLOW_27);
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
    // InternalDefinitionLanguage.g:1745:1: entryRulePartialComparisonExpressionRule returns [EObject current=null] : iv_rulePartialComparisonExpressionRule= rulePartialComparisonExpressionRule EOF ;
    public final EObject entryRulePartialComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePartialComparisonExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:1745:72: (iv_rulePartialComparisonExpressionRule= rulePartialComparisonExpressionRule EOF )
            // InternalDefinitionLanguage.g:1746:2: iv_rulePartialComparisonExpressionRule= rulePartialComparisonExpressionRule EOF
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
    // InternalDefinitionLanguage.g:1752:1: rulePartialComparisonExpressionRule returns [EObject current=null] : ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) ) ;
    public final EObject rulePartialComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        Enumerator lv_operator_0_0 = null;

        EObject lv_subExpression_1_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1758:2: ( ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) ) )
            // InternalDefinitionLanguage.g:1759:2: ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) )
            {
            // InternalDefinitionLanguage.g:1759:2: ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) )
            // InternalDefinitionLanguage.g:1760:3: ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) )
            {
            // InternalDefinitionLanguage.g:1760:3: ( (lv_operator_0_0= ruleComparisonOperatorRule ) )
            // InternalDefinitionLanguage.g:1761:4: (lv_operator_0_0= ruleComparisonOperatorRule )
            {
            // InternalDefinitionLanguage.g:1761:4: (lv_operator_0_0= ruleComparisonOperatorRule )
            // InternalDefinitionLanguage.g:1762:5: lv_operator_0_0= ruleComparisonOperatorRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getPartialComparisonExpressionRuleAccess().getOperatorComparisonOperatorRuleEnumRuleCall_0_0());
              				
            }
            pushFollow(FOLLOW_26);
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

            // InternalDefinitionLanguage.g:1779:3: ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) )
            // InternalDefinitionLanguage.g:1780:4: (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule )
            {
            // InternalDefinitionLanguage.g:1780:4: (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule )
            // InternalDefinitionLanguage.g:1781:5: lv_subExpression_1_0= ruleAddOrSubtractExpressionRule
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
    // InternalDefinitionLanguage.g:1802:1: entryRuleAddOrSubtractExpressionRule returns [EObject current=null] : iv_ruleAddOrSubtractExpressionRule= ruleAddOrSubtractExpressionRule EOF ;
    public final EObject entryRuleAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAddOrSubtractExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:1802:68: (iv_ruleAddOrSubtractExpressionRule= ruleAddOrSubtractExpressionRule EOF )
            // InternalDefinitionLanguage.g:1803:2: iv_ruleAddOrSubtractExpressionRule= ruleAddOrSubtractExpressionRule EOF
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
    // InternalDefinitionLanguage.g:1809:1: ruleAddOrSubtractExpressionRule returns [EObject current=null] : (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? ) ;
    public final EObject ruleAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_MultiplyDivideModuloExpressionRule_0 = null;

        Enumerator lv_operators_2_0 = null;

        EObject lv_operands_3_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1815:2: ( (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? ) )
            // InternalDefinitionLanguage.g:1816:2: (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? )
            {
            // InternalDefinitionLanguage.g:1816:2: (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? )
            // InternalDefinitionLanguage.g:1817:3: this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getAddOrSubtractExpressionRuleAccess().getMultiplyDivideModuloExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_28);
            this_MultiplyDivideModuloExpressionRule_0=ruleMultiplyDivideModuloExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_MultiplyDivideModuloExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDefinitionLanguage.g:1828:3: ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )?
            int alt26=2;
            int LA26_0 = input.LA(1);

            if ( ((LA26_0>=64 && LA26_0<=65)) ) {
                alt26=1;
            }
            switch (alt26) {
                case 1 :
                    // InternalDefinitionLanguage.g:1829:4: () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+
                    {
                    // InternalDefinitionLanguage.g:1829:4: ()
                    // InternalDefinitionLanguage.g:1830:5: 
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

                    // InternalDefinitionLanguage.g:1839:4: ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+
                    int cnt25=0;
                    loop25:
                    do {
                        int alt25=2;
                        int LA25_0 = input.LA(1);

                        if ( ((LA25_0>=64 && LA25_0<=65)) ) {
                            alt25=1;
                        }


                        switch (alt25) {
                    	case 1 :
                    	    // InternalDefinitionLanguage.g:1840:5: ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) )
                    	    {
                    	    // InternalDefinitionLanguage.g:1840:5: ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )
                    	    // InternalDefinitionLanguage.g:1841:6: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    {
                    	    // InternalDefinitionLanguage.g:1841:6: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    // InternalDefinitionLanguage.g:1842:7: lv_operators_2_0= ruleAddOrSubtractOperatorRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperatorsAddOrSubtractOperatorRuleEnumRuleCall_1_1_0_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_26);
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

                    	    // InternalDefinitionLanguage.g:1859:5: ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) )
                    	    // InternalDefinitionLanguage.g:1860:6: (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule )
                    	    {
                    	    // InternalDefinitionLanguage.g:1860:6: (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule )
                    	    // InternalDefinitionLanguage.g:1861:7: lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperandsMultiplyDivideModuloExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_28);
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
    // InternalDefinitionLanguage.g:1884:1: entryRuleMultiplyDivideModuloExpressionRule returns [EObject current=null] : iv_ruleMultiplyDivideModuloExpressionRule= ruleMultiplyDivideModuloExpressionRule EOF ;
    public final EObject entryRuleMultiplyDivideModuloExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleMultiplyDivideModuloExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:1884:75: (iv_ruleMultiplyDivideModuloExpressionRule= ruleMultiplyDivideModuloExpressionRule EOF )
            // InternalDefinitionLanguage.g:1885:2: iv_ruleMultiplyDivideModuloExpressionRule= ruleMultiplyDivideModuloExpressionRule EOF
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
    // InternalDefinitionLanguage.g:1891:1: ruleMultiplyDivideModuloExpressionRule returns [EObject current=null] : (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? ) ;
    public final EObject ruleMultiplyDivideModuloExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_PowerOfExpressionRule_0 = null;

        Enumerator lv_operators_2_0 = null;

        EObject lv_operands_3_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1897:2: ( (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? ) )
            // InternalDefinitionLanguage.g:1898:2: (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? )
            {
            // InternalDefinitionLanguage.g:1898:2: (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? )
            // InternalDefinitionLanguage.g:1899:3: this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getPowerOfExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_29);
            this_PowerOfExpressionRule_0=rulePowerOfExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_PowerOfExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDefinitionLanguage.g:1910:3: ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )?
            int alt28=2;
            int LA28_0 = input.LA(1);

            if ( ((LA28_0>=66 && LA28_0<=68)) ) {
                alt28=1;
            }
            switch (alt28) {
                case 1 :
                    // InternalDefinitionLanguage.g:1911:4: () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+
                    {
                    // InternalDefinitionLanguage.g:1911:4: ()
                    // InternalDefinitionLanguage.g:1912:5: 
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

                    // InternalDefinitionLanguage.g:1921:4: ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+
                    int cnt27=0;
                    loop27:
                    do {
                        int alt27=2;
                        int LA27_0 = input.LA(1);

                        if ( ((LA27_0>=66 && LA27_0<=68)) ) {
                            alt27=1;
                        }


                        switch (alt27) {
                    	case 1 :
                    	    // InternalDefinitionLanguage.g:1922:5: ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) )
                    	    {
                    	    // InternalDefinitionLanguage.g:1922:5: ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) )
                    	    // InternalDefinitionLanguage.g:1923:6: (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule )
                    	    {
                    	    // InternalDefinitionLanguage.g:1923:6: (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule )
                    	    // InternalDefinitionLanguage.g:1924:7: lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperatorsMultiplyDivideModuloOperatorRuleEnumRuleCall_1_1_0_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_26);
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

                    	    // InternalDefinitionLanguage.g:1941:5: ( (lv_operands_3_0= rulePowerOfExpressionRule ) )
                    	    // InternalDefinitionLanguage.g:1942:6: (lv_operands_3_0= rulePowerOfExpressionRule )
                    	    {
                    	    // InternalDefinitionLanguage.g:1942:6: (lv_operands_3_0= rulePowerOfExpressionRule )
                    	    // InternalDefinitionLanguage.g:1943:7: lv_operands_3_0= rulePowerOfExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperandsPowerOfExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_29);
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
    // InternalDefinitionLanguage.g:1966:1: entryRulePowerOfExpressionRule returns [EObject current=null] : iv_rulePowerOfExpressionRule= rulePowerOfExpressionRule EOF ;
    public final EObject entryRulePowerOfExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePowerOfExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:1966:62: (iv_rulePowerOfExpressionRule= rulePowerOfExpressionRule EOF )
            // InternalDefinitionLanguage.g:1967:2: iv_rulePowerOfExpressionRule= rulePowerOfExpressionRule EOF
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
    // InternalDefinitionLanguage.g:1973:1: rulePowerOfExpressionRule returns [EObject current=null] : (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? ) ;
    public final EObject rulePowerOfExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_UnaryAddOrSubtractExpressionRule_0 = null;

        EObject lv_rightOperand_3_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:1979:2: ( (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? ) )
            // InternalDefinitionLanguage.g:1980:2: (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? )
            {
            // InternalDefinitionLanguage.g:1980:2: (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? )
            // InternalDefinitionLanguage.g:1981:3: this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getPowerOfExpressionRuleAccess().getUnaryAddOrSubtractExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_30);
            this_UnaryAddOrSubtractExpressionRule_0=ruleUnaryAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_UnaryAddOrSubtractExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDefinitionLanguage.g:1992:3: ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )?
            int alt29=2;
            int LA29_0 = input.LA(1);

            if ( (LA29_0==46) ) {
                alt29=1;
            }
            switch (alt29) {
                case 1 :
                    // InternalDefinitionLanguage.g:1993:4: () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) )
                    {
                    // InternalDefinitionLanguage.g:1993:4: ()
                    // InternalDefinitionLanguage.g:1994:5: 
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

                    otherlv_2=(Token)match(input,46,FOLLOW_26); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_2, grammarAccess.getPowerOfExpressionRuleAccess().getCircumflexAccentKeyword_1_1());
                      			
                    }
                    // InternalDefinitionLanguage.g:2007:4: ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) )
                    // InternalDefinitionLanguage.g:2008:5: (lv_rightOperand_3_0= rulePowerOfExpressionRule )
                    {
                    // InternalDefinitionLanguage.g:2008:5: (lv_rightOperand_3_0= rulePowerOfExpressionRule )
                    // InternalDefinitionLanguage.g:2009:6: lv_rightOperand_3_0= rulePowerOfExpressionRule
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
    // InternalDefinitionLanguage.g:2031:1: entryRuleUnaryAddOrSubtractExpressionRule returns [EObject current=null] : iv_ruleUnaryAddOrSubtractExpressionRule= ruleUnaryAddOrSubtractExpressionRule EOF ;
    public final EObject entryRuleUnaryAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleUnaryAddOrSubtractExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:2031:73: (iv_ruleUnaryAddOrSubtractExpressionRule= ruleUnaryAddOrSubtractExpressionRule EOF )
            // InternalDefinitionLanguage.g:2032:2: iv_ruleUnaryAddOrSubtractExpressionRule= ruleUnaryAddOrSubtractExpressionRule EOF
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
    // InternalDefinitionLanguage.g:2038:1: ruleUnaryAddOrSubtractExpressionRule returns [EObject current=null] : (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) ) ;
    public final EObject ruleUnaryAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_PrimaryExpressionRule_0 = null;

        Enumerator lv_operators_2_0 = null;

        EObject lv_subExpression_3_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2044:2: ( (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) ) )
            // InternalDefinitionLanguage.g:2045:2: (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) )
            {
            // InternalDefinitionLanguage.g:2045:2: (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) )
            int alt31=2;
            int LA31_0 = input.LA(1);

            if ( ((LA31_0>=RULE_STRING && LA31_0<=RULE_QUOTED_ID)||LA31_0==26||(LA31_0>=28 && LA31_0<=29)||LA31_0==38||LA31_0==47||LA31_0==49||(LA31_0>=53 && LA31_0<=54)) ) {
                alt31=1;
            }
            else if ( ((LA31_0>=64 && LA31_0<=65)) ) {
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
                    // InternalDefinitionLanguage.g:2046:3: this_PrimaryExpressionRule_0= rulePrimaryExpressionRule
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
                    // InternalDefinitionLanguage.g:2058:3: ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) )
                    {
                    // InternalDefinitionLanguage.g:2058:3: ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) )
                    // InternalDefinitionLanguage.g:2059:4: () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) )
                    {
                    // InternalDefinitionLanguage.g:2059:4: ()
                    // InternalDefinitionLanguage.g:2060:5: 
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

                    // InternalDefinitionLanguage.g:2069:4: ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+
                    int cnt30=0;
                    loop30:
                    do {
                        int alt30=2;
                        int LA30_0 = input.LA(1);

                        if ( ((LA30_0>=64 && LA30_0<=65)) ) {
                            alt30=1;
                        }


                        switch (alt30) {
                    	case 1 :
                    	    // InternalDefinitionLanguage.g:2070:5: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    {
                    	    // InternalDefinitionLanguage.g:2070:5: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    // InternalDefinitionLanguage.g:2071:6: lv_operators_2_0= ruleAddOrSubtractOperatorRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      						newCompositeNode(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getOperatorsAddOrSubtractOperatorRuleEnumRuleCall_1_1_0());
                    	      					
                    	    }
                    	    pushFollow(FOLLOW_26);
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

                    // InternalDefinitionLanguage.g:2088:4: ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) )
                    // InternalDefinitionLanguage.g:2089:5: (lv_subExpression_3_0= rulePrimaryExpressionRule )
                    {
                    // InternalDefinitionLanguage.g:2089:5: (lv_subExpression_3_0= rulePrimaryExpressionRule )
                    // InternalDefinitionLanguage.g:2090:6: lv_subExpression_3_0= rulePrimaryExpressionRule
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
    // InternalDefinitionLanguage.g:2112:1: entryRulePrimaryExpressionRule returns [EObject current=null] : iv_rulePrimaryExpressionRule= rulePrimaryExpressionRule EOF ;
    public final EObject entryRulePrimaryExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePrimaryExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:2112:62: (iv_rulePrimaryExpressionRule= rulePrimaryExpressionRule EOF )
            // InternalDefinitionLanguage.g:2113:2: iv_rulePrimaryExpressionRule= rulePrimaryExpressionRule EOF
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
    // InternalDefinitionLanguage.g:2119:1: rulePrimaryExpressionRule returns [EObject current=null] : (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule ) ;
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
            // InternalDefinitionLanguage.g:2125:2: ( (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule ) )
            // InternalDefinitionLanguage.g:2126:2: (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule )
            {
            // InternalDefinitionLanguage.g:2126:2: (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule )
            int alt32=6;
            alt32 = dfa32.predict(input);
            switch (alt32) {
                case 1 :
                    // InternalDefinitionLanguage.g:2127:3: this_ArrayRule_0= ruleArrayRule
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
                    // InternalDefinitionLanguage.g:2139:3: this_CallRule_1= ruleCallRule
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
                    // InternalDefinitionLanguage.g:2151:3: this_LiteralRule_2= ruleLiteralRule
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
                    // InternalDefinitionLanguage.g:2163:3: (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' )
                    {
                    // InternalDefinitionLanguage.g:2163:3: (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' )
                    // InternalDefinitionLanguage.g:2164:4: otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')'
                    {
                    otherlv_3=(Token)match(input,38,FOLLOW_15); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_3, grammarAccess.getPrimaryExpressionRuleAccess().getLeftParenthesisKeyword_3_0());
                      			
                    }
                    if ( state.backtracking==0 ) {

                      				/* */
                      			
                    }
                    if ( state.backtracking==0 ) {

                      				newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getExpressionRuleParserRuleCall_3_1());
                      			
                    }
                    pushFollow(FOLLOW_31);
                    this_ExpressionRule_4=ruleExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = this_ExpressionRule_4;
                      				afterParserOrEnumRuleCall();
                      			
                    }
                    otherlv_5=(Token)match(input,40,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_5, grammarAccess.getPrimaryExpressionRuleAccess().getRightParenthesisKeyword_3_2());
                      			
                    }

                    }


                    }
                    break;
                case 5 :
                    // InternalDefinitionLanguage.g:2185:3: this_PathExpressionRule_6= rulePathExpressionRule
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
                    // InternalDefinitionLanguage.g:2197:3: this_ReferenceRule_7= ruleReferenceRule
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
    // InternalDefinitionLanguage.g:2212:1: entryRuleArrayRule returns [EObject current=null] : iv_ruleArrayRule= ruleArrayRule EOF ;
    public final EObject entryRuleArrayRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleArrayRule = null;


        try {
            // InternalDefinitionLanguage.g:2212:50: (iv_ruleArrayRule= ruleArrayRule EOF )
            // InternalDefinitionLanguage.g:2213:2: iv_ruleArrayRule= ruleArrayRule EOF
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
    // InternalDefinitionLanguage.g:2219:1: ruleArrayRule returns [EObject current=null] : ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' ) ;
    public final EObject ruleArrayRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_5=null;
        EObject lv_values_2_0 = null;

        EObject lv_values_4_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2225:2: ( ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' ) )
            // InternalDefinitionLanguage.g:2226:2: ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' )
            {
            // InternalDefinitionLanguage.g:2226:2: ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' )
            // InternalDefinitionLanguage.g:2227:3: () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']'
            {
            // InternalDefinitionLanguage.g:2227:3: ()
            // InternalDefinitionLanguage.g:2228:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getArrayRuleAccess().getArrayAction_0(),
              					current);
              			
            }

            }

            otherlv_1=(Token)match(input,47,FOLLOW_32); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getArrayRuleAccess().getLeftSquareBracketKeyword_1());
              		
            }
            // InternalDefinitionLanguage.g:2241:3: ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )?
            int alt34=2;
            int LA34_0 = input.LA(1);

            if ( ((LA34_0>=RULE_STRING && LA34_0<=RULE_QUOTED_ID)||LA34_0==26||(LA34_0>=28 && LA34_0<=29)||LA34_0==38||LA34_0==45||LA34_0==47||LA34_0==49||(LA34_0>=53 && LA34_0<=54)||(LA34_0>=64 && LA34_0<=65)) ) {
                alt34=1;
            }
            switch (alt34) {
                case 1 :
                    // InternalDefinitionLanguage.g:2242:4: ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )*
                    {
                    // InternalDefinitionLanguage.g:2242:4: ( (lv_values_2_0= ruleExpressionRule ) )
                    // InternalDefinitionLanguage.g:2243:5: (lv_values_2_0= ruleExpressionRule )
                    {
                    // InternalDefinitionLanguage.g:2243:5: (lv_values_2_0= ruleExpressionRule )
                    // InternalDefinitionLanguage.g:2244:6: lv_values_2_0= ruleExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getArrayRuleAccess().getValuesExpressionRuleParserRuleCall_2_0_0());
                      					
                    }
                    pushFollow(FOLLOW_33);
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

                    // InternalDefinitionLanguage.g:2261:4: (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )*
                    loop33:
                    do {
                        int alt33=2;
                        int LA33_0 = input.LA(1);

                        if ( (LA33_0==39) ) {
                            alt33=1;
                        }


                        switch (alt33) {
                    	case 1 :
                    	    // InternalDefinitionLanguage.g:2262:5: otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) )
                    	    {
                    	    otherlv_3=(Token)match(input,39,FOLLOW_15); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_3, grammarAccess.getArrayRuleAccess().getCommaKeyword_2_1_0());
                    	      				
                    	    }
                    	    // InternalDefinitionLanguage.g:2266:5: ( (lv_values_4_0= ruleExpressionRule ) )
                    	    // InternalDefinitionLanguage.g:2267:6: (lv_values_4_0= ruleExpressionRule )
                    	    {
                    	    // InternalDefinitionLanguage.g:2267:6: (lv_values_4_0= ruleExpressionRule )
                    	    // InternalDefinitionLanguage.g:2268:7: lv_values_4_0= ruleExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getArrayRuleAccess().getValuesExpressionRuleParserRuleCall_2_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_33);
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

            otherlv_5=(Token)match(input,48,FOLLOW_2); if (state.failed) return current;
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
    // InternalDefinitionLanguage.g:2295:1: entryRulePathExpressionRule returns [EObject current=null] : iv_rulePathExpressionRule= rulePathExpressionRule EOF ;
    public final EObject entryRulePathExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePathExpressionRule = null;


        try {
            // InternalDefinitionLanguage.g:2295:59: (iv_rulePathExpressionRule= rulePathExpressionRule EOF )
            // InternalDefinitionLanguage.g:2296:2: iv_rulePathExpressionRule= rulePathExpressionRule EOF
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
    // InternalDefinitionLanguage.g:2302:1: rulePathExpressionRule returns [EObject current=null] : (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) ) ;
    public final EObject rulePathExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token lv_path_1_0=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2308:2: ( (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) ) )
            // InternalDefinitionLanguage.g:2309:2: (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) )
            {
            // InternalDefinitionLanguage.g:2309:2: (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) )
            // InternalDefinitionLanguage.g:2310:3: otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) )
            {
            otherlv_0=(Token)match(input,29,FOLLOW_34); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getPathExpressionRuleAccess().getPathKeyword_0());
              		
            }
            // InternalDefinitionLanguage.g:2314:3: ( (lv_path_1_0= RULE_STRING ) )
            // InternalDefinitionLanguage.g:2315:4: (lv_path_1_0= RULE_STRING )
            {
            // InternalDefinitionLanguage.g:2315:4: (lv_path_1_0= RULE_STRING )
            // InternalDefinitionLanguage.g:2316:5: lv_path_1_0= RULE_STRING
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
    // InternalDefinitionLanguage.g:2336:1: entryRuleCallRule returns [EObject current=null] : iv_ruleCallRule= ruleCallRule EOF ;
    public final EObject entryRuleCallRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleCallRule = null;


        try {
            // InternalDefinitionLanguage.g:2336:49: (iv_ruleCallRule= ruleCallRule EOF )
            // InternalDefinitionLanguage.g:2337:2: iv_ruleCallRule= ruleCallRule EOF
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
    // InternalDefinitionLanguage.g:2343:1: ruleCallRule returns [EObject current=null] : ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' ) ;
    public final EObject ruleCallRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_5=null;
        EObject lv_parameters_2_0 = null;

        EObject lv_parameters_4_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2349:2: ( ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' ) )
            // InternalDefinitionLanguage.g:2350:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' )
            {
            // InternalDefinitionLanguage.g:2350:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' )
            // InternalDefinitionLanguage.g:2351:3: ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')'
            {
            // InternalDefinitionLanguage.g:2351:3: ( ( ruleQualifiedName ) )
            // InternalDefinitionLanguage.g:2352:4: ( ruleQualifiedName )
            {
            // InternalDefinitionLanguage.g:2352:4: ( ruleQualifiedName )
            // InternalDefinitionLanguage.g:2353:5: ruleQualifiedName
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
            pushFollow(FOLLOW_18);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_1=(Token)match(input,38,FOLLOW_35); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getCallRuleAccess().getLeftParenthesisKeyword_1());
              		
            }
            // InternalDefinitionLanguage.g:2374:3: ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )?
            int alt36=2;
            int LA36_0 = input.LA(1);

            if ( ((LA36_0>=RULE_STRING && LA36_0<=RULE_QUOTED_ID)||LA36_0==26||(LA36_0>=28 && LA36_0<=29)||LA36_0==38||LA36_0==45||LA36_0==47||LA36_0==49||(LA36_0>=53 && LA36_0<=54)||(LA36_0>=64 && LA36_0<=65)) ) {
                alt36=1;
            }
            switch (alt36) {
                case 1 :
                    // InternalDefinitionLanguage.g:2375:4: ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )*
                    {
                    // InternalDefinitionLanguage.g:2375:4: ( (lv_parameters_2_0= ruleExpressionRule ) )
                    // InternalDefinitionLanguage.g:2376:5: (lv_parameters_2_0= ruleExpressionRule )
                    {
                    // InternalDefinitionLanguage.g:2376:5: (lv_parameters_2_0= ruleExpressionRule )
                    // InternalDefinitionLanguage.g:2377:6: lv_parameters_2_0= ruleExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getCallRuleAccess().getParametersExpressionRuleParserRuleCall_2_0_0());
                      					
                    }
                    pushFollow(FOLLOW_20);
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

                    // InternalDefinitionLanguage.g:2394:4: (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )*
                    loop35:
                    do {
                        int alt35=2;
                        int LA35_0 = input.LA(1);

                        if ( (LA35_0==39) ) {
                            alt35=1;
                        }


                        switch (alt35) {
                    	case 1 :
                    	    // InternalDefinitionLanguage.g:2395:5: otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) )
                    	    {
                    	    otherlv_3=(Token)match(input,39,FOLLOW_15); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_3, grammarAccess.getCallRuleAccess().getCommaKeyword_2_1_0());
                    	      				
                    	    }
                    	    // InternalDefinitionLanguage.g:2399:5: ( (lv_parameters_4_0= ruleExpressionRule ) )
                    	    // InternalDefinitionLanguage.g:2400:6: (lv_parameters_4_0= ruleExpressionRule )
                    	    {
                    	    // InternalDefinitionLanguage.g:2400:6: (lv_parameters_4_0= ruleExpressionRule )
                    	    // InternalDefinitionLanguage.g:2401:7: lv_parameters_4_0= ruleExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getCallRuleAccess().getParametersExpressionRuleParserRuleCall_2_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_20);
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

            otherlv_5=(Token)match(input,40,FOLLOW_2); if (state.failed) return current;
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
    // InternalDefinitionLanguage.g:2428:1: entryRuleReferenceRule returns [EObject current=null] : iv_ruleReferenceRule= ruleReferenceRule EOF ;
    public final EObject entryRuleReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleReferenceRule = null;


        try {
            // InternalDefinitionLanguage.g:2428:54: (iv_ruleReferenceRule= ruleReferenceRule EOF )
            // InternalDefinitionLanguage.g:2429:2: iv_ruleReferenceRule= ruleReferenceRule EOF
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
    // InternalDefinitionLanguage.g:2435:1: ruleReferenceRule returns [EObject current=null] : (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule ) ;
    public final EObject ruleReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject this_ValueDefinitionReferenceRule_0 = null;

        EObject this_TypeDefinitionReferenceRule_1 = null;

        EObject this_AttributeReferenceRule_2 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2441:2: ( (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule ) )
            // InternalDefinitionLanguage.g:2442:2: (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule )
            {
            // InternalDefinitionLanguage.g:2442:2: (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule )
            int alt37=3;
            switch ( input.LA(1) ) {
            case RULE_ID:
            case RULE_QUOTED_ID:
                {
                alt37=1;
                }
                break;
            case 26:
            case 28:
                {
                alt37=2;
                }
                break;
            case 49:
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
                    // InternalDefinitionLanguage.g:2443:3: this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule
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
                    // InternalDefinitionLanguage.g:2455:3: this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule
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
                    // InternalDefinitionLanguage.g:2467:3: this_AttributeReferenceRule_2= ruleAttributeReferenceRule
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
    // InternalDefinitionLanguage.g:2482:1: entryRuleAttributeReferenceRule returns [EObject current=null] : iv_ruleAttributeReferenceRule= ruleAttributeReferenceRule EOF ;
    public final EObject entryRuleAttributeReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAttributeReferenceRule = null;


        try {
            // InternalDefinitionLanguage.g:2482:63: (iv_ruleAttributeReferenceRule= ruleAttributeReferenceRule EOF )
            // InternalDefinitionLanguage.g:2483:2: iv_ruleAttributeReferenceRule= ruleAttributeReferenceRule EOF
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
    // InternalDefinitionLanguage.g:2489:1: ruleAttributeReferenceRule returns [EObject current=null] : (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* ) ;
    public final EObject ruleAttributeReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_1=null;
        Token otherlv_4=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2495:2: ( (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* ) )
            // InternalDefinitionLanguage.g:2496:2: (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* )
            {
            // InternalDefinitionLanguage.g:2496:2: (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* )
            // InternalDefinitionLanguage.g:2497:3: otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )*
            {
            otherlv_0=(Token)match(input,49,FOLLOW_36); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getAttributeReferenceRuleAccess().getSelfKeyword_0());
              		
            }
            otherlv_1=(Token)match(input,50,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getAttributeReferenceRuleAccess().getFullStopKeyword_1());
              		
            }
            // InternalDefinitionLanguage.g:2505:3: ( ( ruleStringOrId ) )
            // InternalDefinitionLanguage.g:2506:4: ( ruleStringOrId )
            {
            // InternalDefinitionLanguage.g:2506:4: ( ruleStringOrId )
            // InternalDefinitionLanguage.g:2507:5: ruleStringOrId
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
            pushFollow(FOLLOW_37);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalDefinitionLanguage.g:2524:3: ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )*
            loop38:
            do {
                int alt38=2;
                int LA38_0 = input.LA(1);

                if ( (LA38_0==50) ) {
                    alt38=1;
                }


                switch (alt38) {
            	case 1 :
            	    // InternalDefinitionLanguage.g:2525:4: () otherlv_4= '.' ( ( ruleStringOrId ) )
            	    {
            	    // InternalDefinitionLanguage.g:2525:4: ()
            	    // InternalDefinitionLanguage.g:2526:5: 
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

            	    otherlv_4=(Token)match(input,50,FOLLOW_4); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				newLeafNode(otherlv_4, grammarAccess.getAttributeReferenceRuleAccess().getFullStopKeyword_3_1());
            	      			
            	    }
            	    // InternalDefinitionLanguage.g:2539:4: ( ( ruleStringOrId ) )
            	    // InternalDefinitionLanguage.g:2540:5: ( ruleStringOrId )
            	    {
            	    // InternalDefinitionLanguage.g:2540:5: ( ruleStringOrId )
            	    // InternalDefinitionLanguage.g:2541:6: ruleStringOrId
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
            	    pushFollow(FOLLOW_37);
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
    // InternalDefinitionLanguage.g:2563:1: entryRuleValueDefinitionReferenceRule returns [EObject current=null] : iv_ruleValueDefinitionReferenceRule= ruleValueDefinitionReferenceRule EOF ;
    public final EObject entryRuleValueDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleValueDefinitionReferenceRule = null;


        try {
            // InternalDefinitionLanguage.g:2563:69: (iv_ruleValueDefinitionReferenceRule= ruleValueDefinitionReferenceRule EOF )
            // InternalDefinitionLanguage.g:2564:2: iv_ruleValueDefinitionReferenceRule= ruleValueDefinitionReferenceRule EOF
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
    // InternalDefinitionLanguage.g:2570:1: ruleValueDefinitionReferenceRule returns [EObject current=null] : ( ( ruleQualifiedName ) ) ;
    public final EObject ruleValueDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2576:2: ( ( ( ruleQualifiedName ) ) )
            // InternalDefinitionLanguage.g:2577:2: ( ( ruleQualifiedName ) )
            {
            // InternalDefinitionLanguage.g:2577:2: ( ( ruleQualifiedName ) )
            // InternalDefinitionLanguage.g:2578:3: ( ruleQualifiedName )
            {
            // InternalDefinitionLanguage.g:2578:3: ( ruleQualifiedName )
            // InternalDefinitionLanguage.g:2579:4: ruleQualifiedName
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
    // InternalDefinitionLanguage.g:2599:1: entryRuleTypeDefinitionReferenceRule returns [EObject current=null] : iv_ruleTypeDefinitionReferenceRule= ruleTypeDefinitionReferenceRule EOF ;
    public final EObject entryRuleTypeDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleTypeDefinitionReferenceRule = null;


        try {
            // InternalDefinitionLanguage.g:2599:68: (iv_ruleTypeDefinitionReferenceRule= ruleTypeDefinitionReferenceRule EOF )
            // InternalDefinitionLanguage.g:2600:2: iv_ruleTypeDefinitionReferenceRule= ruleTypeDefinitionReferenceRule EOF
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
    // InternalDefinitionLanguage.g:2606:1: ruleTypeDefinitionReferenceRule returns [EObject current=null] : (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule ) ;
    public final EObject ruleTypeDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject this_BaseDataReferenceRule_0 = null;

        EObject this_StructuredDataDescriptionReferenceRule_1 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2612:2: ( (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule ) )
            // InternalDefinitionLanguage.g:2613:2: (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule )
            {
            // InternalDefinitionLanguage.g:2613:2: (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule )
            int alt39=2;
            int LA39_0 = input.LA(1);

            if ( (LA39_0==28) ) {
                alt39=1;
            }
            else if ( (LA39_0==26) ) {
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
                    // InternalDefinitionLanguage.g:2614:3: this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule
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
                    // InternalDefinitionLanguage.g:2626:3: this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule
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
    // InternalDefinitionLanguage.g:2641:1: entryRuleBaseDataReferenceRule returns [EObject current=null] : iv_ruleBaseDataReferenceRule= ruleBaseDataReferenceRule EOF ;
    public final EObject entryRuleBaseDataReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleBaseDataReferenceRule = null;


        try {
            // InternalDefinitionLanguage.g:2641:62: (iv_ruleBaseDataReferenceRule= ruleBaseDataReferenceRule EOF )
            // InternalDefinitionLanguage.g:2642:2: iv_ruleBaseDataReferenceRule= ruleBaseDataReferenceRule EOF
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
    // InternalDefinitionLanguage.g:2648:1: ruleBaseDataReferenceRule returns [EObject current=null] : (otherlv_0= 'data' ( ( ruleQualifiedName ) ) ) ;
    public final EObject ruleBaseDataReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2654:2: ( (otherlv_0= 'data' ( ( ruleQualifiedName ) ) ) )
            // InternalDefinitionLanguage.g:2655:2: (otherlv_0= 'data' ( ( ruleQualifiedName ) ) )
            {
            // InternalDefinitionLanguage.g:2655:2: (otherlv_0= 'data' ( ( ruleQualifiedName ) ) )
            // InternalDefinitionLanguage.g:2656:3: otherlv_0= 'data' ( ( ruleQualifiedName ) )
            {
            otherlv_0=(Token)match(input,28,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getBaseDataReferenceRuleAccess().getDataKeyword_0());
              		
            }
            // InternalDefinitionLanguage.g:2660:3: ( ( ruleQualifiedName ) )
            // InternalDefinitionLanguage.g:2661:4: ( ruleQualifiedName )
            {
            // InternalDefinitionLanguage.g:2661:4: ( ruleQualifiedName )
            // InternalDefinitionLanguage.g:2662:5: ruleQualifiedName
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
    // InternalDefinitionLanguage.g:2683:1: entryRuleStructuredDataDescriptionReferenceRule returns [EObject current=null] : iv_ruleStructuredDataDescriptionReferenceRule= ruleStructuredDataDescriptionReferenceRule EOF ;
    public final EObject entryRuleStructuredDataDescriptionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleStructuredDataDescriptionReferenceRule = null;


        try {
            // InternalDefinitionLanguage.g:2683:79: (iv_ruleStructuredDataDescriptionReferenceRule= ruleStructuredDataDescriptionReferenceRule EOF )
            // InternalDefinitionLanguage.g:2684:2: iv_ruleStructuredDataDescriptionReferenceRule= ruleStructuredDataDescriptionReferenceRule EOF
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
    // InternalDefinitionLanguage.g:2690:1: ruleStructuredDataDescriptionReferenceRule returns [EObject current=null] : (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) ) ;
    public final EObject ruleStructuredDataDescriptionReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2696:2: ( (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) ) )
            // InternalDefinitionLanguage.g:2697:2: (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) )
            {
            // InternalDefinitionLanguage.g:2697:2: (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) )
            // InternalDefinitionLanguage.g:2698:3: otherlv_0= 'instance' ( ( ruleQualifiedName ) )
            {
            otherlv_0=(Token)match(input,26,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getInstanceKeyword_0());
              		
            }
            // InternalDefinitionLanguage.g:2702:3: ( ( ruleQualifiedName ) )
            // InternalDefinitionLanguage.g:2703:4: ( ruleQualifiedName )
            {
            // InternalDefinitionLanguage.g:2703:4: ( ruleQualifiedName )
            // InternalDefinitionLanguage.g:2704:5: ruleQualifiedName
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
    // InternalDefinitionLanguage.g:2725:1: entryRuleLiteralRule returns [EObject current=null] : iv_ruleLiteralRule= ruleLiteralRule EOF ;
    public final EObject entryRuleLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleLiteralRule = null;


        try {
            // InternalDefinitionLanguage.g:2725:52: (iv_ruleLiteralRule= ruleLiteralRule EOF )
            // InternalDefinitionLanguage.g:2726:2: iv_ruleLiteralRule= ruleLiteralRule EOF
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
    // InternalDefinitionLanguage.g:2732:1: ruleLiteralRule returns [EObject current=null] : (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule ) ;
    public final EObject ruleLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject this_NumberLiteralRule_0 = null;

        EObject this_StringLiteralRule_1 = null;

        EObject this_BooleanLiteralRule_2 = null;

        EObject this_InstanceLiteralRule_3 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2738:2: ( (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule ) )
            // InternalDefinitionLanguage.g:2739:2: (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule )
            {
            // InternalDefinitionLanguage.g:2739:2: (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule )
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
            case 53:
            case 54:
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
                    // InternalDefinitionLanguage.g:2740:3: this_NumberLiteralRule_0= ruleNumberLiteralRule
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
                    // InternalDefinitionLanguage.g:2752:3: this_StringLiteralRule_1= ruleStringLiteralRule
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
                    // InternalDefinitionLanguage.g:2764:3: this_BooleanLiteralRule_2= ruleBooleanLiteralRule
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
                    // InternalDefinitionLanguage.g:2776:3: this_InstanceLiteralRule_3= ruleInstanceLiteralRule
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
    // InternalDefinitionLanguage.g:2791:1: entryRuleInstanceLiteralRule returns [EObject current=null] : iv_ruleInstanceLiteralRule= ruleInstanceLiteralRule EOF ;
    public final EObject entryRuleInstanceLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleInstanceLiteralRule = null;


        try {
            // InternalDefinitionLanguage.g:2791:60: (iv_ruleInstanceLiteralRule= ruleInstanceLiteralRule EOF )
            // InternalDefinitionLanguage.g:2792:2: iv_ruleInstanceLiteralRule= ruleInstanceLiteralRule EOF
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
    // InternalDefinitionLanguage.g:2798:1: ruleInstanceLiteralRule returns [EObject current=null] : ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' ) ;
    public final EObject ruleInstanceLiteralRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        EObject lv_attributes_2_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2804:2: ( ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' ) )
            // InternalDefinitionLanguage.g:2805:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' )
            {
            // InternalDefinitionLanguage.g:2805:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' )
            // InternalDefinitionLanguage.g:2806:3: ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}'
            {
            // InternalDefinitionLanguage.g:2806:3: ( ( ruleQualifiedName ) )
            // InternalDefinitionLanguage.g:2807:4: ( ruleQualifiedName )
            {
            // InternalDefinitionLanguage.g:2807:4: ( ruleQualifiedName )
            // InternalDefinitionLanguage.g:2808:5: ruleQualifiedName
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

            otherlv_1=(Token)match(input,16,FOLLOW_38); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getInstanceLiteralRuleAccess().getLeftCurlyBracketKeyword_1());
              		
            }
            // InternalDefinitionLanguage.g:2829:3: ( (lv_attributes_2_0= ruleAttributeRule ) )*
            loop41:
            do {
                int alt41=2;
                int LA41_0 = input.LA(1);

                if ( ((LA41_0>=RULE_ID && LA41_0<=RULE_QUOTED_ID)) ) {
                    alt41=1;
                }


                switch (alt41) {
            	case 1 :
            	    // InternalDefinitionLanguage.g:2830:4: (lv_attributes_2_0= ruleAttributeRule )
            	    {
            	    // InternalDefinitionLanguage.g:2830:4: (lv_attributes_2_0= ruleAttributeRule )
            	    // InternalDefinitionLanguage.g:2831:5: lv_attributes_2_0= ruleAttributeRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getInstanceLiteralRuleAccess().getAttributesAttributeRuleParserRuleCall_2_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_38);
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

            otherlv_3=(Token)match(input,17,FOLLOW_2); if (state.failed) return current;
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
    // InternalDefinitionLanguage.g:2856:1: entryRuleAttributeRule returns [EObject current=null] : iv_ruleAttributeRule= ruleAttributeRule EOF ;
    public final EObject entryRuleAttributeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAttributeRule = null;


        try {
            // InternalDefinitionLanguage.g:2856:54: (iv_ruleAttributeRule= ruleAttributeRule EOF )
            // InternalDefinitionLanguage.g:2857:2: iv_ruleAttributeRule= ruleAttributeRule EOF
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
    // InternalDefinitionLanguage.g:2863:1: ruleAttributeRule returns [EObject current=null] : ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' ) ;
    public final EObject ruleAttributeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        EObject lv_value_2_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2869:2: ( ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' ) )
            // InternalDefinitionLanguage.g:2870:2: ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' )
            {
            // InternalDefinitionLanguage.g:2870:2: ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' )
            // InternalDefinitionLanguage.g:2871:3: ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';'
            {
            // InternalDefinitionLanguage.g:2871:3: ( ( ruleStringOrId ) )
            // InternalDefinitionLanguage.g:2872:4: ( ruleStringOrId )
            {
            // InternalDefinitionLanguage.g:2872:4: ( ruleStringOrId )
            // InternalDefinitionLanguage.g:2873:5: ruleStringOrId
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
            pushFollow(FOLLOW_22);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_1=(Token)match(input,23,FOLLOW_15); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getAttributeRuleAccess().getColonEqualsSignKeyword_1());
              		
            }
            // InternalDefinitionLanguage.g:2894:3: ( (lv_value_2_0= ruleExpressionRule ) )
            // InternalDefinitionLanguage.g:2895:4: (lv_value_2_0= ruleExpressionRule )
            {
            // InternalDefinitionLanguage.g:2895:4: (lv_value_2_0= ruleExpressionRule )
            // InternalDefinitionLanguage.g:2896:5: lv_value_2_0= ruleExpressionRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAttributeRuleAccess().getValueExpressionRuleParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_16);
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

            otherlv_3=(Token)match(input,24,FOLLOW_2); if (state.failed) return current;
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
    // InternalDefinitionLanguage.g:2921:1: entryRuleNumberLiteralRule returns [EObject current=null] : iv_ruleNumberLiteralRule= ruleNumberLiteralRule EOF ;
    public final EObject entryRuleNumberLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleNumberLiteralRule = null;


        try {
            // InternalDefinitionLanguage.g:2921:58: (iv_ruleNumberLiteralRule= ruleNumberLiteralRule EOF )
            // InternalDefinitionLanguage.g:2922:2: iv_ruleNumberLiteralRule= ruleNumberLiteralRule EOF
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
    // InternalDefinitionLanguage.g:2928:1: ruleNumberLiteralRule returns [EObject current=null] : (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule ) ;
    public final EObject ruleNumberLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject this_RealLiteralRule_0 = null;

        EObject this_IntegerLiteralRule_1 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2934:2: ( (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule ) )
            // InternalDefinitionLanguage.g:2935:2: (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule )
            {
            // InternalDefinitionLanguage.g:2935:2: (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule )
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
                    // InternalDefinitionLanguage.g:2936:3: this_RealLiteralRule_0= ruleRealLiteralRule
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
                    // InternalDefinitionLanguage.g:2948:3: this_IntegerLiteralRule_1= ruleIntegerLiteralRule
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
    // InternalDefinitionLanguage.g:2963:1: entryRuleRealLiteralRule returns [EObject current=null] : iv_ruleRealLiteralRule= ruleRealLiteralRule EOF ;
    public final EObject entryRuleRealLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleRealLiteralRule = null;


        try {
            // InternalDefinitionLanguage.g:2963:56: (iv_ruleRealLiteralRule= ruleRealLiteralRule EOF )
            // InternalDefinitionLanguage.g:2964:2: iv_ruleRealLiteralRule= ruleRealLiteralRule EOF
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
    // InternalDefinitionLanguage.g:2970:1: ruleRealLiteralRule returns [EObject current=null] : ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) ;
    public final EObject ruleRealLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_0_0=null;
        AntlrDatatypeRuleToken lv_prefix_1_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:2976:2: ( ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) )
            // InternalDefinitionLanguage.g:2977:2: ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            {
            // InternalDefinitionLanguage.g:2977:2: ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            // InternalDefinitionLanguage.g:2978:3: ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            {
            // InternalDefinitionLanguage.g:2978:3: ( (lv_literal_0_0= RULE_DOUBLE ) )
            // InternalDefinitionLanguage.g:2979:4: (lv_literal_0_0= RULE_DOUBLE )
            {
            // InternalDefinitionLanguage.g:2979:4: (lv_literal_0_0= RULE_DOUBLE )
            // InternalDefinitionLanguage.g:2980:5: lv_literal_0_0= RULE_DOUBLE
            {
            lv_literal_0_0=(Token)match(input,RULE_DOUBLE,FOLLOW_39); if (state.failed) return current;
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

            // InternalDefinitionLanguage.g:2996:3: ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            int alt43=2;
            int LA43_0 = input.LA(1);

            if ( (LA43_0==RULE_ID||(LA43_0>=51 && LA43_0<=52)) ) {
                alt43=1;
            }
            switch (alt43) {
                case 1 :
                    // InternalDefinitionLanguage.g:2997:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    {
                    // InternalDefinitionLanguage.g:2997:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    // InternalDefinitionLanguage.g:2998:5: lv_prefix_1_0= ruleSiPrefixRule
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
    // InternalDefinitionLanguage.g:3019:1: entryRuleIntegerLiteralRule returns [EObject current=null] : iv_ruleIntegerLiteralRule= ruleIntegerLiteralRule EOF ;
    public final EObject entryRuleIntegerLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleIntegerLiteralRule = null;


        try {
            // InternalDefinitionLanguage.g:3019:59: (iv_ruleIntegerLiteralRule= ruleIntegerLiteralRule EOF )
            // InternalDefinitionLanguage.g:3020:2: iv_ruleIntegerLiteralRule= ruleIntegerLiteralRule EOF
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
    // InternalDefinitionLanguage.g:3026:1: ruleIntegerLiteralRule returns [EObject current=null] : ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) ;
    public final EObject ruleIntegerLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_0_0=null;
        AntlrDatatypeRuleToken lv_prefix_1_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:3032:2: ( ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) )
            // InternalDefinitionLanguage.g:3033:2: ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            {
            // InternalDefinitionLanguage.g:3033:2: ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            // InternalDefinitionLanguage.g:3034:3: ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            {
            // InternalDefinitionLanguage.g:3034:3: ( (lv_literal_0_0= RULE_INT ) )
            // InternalDefinitionLanguage.g:3035:4: (lv_literal_0_0= RULE_INT )
            {
            // InternalDefinitionLanguage.g:3035:4: (lv_literal_0_0= RULE_INT )
            // InternalDefinitionLanguage.g:3036:5: lv_literal_0_0= RULE_INT
            {
            lv_literal_0_0=(Token)match(input,RULE_INT,FOLLOW_39); if (state.failed) return current;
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

            // InternalDefinitionLanguage.g:3052:3: ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            int alt44=2;
            int LA44_0 = input.LA(1);

            if ( (LA44_0==RULE_ID||(LA44_0>=51 && LA44_0<=52)) ) {
                alt44=1;
            }
            switch (alt44) {
                case 1 :
                    // InternalDefinitionLanguage.g:3053:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    {
                    // InternalDefinitionLanguage.g:3053:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    // InternalDefinitionLanguage.g:3054:5: lv_prefix_1_0= ruleSiPrefixRule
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
    // InternalDefinitionLanguage.g:3075:1: entryRuleStringLiteralRule returns [EObject current=null] : iv_ruleStringLiteralRule= ruleStringLiteralRule EOF ;
    public final EObject entryRuleStringLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleStringLiteralRule = null;


        try {
            // InternalDefinitionLanguage.g:3075:58: (iv_ruleStringLiteralRule= ruleStringLiteralRule EOF )
            // InternalDefinitionLanguage.g:3076:2: iv_ruleStringLiteralRule= ruleStringLiteralRule EOF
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
    // InternalDefinitionLanguage.g:3082:1: ruleStringLiteralRule returns [EObject current=null] : ( (lv_literal_0_0= RULE_STRING ) ) ;
    public final EObject ruleStringLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_0_0=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:3088:2: ( ( (lv_literal_0_0= RULE_STRING ) ) )
            // InternalDefinitionLanguage.g:3089:2: ( (lv_literal_0_0= RULE_STRING ) )
            {
            // InternalDefinitionLanguage.g:3089:2: ( (lv_literal_0_0= RULE_STRING ) )
            // InternalDefinitionLanguage.g:3090:3: (lv_literal_0_0= RULE_STRING )
            {
            // InternalDefinitionLanguage.g:3090:3: (lv_literal_0_0= RULE_STRING )
            // InternalDefinitionLanguage.g:3091:4: lv_literal_0_0= RULE_STRING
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
    // InternalDefinitionLanguage.g:3110:1: entryRuleSiPrefixRule returns [String current=null] : iv_ruleSiPrefixRule= ruleSiPrefixRule EOF ;
    public final String entryRuleSiPrefixRule() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleSiPrefixRule = null;


        try {
            // InternalDefinitionLanguage.g:3110:52: (iv_ruleSiPrefixRule= ruleSiPrefixRule EOF )
            // InternalDefinitionLanguage.g:3111:2: iv_ruleSiPrefixRule= ruleSiPrefixRule EOF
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
    // InternalDefinitionLanguage.g:3117:1: ruleSiPrefixRule returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' ) ;
    public final AntlrDatatypeRuleToken ruleSiPrefixRule() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token this_ID_0=null;
        Token kw=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:3123:2: ( (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' ) )
            // InternalDefinitionLanguage.g:3124:2: (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' )
            {
            // InternalDefinitionLanguage.g:3124:2: (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' )
            int alt45=3;
            switch ( input.LA(1) ) {
            case RULE_ID:
                {
                alt45=1;
                }
                break;
            case 51:
                {
                alt45=2;
                }
                break;
            case 52:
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
                    // InternalDefinitionLanguage.g:3125:3: this_ID_0= RULE_ID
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
                    // InternalDefinitionLanguage.g:3133:3: kw= '\\u00B5'
                    {
                    kw=(Token)match(input,51,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current.merge(kw);
                      			newLeafNode(kw, grammarAccess.getSiPrefixRuleAccess().getMicroSignKeyword_1());
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalDefinitionLanguage.g:3139:3: kw= '\\u03BC'
                    {
                    kw=(Token)match(input,52,FOLLOW_2); if (state.failed) return current;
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
    // InternalDefinitionLanguage.g:3148:1: entryRuleBooleanLiteralRule returns [EObject current=null] : iv_ruleBooleanLiteralRule= ruleBooleanLiteralRule EOF ;
    public final EObject entryRuleBooleanLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleBooleanLiteralRule = null;


        try {
            // InternalDefinitionLanguage.g:3148:59: (iv_ruleBooleanLiteralRule= ruleBooleanLiteralRule EOF )
            // InternalDefinitionLanguage.g:3149:2: iv_ruleBooleanLiteralRule= ruleBooleanLiteralRule EOF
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
    // InternalDefinitionLanguage.g:3155:1: ruleBooleanLiteralRule returns [EObject current=null] : ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) ) ;
    public final EObject ruleBooleanLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_1_0=null;
        Token otherlv_2=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:3161:2: ( ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) ) )
            // InternalDefinitionLanguage.g:3162:2: ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) )
            {
            // InternalDefinitionLanguage.g:3162:2: ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) )
            // InternalDefinitionLanguage.g:3163:3: () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' )
            {
            // InternalDefinitionLanguage.g:3163:3: ()
            // InternalDefinitionLanguage.g:3164:4: 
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

            // InternalDefinitionLanguage.g:3173:3: ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' )
            int alt46=2;
            int LA46_0 = input.LA(1);

            if ( (LA46_0==53) ) {
                alt46=1;
            }
            else if ( (LA46_0==54) ) {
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
                    // InternalDefinitionLanguage.g:3174:4: ( (lv_literal_1_0= 'true' ) )
                    {
                    // InternalDefinitionLanguage.g:3174:4: ( (lv_literal_1_0= 'true' ) )
                    // InternalDefinitionLanguage.g:3175:5: (lv_literal_1_0= 'true' )
                    {
                    // InternalDefinitionLanguage.g:3175:5: (lv_literal_1_0= 'true' )
                    // InternalDefinitionLanguage.g:3176:6: lv_literal_1_0= 'true'
                    {
                    lv_literal_1_0=(Token)match(input,53,FOLLOW_2); if (state.failed) return current;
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
                    // InternalDefinitionLanguage.g:3189:4: otherlv_2= 'false'
                    {
                    otherlv_2=(Token)match(input,54,FOLLOW_2); if (state.failed) return current;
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
    // InternalDefinitionLanguage.g:3198:1: entryRuleConstraintRule returns [EObject current=null] : iv_ruleConstraintRule= ruleConstraintRule EOF ;
    public final EObject entryRuleConstraintRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleConstraintRule = null;


        try {
            // InternalDefinitionLanguage.g:3198:55: (iv_ruleConstraintRule= ruleConstraintRule EOF )
            // InternalDefinitionLanguage.g:3199:2: iv_ruleConstraintRule= ruleConstraintRule EOF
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
    // InternalDefinitionLanguage.g:3205:1: ruleConstraintRule returns [EObject current=null] : (otherlv_0= '@' this_InstanceLiteralRule_1= ruleInstanceLiteralRule ) ;
    public final EObject ruleConstraintRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        EObject this_InstanceLiteralRule_1 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:3211:2: ( (otherlv_0= '@' this_InstanceLiteralRule_1= ruleInstanceLiteralRule ) )
            // InternalDefinitionLanguage.g:3212:2: (otherlv_0= '@' this_InstanceLiteralRule_1= ruleInstanceLiteralRule )
            {
            // InternalDefinitionLanguage.g:3212:2: (otherlv_0= '@' this_InstanceLiteralRule_1= ruleInstanceLiteralRule )
            // InternalDefinitionLanguage.g:3213:3: otherlv_0= '@' this_InstanceLiteralRule_1= ruleInstanceLiteralRule
            {
            otherlv_0=(Token)match(input,55,FOLLOW_40); if (state.failed) return current;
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
    // InternalDefinitionLanguage.g:3232:1: entryRuleEnumTypeDefinitionRule returns [EObject current=null] : iv_ruleEnumTypeDefinitionRule= ruleEnumTypeDefinitionRule EOF ;
    public final EObject entryRuleEnumTypeDefinitionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleEnumTypeDefinitionRule = null;


        try {
            // InternalDefinitionLanguage.g:3232:63: (iv_ruleEnumTypeDefinitionRule= ruleEnumTypeDefinitionRule EOF )
            // InternalDefinitionLanguage.g:3233:2: iv_ruleEnumTypeDefinitionRule= ruleEnumTypeDefinitionRule EOF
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
    // InternalDefinitionLanguage.g:3239:1: ruleEnumTypeDefinitionRule returns [EObject current=null] : ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) ) otherlv_2= 'enum' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( (lv_literals_5_0= ruleEnumLiteralRule ) ) (otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) ) )* otherlv_8= ')' otherlv_9= ';' ) ;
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
            // InternalDefinitionLanguage.g:3245:2: ( ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) ) otherlv_2= 'enum' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( (lv_literals_5_0= ruleEnumLiteralRule ) ) (otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) ) )* otherlv_8= ')' otherlv_9= ';' ) )
            // InternalDefinitionLanguage.g:3246:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) ) otherlv_2= 'enum' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( (lv_literals_5_0= ruleEnumLiteralRule ) ) (otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) ) )* otherlv_8= ')' otherlv_9= ';' )
            {
            // InternalDefinitionLanguage.g:3246:2: ( ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) ) otherlv_2= 'enum' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( (lv_literals_5_0= ruleEnumLiteralRule ) ) (otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) ) )* otherlv_8= ')' otherlv_9= ';' )
            // InternalDefinitionLanguage.g:3247:3: ( (lv_constraints_0_0= ruleConstraintRule ) )* ( (lv_scale_1_0= ruleScaleType ) ) otherlv_2= 'enum' ( (lv_name_3_0= ruleStringOrId ) ) otherlv_4= '(' ( (lv_literals_5_0= ruleEnumLiteralRule ) ) (otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) ) )* otherlv_8= ')' otherlv_9= ';'
            {
            // InternalDefinitionLanguage.g:3247:3: ( (lv_constraints_0_0= ruleConstraintRule ) )*
            loop47:
            do {
                int alt47=2;
                int LA47_0 = input.LA(1);

                if ( (LA47_0==55) ) {
                    alt47=1;
                }


                switch (alt47) {
            	case 1 :
            	    // InternalDefinitionLanguage.g:3248:4: (lv_constraints_0_0= ruleConstraintRule )
            	    {
            	    // InternalDefinitionLanguage.g:3248:4: (lv_constraints_0_0= ruleConstraintRule )
            	    // InternalDefinitionLanguage.g:3249:5: lv_constraints_0_0= ruleConstraintRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getEnumTypeDefinitionRuleAccess().getConstraintsConstraintRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_41);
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

            // InternalDefinitionLanguage.g:3266:3: ( (lv_scale_1_0= ruleScaleType ) )
            // InternalDefinitionLanguage.g:3267:4: (lv_scale_1_0= ruleScaleType )
            {
            // InternalDefinitionLanguage.g:3267:4: (lv_scale_1_0= ruleScaleType )
            // InternalDefinitionLanguage.g:3268:5: lv_scale_1_0= ruleScaleType
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getEnumTypeDefinitionRuleAccess().getScaleScaleTypeEnumRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_42);
            lv_scale_1_0=ruleScaleType();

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
              						"de.evoal.languages.base.dsl.BaseLanguage.ScaleType");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_2=(Token)match(input,25,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getEnumTypeDefinitionRuleAccess().getEnumKeyword_2());
              		
            }
            // InternalDefinitionLanguage.g:3289:3: ( (lv_name_3_0= ruleStringOrId ) )
            // InternalDefinitionLanguage.g:3290:4: (lv_name_3_0= ruleStringOrId )
            {
            // InternalDefinitionLanguage.g:3290:4: (lv_name_3_0= ruleStringOrId )
            // InternalDefinitionLanguage.g:3291:5: lv_name_3_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getEnumTypeDefinitionRuleAccess().getNameStringOrIdParserRuleCall_3_0());
              				
            }
            pushFollow(FOLLOW_18);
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

            otherlv_4=(Token)match(input,38,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_4, grammarAccess.getEnumTypeDefinitionRuleAccess().getLeftParenthesisKeyword_4());
              		
            }
            // InternalDefinitionLanguage.g:3312:3: ( (lv_literals_5_0= ruleEnumLiteralRule ) )
            // InternalDefinitionLanguage.g:3313:4: (lv_literals_5_0= ruleEnumLiteralRule )
            {
            // InternalDefinitionLanguage.g:3313:4: (lv_literals_5_0= ruleEnumLiteralRule )
            // InternalDefinitionLanguage.g:3314:5: lv_literals_5_0= ruleEnumLiteralRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getEnumTypeDefinitionRuleAccess().getLiteralsEnumLiteralRuleParserRuleCall_5_0());
              				
            }
            pushFollow(FOLLOW_20);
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

            // InternalDefinitionLanguage.g:3331:3: (otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) ) )*
            loop48:
            do {
                int alt48=2;
                int LA48_0 = input.LA(1);

                if ( (LA48_0==39) ) {
                    alt48=1;
                }


                switch (alt48) {
            	case 1 :
            	    // InternalDefinitionLanguage.g:3332:4: otherlv_6= ',' ( (lv_literals_7_0= ruleEnumLiteralRule ) )
            	    {
            	    otherlv_6=(Token)match(input,39,FOLLOW_4); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				newLeafNode(otherlv_6, grammarAccess.getEnumTypeDefinitionRuleAccess().getCommaKeyword_6_0());
            	      			
            	    }
            	    // InternalDefinitionLanguage.g:3336:4: ( (lv_literals_7_0= ruleEnumLiteralRule ) )
            	    // InternalDefinitionLanguage.g:3337:5: (lv_literals_7_0= ruleEnumLiteralRule )
            	    {
            	    // InternalDefinitionLanguage.g:3337:5: (lv_literals_7_0= ruleEnumLiteralRule )
            	    // InternalDefinitionLanguage.g:3338:6: lv_literals_7_0= ruleEnumLiteralRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      						newCompositeNode(grammarAccess.getEnumTypeDefinitionRuleAccess().getLiteralsEnumLiteralRuleParserRuleCall_6_1_0());
            	      					
            	    }
            	    pushFollow(FOLLOW_20);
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

            otherlv_8=(Token)match(input,40,FOLLOW_16); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_8, grammarAccess.getEnumTypeDefinitionRuleAccess().getRightParenthesisKeyword_7());
              		
            }
            otherlv_9=(Token)match(input,24,FOLLOW_2); if (state.failed) return current;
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
    // InternalDefinitionLanguage.g:3368:1: entryRuleEnumLiteralRule returns [EObject current=null] : iv_ruleEnumLiteralRule= ruleEnumLiteralRule EOF ;
    public final EObject entryRuleEnumLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleEnumLiteralRule = null;


        try {
            // InternalDefinitionLanguage.g:3368:56: (iv_ruleEnumLiteralRule= ruleEnumLiteralRule EOF )
            // InternalDefinitionLanguage.g:3369:2: iv_ruleEnumLiteralRule= ruleEnumLiteralRule EOF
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
    // InternalDefinitionLanguage.g:3375:1: ruleEnumLiteralRule returns [EObject current=null] : ( (lv_name_0_0= ruleStringOrId ) ) ;
    public final EObject ruleEnumLiteralRule() throws RecognitionException {
        EObject current = null;

        AntlrDatatypeRuleToken lv_name_0_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:3381:2: ( ( (lv_name_0_0= ruleStringOrId ) ) )
            // InternalDefinitionLanguage.g:3382:2: ( (lv_name_0_0= ruleStringOrId ) )
            {
            // InternalDefinitionLanguage.g:3382:2: ( (lv_name_0_0= ruleStringOrId ) )
            // InternalDefinitionLanguage.g:3383:3: (lv_name_0_0= ruleStringOrId )
            {
            // InternalDefinitionLanguage.g:3383:3: (lv_name_0_0= ruleStringOrId )
            // InternalDefinitionLanguage.g:3384:4: lv_name_0_0= ruleStringOrId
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
    // InternalDefinitionLanguage.g:3404:1: entryRuleImportRule returns [EObject current=null] : iv_ruleImportRule= ruleImportRule EOF ;
    public final EObject entryRuleImportRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleImportRule = null;


        try {
            // InternalDefinitionLanguage.g:3404:51: (iv_ruleImportRule= ruleImportRule EOF )
            // InternalDefinitionLanguage.g:3405:2: iv_ruleImportRule= ruleImportRule EOF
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
    // InternalDefinitionLanguage.g:3411:1: ruleImportRule returns [EObject current=null] : (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleQualifiedName ) ) otherlv_4= ';' ) ;
    public final EObject ruleImportRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token lv_language_1_0=null;
        Token otherlv_2=null;
        Token otherlv_4=null;
        AntlrDatatypeRuleToken lv_importedNamespace_3_0 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:3417:2: ( (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleQualifiedName ) ) otherlv_4= ';' ) )
            // InternalDefinitionLanguage.g:3418:2: (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleQualifiedName ) ) otherlv_4= ';' )
            {
            // InternalDefinitionLanguage.g:3418:2: (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleQualifiedName ) ) otherlv_4= ';' )
            // InternalDefinitionLanguage.g:3419:3: otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleQualifiedName ) ) otherlv_4= ';'
            {
            otherlv_0=(Token)match(input,56,FOLLOW_34); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getImportRuleAccess().getImportKeyword_0());
              		
            }
            // InternalDefinitionLanguage.g:3423:3: ( (lv_language_1_0= RULE_STRING ) )
            // InternalDefinitionLanguage.g:3424:4: (lv_language_1_0= RULE_STRING )
            {
            // InternalDefinitionLanguage.g:3424:4: (lv_language_1_0= RULE_STRING )
            // InternalDefinitionLanguage.g:3425:5: lv_language_1_0= RULE_STRING
            {
            lv_language_1_0=(Token)match(input,RULE_STRING,FOLLOW_43); if (state.failed) return current;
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

            otherlv_2=(Token)match(input,57,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getImportRuleAccess().getFromKeyword_2());
              		
            }
            // InternalDefinitionLanguage.g:3445:3: ( (lv_importedNamespace_3_0= ruleQualifiedName ) )
            // InternalDefinitionLanguage.g:3446:4: (lv_importedNamespace_3_0= ruleQualifiedName )
            {
            // InternalDefinitionLanguage.g:3446:4: (lv_importedNamespace_3_0= ruleQualifiedName )
            // InternalDefinitionLanguage.g:3447:5: lv_importedNamespace_3_0= ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getImportRuleAccess().getImportedNamespaceQualifiedNameParserRuleCall_3_0());
              				
            }
            pushFollow(FOLLOW_16);
            lv_importedNamespace_3_0=ruleQualifiedName();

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
              						"de.evoal.languages.base.dsl.BaseLanguage.QualifiedName");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_4=(Token)match(input,24,FOLLOW_2); if (state.failed) return current;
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


    // $ANTLR start "entryRuleQualifiedName"
    // InternalDefinitionLanguage.g:3472:1: entryRuleQualifiedName returns [String current=null] : iv_ruleQualifiedName= ruleQualifiedName EOF ;
    public final String entryRuleQualifiedName() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleQualifiedName = null;


        try {
            // InternalDefinitionLanguage.g:3472:53: (iv_ruleQualifiedName= ruleQualifiedName EOF )
            // InternalDefinitionLanguage.g:3473:2: iv_ruleQualifiedName= ruleQualifiedName EOF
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
    // InternalDefinitionLanguage.g:3479:1: ruleQualifiedName returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* ) ;
    public final AntlrDatatypeRuleToken ruleQualifiedName() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token kw=null;
        AntlrDatatypeRuleToken this_StringOrId_0 = null;

        AntlrDatatypeRuleToken this_StringOrId_2 = null;



        	enterRule();

        try {
            // InternalDefinitionLanguage.g:3485:2: ( (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* ) )
            // InternalDefinitionLanguage.g:3486:2: (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* )
            {
            // InternalDefinitionLanguage.g:3486:2: (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* )
            // InternalDefinitionLanguage.g:3487:3: this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )*
            {
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getQualifiedNameAccess().getStringOrIdParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_37);
            this_StringOrId_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current.merge(this_StringOrId_0);
              		
            }
            if ( state.backtracking==0 ) {

              			afterParserOrEnumRuleCall();
              		
            }
            // InternalDefinitionLanguage.g:3497:3: (kw= '.' this_StringOrId_2= ruleStringOrId )*
            loop49:
            do {
                int alt49=2;
                int LA49_0 = input.LA(1);

                if ( (LA49_0==50) ) {
                    alt49=1;
                }


                switch (alt49) {
            	case 1 :
            	    // InternalDefinitionLanguage.g:3498:4: kw= '.' this_StringOrId_2= ruleStringOrId
            	    {
            	    kw=(Token)match(input,50,FOLLOW_4); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				current.merge(kw);
            	      				newLeafNode(kw, grammarAccess.getQualifiedNameAccess().getFullStopKeyword_1_0());
            	      			
            	    }
            	    if ( state.backtracking==0 ) {

            	      				newCompositeNode(grammarAccess.getQualifiedNameAccess().getStringOrIdParserRuleCall_1_1());
            	      			
            	    }
            	    pushFollow(FOLLOW_37);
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
    // InternalDefinitionLanguage.g:3518:1: entryRuleStringOrId returns [String current=null] : iv_ruleStringOrId= ruleStringOrId EOF ;
    public final String entryRuleStringOrId() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleStringOrId = null;


        try {
            // InternalDefinitionLanguage.g:3518:50: (iv_ruleStringOrId= ruleStringOrId EOF )
            // InternalDefinitionLanguage.g:3519:2: iv_ruleStringOrId= ruleStringOrId EOF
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
    // InternalDefinitionLanguage.g:3525:1: ruleStringOrId returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID ) ;
    public final AntlrDatatypeRuleToken ruleStringOrId() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token this_QUOTED_ID_0=null;
        Token this_ID_1=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:3531:2: ( (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID ) )
            // InternalDefinitionLanguage.g:3532:2: (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID )
            {
            // InternalDefinitionLanguage.g:3532:2: (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID )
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
                    // InternalDefinitionLanguage.g:3533:3: this_QUOTED_ID_0= RULE_QUOTED_ID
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
                    // InternalDefinitionLanguage.g:3541:3: this_ID_1= RULE_ID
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


    // $ANTLR start "ruleComparisonOperatorRule"
    // InternalDefinitionLanguage.g:3552:1: ruleComparisonOperatorRule returns [Enumerator current=null] : ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) ) ;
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
            // InternalDefinitionLanguage.g:3558:2: ( ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) ) )
            // InternalDefinitionLanguage.g:3559:2: ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) )
            {
            // InternalDefinitionLanguage.g:3559:2: ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) )
            int alt51=6;
            switch ( input.LA(1) ) {
            case 58:
                {
                alt51=1;
                }
                break;
            case 59:
                {
                alt51=2;
                }
                break;
            case 60:
                {
                alt51=3;
                }
                break;
            case 61:
                {
                alt51=4;
                }
                break;
            case 62:
                {
                alt51=5;
                }
                break;
            case 63:
                {
                alt51=6;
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
                    // InternalDefinitionLanguage.g:3560:3: (enumLiteral_0= '>' )
                    {
                    // InternalDefinitionLanguage.g:3560:3: (enumLiteral_0= '>' )
                    // InternalDefinitionLanguage.g:3561:4: enumLiteral_0= '>'
                    {
                    enumLiteral_0=(Token)match(input,58,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getGreaterThanEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getComparisonOperatorRuleAccess().getGreaterThanEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDefinitionLanguage.g:3568:3: (enumLiteral_1= '>=' )
                    {
                    // InternalDefinitionLanguage.g:3568:3: (enumLiteral_1= '>=' )
                    // InternalDefinitionLanguage.g:3569:4: enumLiteral_1= '>='
                    {
                    enumLiteral_1=(Token)match(input,59,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getGreaterEqualEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getComparisonOperatorRuleAccess().getGreaterEqualEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDefinitionLanguage.g:3576:3: (enumLiteral_2= '=' )
                    {
                    // InternalDefinitionLanguage.g:3576:3: (enumLiteral_2= '=' )
                    // InternalDefinitionLanguage.g:3577:4: enumLiteral_2= '='
                    {
                    enumLiteral_2=(Token)match(input,60,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getEqualEnumLiteralDeclaration_2().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_2, grammarAccess.getComparisonOperatorRuleAccess().getEqualEnumLiteralDeclaration_2());
                      			
                    }

                    }


                    }
                    break;
                case 4 :
                    // InternalDefinitionLanguage.g:3584:3: (enumLiteral_3= '!=' )
                    {
                    // InternalDefinitionLanguage.g:3584:3: (enumLiteral_3= '!=' )
                    // InternalDefinitionLanguage.g:3585:4: enumLiteral_3= '!='
                    {
                    enumLiteral_3=(Token)match(input,61,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getUnequalEnumLiteralDeclaration_3().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_3, grammarAccess.getComparisonOperatorRuleAccess().getUnequalEnumLiteralDeclaration_3());
                      			
                    }

                    }


                    }
                    break;
                case 5 :
                    // InternalDefinitionLanguage.g:3592:3: (enumLiteral_4= '<=' )
                    {
                    // InternalDefinitionLanguage.g:3592:3: (enumLiteral_4= '<=' )
                    // InternalDefinitionLanguage.g:3593:4: enumLiteral_4= '<='
                    {
                    enumLiteral_4=(Token)match(input,62,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getLessEqualEnumLiteralDeclaration_4().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_4, grammarAccess.getComparisonOperatorRuleAccess().getLessEqualEnumLiteralDeclaration_4());
                      			
                    }

                    }


                    }
                    break;
                case 6 :
                    // InternalDefinitionLanguage.g:3600:3: (enumLiteral_5= '<' )
                    {
                    // InternalDefinitionLanguage.g:3600:3: (enumLiteral_5= '<' )
                    // InternalDefinitionLanguage.g:3601:4: enumLiteral_5= '<'
                    {
                    enumLiteral_5=(Token)match(input,63,FOLLOW_2); if (state.failed) return current;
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
    // InternalDefinitionLanguage.g:3611:1: ruleAddOrSubtractOperatorRule returns [Enumerator current=null] : ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) ) ;
    public final Enumerator ruleAddOrSubtractOperatorRule() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:3617:2: ( ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) ) )
            // InternalDefinitionLanguage.g:3618:2: ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) )
            {
            // InternalDefinitionLanguage.g:3618:2: ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) )
            int alt52=2;
            int LA52_0 = input.LA(1);

            if ( (LA52_0==64) ) {
                alt52=1;
            }
            else if ( (LA52_0==65) ) {
                alt52=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 52, 0, input);

                throw nvae;
            }
            switch (alt52) {
                case 1 :
                    // InternalDefinitionLanguage.g:3619:3: (enumLiteral_0= '+' )
                    {
                    // InternalDefinitionLanguage.g:3619:3: (enumLiteral_0= '+' )
                    // InternalDefinitionLanguage.g:3620:4: enumLiteral_0= '+'
                    {
                    enumLiteral_0=(Token)match(input,64,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getAddOrSubtractOperatorRuleAccess().getAddEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getAddOrSubtractOperatorRuleAccess().getAddEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDefinitionLanguage.g:3627:3: (enumLiteral_1= '-' )
                    {
                    // InternalDefinitionLanguage.g:3627:3: (enumLiteral_1= '-' )
                    // InternalDefinitionLanguage.g:3628:4: enumLiteral_1= '-'
                    {
                    enumLiteral_1=(Token)match(input,65,FOLLOW_2); if (state.failed) return current;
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
    // InternalDefinitionLanguage.g:3638:1: ruleMultiplyDivideModuloOperatorRule returns [Enumerator current=null] : ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) ) ;
    public final Enumerator ruleMultiplyDivideModuloOperatorRule() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;
        Token enumLiteral_2=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:3644:2: ( ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) ) )
            // InternalDefinitionLanguage.g:3645:2: ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) )
            {
            // InternalDefinitionLanguage.g:3645:2: ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) )
            int alt53=3;
            switch ( input.LA(1) ) {
            case 66:
                {
                alt53=1;
                }
                break;
            case 67:
                {
                alt53=2;
                }
                break;
            case 68:
                {
                alt53=3;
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
                    // InternalDefinitionLanguage.g:3646:3: (enumLiteral_0= '*' )
                    {
                    // InternalDefinitionLanguage.g:3646:3: (enumLiteral_0= '*' )
                    // InternalDefinitionLanguage.g:3647:4: enumLiteral_0= '*'
                    {
                    enumLiteral_0=(Token)match(input,66,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getMultiplyEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getMultiplyEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDefinitionLanguage.g:3654:3: (enumLiteral_1= '/' )
                    {
                    // InternalDefinitionLanguage.g:3654:3: (enumLiteral_1= '/' )
                    // InternalDefinitionLanguage.g:3655:4: enumLiteral_1= '/'
                    {
                    enumLiteral_1=(Token)match(input,67,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getDivideEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getDivideEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDefinitionLanguage.g:3662:3: (enumLiteral_2= '%' )
                    {
                    // InternalDefinitionLanguage.g:3662:3: (enumLiteral_2= '%' )
                    // InternalDefinitionLanguage.g:3663:4: enumLiteral_2= '%'
                    {
                    enumLiteral_2=(Token)match(input,68,FOLLOW_2); if (state.failed) return current;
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


    // $ANTLR start "ruleScaleType"
    // InternalDefinitionLanguage.g:3673:1: ruleScaleType returns [Enumerator current=null] : ( (enumLiteral_0= 'nominal' ) | (enumLiteral_1= 'ordinal' ) | (enumLiteral_2= 'cardinal' ) | (enumLiteral_3= 'quotient' ) ) ;
    public final Enumerator ruleScaleType() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;
        Token enumLiteral_2=null;
        Token enumLiteral_3=null;


        	enterRule();

        try {
            // InternalDefinitionLanguage.g:3679:2: ( ( (enumLiteral_0= 'nominal' ) | (enumLiteral_1= 'ordinal' ) | (enumLiteral_2= 'cardinal' ) | (enumLiteral_3= 'quotient' ) ) )
            // InternalDefinitionLanguage.g:3680:2: ( (enumLiteral_0= 'nominal' ) | (enumLiteral_1= 'ordinal' ) | (enumLiteral_2= 'cardinal' ) | (enumLiteral_3= 'quotient' ) )
            {
            // InternalDefinitionLanguage.g:3680:2: ( (enumLiteral_0= 'nominal' ) | (enumLiteral_1= 'ordinal' ) | (enumLiteral_2= 'cardinal' ) | (enumLiteral_3= 'quotient' ) )
            int alt54=4;
            switch ( input.LA(1) ) {
            case 69:
                {
                alt54=1;
                }
                break;
            case 70:
                {
                alt54=2;
                }
                break;
            case 71:
                {
                alt54=3;
                }
                break;
            case 72:
                {
                alt54=4;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 54, 0, input);

                throw nvae;
            }

            switch (alt54) {
                case 1 :
                    // InternalDefinitionLanguage.g:3681:3: (enumLiteral_0= 'nominal' )
                    {
                    // InternalDefinitionLanguage.g:3681:3: (enumLiteral_0= 'nominal' )
                    // InternalDefinitionLanguage.g:3682:4: enumLiteral_0= 'nominal'
                    {
                    enumLiteral_0=(Token)match(input,69,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getScaleTypeAccess().getNominalEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getScaleTypeAccess().getNominalEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalDefinitionLanguage.g:3689:3: (enumLiteral_1= 'ordinal' )
                    {
                    // InternalDefinitionLanguage.g:3689:3: (enumLiteral_1= 'ordinal' )
                    // InternalDefinitionLanguage.g:3690:4: enumLiteral_1= 'ordinal'
                    {
                    enumLiteral_1=(Token)match(input,70,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getScaleTypeAccess().getOrdinalEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getScaleTypeAccess().getOrdinalEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalDefinitionLanguage.g:3697:3: (enumLiteral_2= 'cardinal' )
                    {
                    // InternalDefinitionLanguage.g:3697:3: (enumLiteral_2= 'cardinal' )
                    // InternalDefinitionLanguage.g:3698:4: enumLiteral_2= 'cardinal'
                    {
                    enumLiteral_2=(Token)match(input,71,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getScaleTypeAccess().getCardinalEnumLiteralDeclaration_2().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_2, grammarAccess.getScaleTypeAccess().getCardinalEnumLiteralDeclaration_2());
                      			
                    }

                    }


                    }
                    break;
                case 4 :
                    // InternalDefinitionLanguage.g:3705:3: (enumLiteral_3= 'quotient' )
                    {
                    // InternalDefinitionLanguage.g:3705:3: (enumLiteral_3= 'quotient' )
                    // InternalDefinitionLanguage.g:3706:4: enumLiteral_3= 'quotient'
                    {
                    enumLiteral_3=(Token)match(input,72,FOLLOW_2); if (state.failed) return current;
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

    // $ANTLR start synpred2_InternalDefinitionLanguage
    public final void synpred2_InternalDefinitionLanguage_fragment() throws RecognitionException {   
        EObject lv_enums_4_0 = null;


        // InternalDefinitionLanguage.g:134:4: ( ( (lv_enums_4_0= ruleEnumTypeDefinitionRule ) ) )
        // InternalDefinitionLanguage.g:134:4: ( (lv_enums_4_0= ruleEnumTypeDefinitionRule ) )
        {
        // InternalDefinitionLanguage.g:134:4: ( (lv_enums_4_0= ruleEnumTypeDefinitionRule ) )
        // InternalDefinitionLanguage.g:135:5: (lv_enums_4_0= ruleEnumTypeDefinitionRule )
        {
        // InternalDefinitionLanguage.g:135:5: (lv_enums_4_0= ruleEnumTypeDefinitionRule )
        // InternalDefinitionLanguage.g:136:6: lv_enums_4_0= ruleEnumTypeDefinitionRule
        {
        if ( state.backtracking==0 ) {

          						newCompositeNode(grammarAccess.getDefinitionModelRuleAccess().getEnumsEnumTypeDefinitionRuleParserRuleCall_4_0_0());
          					
        }
        pushFollow(FOLLOW_2);
        lv_enums_4_0=ruleEnumTypeDefinitionRule();

        state._fsp--;
        if (state.failed) return ;

        }


        }


        }
    }
    // $ANTLR end synpred2_InternalDefinitionLanguage

    // $ANTLR start synpred3_InternalDefinitionLanguage
    public final void synpred3_InternalDefinitionLanguage_fragment() throws RecognitionException {   
        EObject lv_types_5_0 = null;


        // InternalDefinitionLanguage.g:154:4: ( ( (lv_types_5_0= ruleClassDefinitionRule ) ) )
        // InternalDefinitionLanguage.g:154:4: ( (lv_types_5_0= ruleClassDefinitionRule ) )
        {
        // InternalDefinitionLanguage.g:154:4: ( (lv_types_5_0= ruleClassDefinitionRule ) )
        // InternalDefinitionLanguage.g:155:5: (lv_types_5_0= ruleClassDefinitionRule )
        {
        // InternalDefinitionLanguage.g:155:5: (lv_types_5_0= ruleClassDefinitionRule )
        // InternalDefinitionLanguage.g:156:6: lv_types_5_0= ruleClassDefinitionRule
        {
        if ( state.backtracking==0 ) {

          						newCompositeNode(grammarAccess.getDefinitionModelRuleAccess().getTypesClassDefinitionRuleParserRuleCall_4_1_0());
          					
        }
        pushFollow(FOLLOW_2);
        lv_types_5_0=ruleClassDefinitionRule();

        state._fsp--;
        if (state.failed) return ;

        }


        }


        }
    }
    // $ANTLR end synpred3_InternalDefinitionLanguage

    // $ANTLR start synpred4_InternalDefinitionLanguage
    public final void synpred4_InternalDefinitionLanguage_fragment() throws RecognitionException {   
        EObject lv_functions_6_0 = null;


        // InternalDefinitionLanguage.g:174:4: ( ( (lv_functions_6_0= ruleFunctionDefinitionRule ) ) )
        // InternalDefinitionLanguage.g:174:4: ( (lv_functions_6_0= ruleFunctionDefinitionRule ) )
        {
        // InternalDefinitionLanguage.g:174:4: ( (lv_functions_6_0= ruleFunctionDefinitionRule ) )
        // InternalDefinitionLanguage.g:175:5: (lv_functions_6_0= ruleFunctionDefinitionRule )
        {
        // InternalDefinitionLanguage.g:175:5: (lv_functions_6_0= ruleFunctionDefinitionRule )
        // InternalDefinitionLanguage.g:176:6: lv_functions_6_0= ruleFunctionDefinitionRule
        {
        if ( state.backtracking==0 ) {

          						newCompositeNode(grammarAccess.getDefinitionModelRuleAccess().getFunctionsFunctionDefinitionRuleParserRuleCall_4_2_0());
          					
        }
        pushFollow(FOLLOW_2);
        lv_functions_6_0=ruleFunctionDefinitionRule();

        state._fsp--;
        if (state.failed) return ;

        }


        }


        }
    }
    // $ANTLR end synpred4_InternalDefinitionLanguage

    // Delegated rules

    public final boolean synpred4_InternalDefinitionLanguage() {
        state.backtracking++;
        int start = input.mark();
        try {
            synpred4_InternalDefinitionLanguage_fragment(); // can never throw exception
        } catch (RecognitionException re) {
            System.err.println("impossible: "+re);
        }
        boolean success = !state.failed;
        input.rewind(start);
        state.backtracking--;
        state.failed=false;
        return success;
    }
    public final boolean synpred2_InternalDefinitionLanguage() {
        state.backtracking++;
        int start = input.mark();
        try {
            synpred2_InternalDefinitionLanguage_fragment(); // can never throw exception
        } catch (RecognitionException re) {
            System.err.println("impossible: "+re);
        }
        boolean success = !state.failed;
        input.rewind(start);
        state.backtracking--;
        state.failed=false;
        return success;
    }
    public final boolean synpred3_InternalDefinitionLanguage() {
        state.backtracking++;
        int start = input.mark();
        try {
            synpred3_InternalDefinitionLanguage_fragment(); // can never throw exception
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
    protected DFA32 dfa32 = new DFA32(this);
    static final String dfa_1s = "\13\uffff";
    static final String dfa_2s = "\1\21\1\uffff\1\0\10\uffff";
    static final String dfa_3s = "\1\110\1\uffff\1\0\10\uffff";
    static final String dfa_4s = "\1\uffff\1\5\1\uffff\1\1\3\uffff\1\2\1\uffff\1\3\1\4";
    static final String dfa_5s = "\2\uffff\1\0\10\uffff}>";
    static final String[] dfa_6s = {
            "\1\1\2\7\21\uffff\1\11\3\uffff\1\12\15\uffff\1\2\15\uffff\4\3",
            "",
            "\1\uffff",
            "",
            "",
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
            return "()* loopback of 133:3: ( ( (lv_enums_4_0= ruleEnumTypeDefinitionRule ) ) | ( (lv_types_5_0= ruleClassDefinitionRule ) ) | ( (lv_functions_6_0= ruleFunctionDefinitionRule ) ) | ( (lv_constants_7_0= ruleConstantDefinitionRule ) ) )*";
        }
        public int specialStateTransition(int s, IntStream _input) throws NoViableAltException {
            TokenStream input = (TokenStream)_input;
        	int _s = s;
            switch ( s ) {
                    case 0 : 
                        int LA2_2 = input.LA(1);

                         
                        int index2_2 = input.index();
                        input.rewind();
                        s = -1;
                        if ( (synpred2_InternalDefinitionLanguage()) ) {s = 3;}

                        else if ( (synpred3_InternalDefinitionLanguage()) ) {s = 7;}

                        else if ( (synpred4_InternalDefinitionLanguage()) ) {s = 9;}

                         
                        input.seek(index2_2);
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
    static final String dfa_7s = "\14\uffff";
    static final String dfa_8s = "\2\uffff\2\7\6\uffff\2\7";
    static final String dfa_9s = "\1\4\1\uffff\2\20\4\uffff\1\7\1\uffff\2\20";
    static final String dfa_10s = "\1\66\1\uffff\2\104\4\uffff\1\10\1\uffff\2\104";
    static final String dfa_11s = "\1\uffff\1\1\2\uffff\1\3\1\4\1\5\1\6\1\uffff\1\2\2\uffff";
    static final String dfa_12s = "\14\uffff}>";
    static final String[] dfa_13s = {
            "\3\4\1\3\1\2\21\uffff\1\7\1\uffff\1\7\1\6\10\uffff\1\5\10\uffff\1\1\1\uffff\1\7\3\uffff\2\4",
            "",
            "\1\4\7\uffff\1\7\15\uffff\1\11\2\7\1\uffff\3\7\1\uffff\1\7\1\uffff\1\7\1\uffff\1\10\7\uffff\13\7",
            "\1\4\7\uffff\1\7\15\uffff\1\11\2\7\1\uffff\3\7\1\uffff\1\7\1\uffff\1\7\1\uffff\1\10\7\uffff\13\7",
            "",
            "",
            "",
            "",
            "\1\13\1\12",
            "",
            "\1\4\7\uffff\1\7\15\uffff\1\11\2\7\1\uffff\3\7\1\uffff\1\7\1\uffff\1\7\1\uffff\1\10\7\uffff\13\7",
            "\1\4\7\uffff\1\7\15\uffff\1\11\2\7\1\uffff\3\7\1\uffff\1\7\1\uffff\1\7\1\uffff\1\10\7\uffff\13\7"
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
            return "2126:2: (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule )";
        }
    }
 

    public static final BitSet FOLLOW_1 = new BitSet(new long[]{0x0000000000000000L});
    public static final BitSet FOLLOW_2 = new BitSet(new long[]{0x0000000000000002L});
    public static final BitSet FOLLOW_3 = new BitSet(new long[]{0x0100000000008000L});
    public static final BitSet FOLLOW_4 = new BitSet(new long[]{0x0000000000000180L});
    public static final BitSet FOLLOW_5 = new BitSet(new long[]{0x0000000000010000L});
    public static final BitSet FOLLOW_6 = new BitSet(new long[]{0x00800220000E0000L,0x00000000000001E0L});
    public static final BitSet FOLLOW_7 = new BitSet(new long[]{0x00800000000C0000L});
    public static final BitSet FOLLOW_8 = new BitSet(new long[]{0x0000000000080000L});
    public static final BitSet FOLLOW_9 = new BitSet(new long[]{0x0000000000110000L});
    public static final BitSet FOLLOW_10 = new BitSet(new long[]{0x0080000000020180L});
    public static final BitSet FOLLOW_11 = new BitSet(new long[]{0x0080000000000180L});
    public static final BitSet FOLLOW_12 = new BitSet(new long[]{0x0000000000200000L});
    public static final BitSet FOLLOW_13 = new BitSet(new long[]{0x0000001FFE400000L});
    public static final BitSet FOLLOW_14 = new BitSet(new long[]{0x0000000001800000L});
    public static final BitSet FOLLOW_15 = new BitSet(new long[]{0x0062A040340001F0L,0x0000000000000003L});
    public static final BitSet FOLLOW_16 = new BitSet(new long[]{0x0000000001000000L});
    public static final BitSet FOLLOW_17 = new BitSet(new long[]{0x0080002000000000L});
    public static final BitSet FOLLOW_18 = new BitSet(new long[]{0x0000004000000000L});
    public static final BitSet FOLLOW_19 = new BitSet(new long[]{0x0080011FFE400000L});
    public static final BitSet FOLLOW_20 = new BitSet(new long[]{0x0000018000000000L});
    public static final BitSet FOLLOW_21 = new BitSet(new long[]{0x0080001FFE400000L});
    public static final BitSet FOLLOW_22 = new BitSet(new long[]{0x0000000000800000L});
    public static final BitSet FOLLOW_23 = new BitSet(new long[]{0x0000040000000002L});
    public static final BitSet FOLLOW_24 = new BitSet(new long[]{0x0000080000000002L});
    public static final BitSet FOLLOW_25 = new BitSet(new long[]{0x0000100000000002L});
    public static final BitSet FOLLOW_26 = new BitSet(new long[]{0x00628040340001F0L,0x0000000000000003L});
    public static final BitSet FOLLOW_27 = new BitSet(new long[]{0xFC00000000000002L});
    public static final BitSet FOLLOW_28 = new BitSet(new long[]{0x00628040340001F2L,0x0000000000000003L});
    public static final BitSet FOLLOW_29 = new BitSet(new long[]{0x0000000000000002L,0x000000000000001CL});
    public static final BitSet FOLLOW_30 = new BitSet(new long[]{0x0000400000000002L});
    public static final BitSet FOLLOW_31 = new BitSet(new long[]{0x0000010000000000L});
    public static final BitSet FOLLOW_32 = new BitSet(new long[]{0x0063A040340001F0L,0x0000000000000003L});
    public static final BitSet FOLLOW_33 = new BitSet(new long[]{0x0001008000000000L});
    public static final BitSet FOLLOW_34 = new BitSet(new long[]{0x0000000000000010L});
    public static final BitSet FOLLOW_35 = new BitSet(new long[]{0x0062A140340001F0L,0x0000000000000003L});
    public static final BitSet FOLLOW_36 = new BitSet(new long[]{0x0004000000000000L});
    public static final BitSet FOLLOW_37 = new BitSet(new long[]{0x0004000000000002L});
    public static final BitSet FOLLOW_38 = new BitSet(new long[]{0x0000000000020180L});
    public static final BitSet FOLLOW_39 = new BitSet(new long[]{0x0018000000000082L});
    public static final BitSet FOLLOW_40 = new BitSet(new long[]{0x00600000000001F0L});
    public static final BitSet FOLLOW_41 = new BitSet(new long[]{0x0080000000000000L,0x00000000000001E0L});
    public static final BitSet FOLLOW_42 = new BitSet(new long[]{0x0000000002000000L});
    public static final BitSet FOLLOW_43 = new BitSet(new long[]{0x0200000000000000L});

}