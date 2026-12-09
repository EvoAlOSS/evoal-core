package de.evoal.languages.ol.dsl.parser.antlr.internal;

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
import de.evoal.languages.ol.dsl.services.OptimisationLanguageGrammarAccess;



import org.antlr.runtime.*;
import java.util.Stack;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
@SuppressWarnings("all")
public class InternalOptimisationLanguageParser extends AbstractInternalAntlrParser {
    public static final String[] tokenNames = new String[] {
        "<invalid>", "<EOR>", "<DOWN>", "<UP>", "RULE_STRING", "RULE_DOUBLE", "RULE_INT", "RULE_ID", "RULE_QUOTED_ID", "RULE_DIGIT", "RULE_EXPONENT", "RULE_ML_COMMENT", "RULE_SL_COMMENT", "RULE_WS", "RULE_ANY_OTHER", "'module'", "'{'", "'}'", "'specify'", "'search'", "'for'", "','", "'map'", "'with'", "'and'", "'maximise'", "'minimise'", "'optimise'", "'towards'", "'target'", "'configure'", "'document'", "':='", "';'", "'OR'", "'XOR'", "'AND'", "'!'", "'^'", "'('", "')'", "'['", "']'", "'path'", "'self'", "'.'", "'data'", "'instance'", "'\\u00B5'", "'\\u03BC'", "'true'", "'false'", "'import'", "'from'", "'>'", "'>='", "'='", "'!='", "'<='", "'<'", "'+'", "'-'", "'*'", "'/'", "'%'"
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
    public static final int RULE_ML_COMMENT=11;
    public static final int T__23=23;
    public static final int T__24=24;
    public static final int T__25=25;
    public static final int T__62=62;
    public static final int T__63=63;
    public static final int T__20=20;
    public static final int T__64=64;
    public static final int T__21=21;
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


        public InternalOptimisationLanguageParser(TokenStream input) {
            this(input, new RecognizerSharedState());
        }
        public InternalOptimisationLanguageParser(TokenStream input, RecognizerSharedState state) {
            super(input, state);
             
        }
        

    public String[] getTokenNames() { return InternalOptimisationLanguageParser.tokenNames; }
    public String getGrammarFileName() { return "InternalOptimisationLanguage.g"; }



    /*
      This grammar contains a lot of empty actions to work around a bug in ANTLR.
      Otherwise the ANTLR tool will create synpreds that cannot be compiled in some rare cases.
    */

     	private OptimisationLanguageGrammarAccess grammarAccess;

        public InternalOptimisationLanguageParser(TokenStream input, OptimisationLanguageGrammarAccess grammarAccess) {
            this(input);
            this.grammarAccess = grammarAccess;
            registerRules(grammarAccess.getGrammar());
        }

        @Override
        protected String getFirstRuleName() {
        	return "OptimisationModelRule";
       	}

       	@Override
       	protected OptimisationLanguageGrammarAccess getGrammarAccess() {
       		return grammarAccess;
       	}




    // $ANTLR start "entryRuleOptimisationModelRule"
    // InternalOptimisationLanguage.g:72:1: entryRuleOptimisationModelRule returns [EObject current=null] : iv_ruleOptimisationModelRule= ruleOptimisationModelRule EOF ;
    public final EObject entryRuleOptimisationModelRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleOptimisationModelRule = null;


        try {
            // InternalOptimisationLanguage.g:72:62: (iv_ruleOptimisationModelRule= ruleOptimisationModelRule EOF )
            // InternalOptimisationLanguage.g:73:2: iv_ruleOptimisationModelRule= ruleOptimisationModelRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getOptimisationModelRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleOptimisationModelRule=ruleOptimisationModelRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleOptimisationModelRule; 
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
    // $ANTLR end "entryRuleOptimisationModelRule"


    // $ANTLR start "ruleOptimisationModelRule"
    // InternalOptimisationLanguage.g:79:1: ruleOptimisationModelRule returns [EObject current=null] : ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( (lv_problem_4_0= ruleProblemRule ) )? ( (lv_algorithm_5_0= ruleAlgorithmInstanceRule ) )? otherlv_6= '}' ) ;
    public final EObject ruleOptimisationModelRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_6=null;
        EObject lv_imports_0_0 = null;

        AntlrDatatypeRuleToken lv_name_2_0 = null;

        EObject lv_problem_4_0 = null;

        EObject lv_algorithm_5_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:85:2: ( ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( (lv_problem_4_0= ruleProblemRule ) )? ( (lv_algorithm_5_0= ruleAlgorithmInstanceRule ) )? otherlv_6= '}' ) )
            // InternalOptimisationLanguage.g:86:2: ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( (lv_problem_4_0= ruleProblemRule ) )? ( (lv_algorithm_5_0= ruleAlgorithmInstanceRule ) )? otherlv_6= '}' )
            {
            // InternalOptimisationLanguage.g:86:2: ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( (lv_problem_4_0= ruleProblemRule ) )? ( (lv_algorithm_5_0= ruleAlgorithmInstanceRule ) )? otherlv_6= '}' )
            // InternalOptimisationLanguage.g:87:3: ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( (lv_problem_4_0= ruleProblemRule ) )? ( (lv_algorithm_5_0= ruleAlgorithmInstanceRule ) )? otherlv_6= '}'
            {
            // InternalOptimisationLanguage.g:87:3: ( (lv_imports_0_0= ruleImportRule ) )*
            loop1:
            do {
                int alt1=2;
                int LA1_0 = input.LA(1);

                if ( (LA1_0==52) ) {
                    alt1=1;
                }


                switch (alt1) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:88:4: (lv_imports_0_0= ruleImportRule )
            	    {
            	    // InternalOptimisationLanguage.g:88:4: (lv_imports_0_0= ruleImportRule )
            	    // InternalOptimisationLanguage.g:89:5: lv_imports_0_0= ruleImportRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getOptimisationModelRuleAccess().getImportsImportRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_3);
            	    lv_imports_0_0=ruleImportRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getOptimisationModelRuleRule());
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

              			newLeafNode(otherlv_1, grammarAccess.getOptimisationModelRuleAccess().getModuleKeyword_1());
              		
            }
            // InternalOptimisationLanguage.g:110:3: ( (lv_name_2_0= ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:111:4: (lv_name_2_0= ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:111:4: (lv_name_2_0= ruleQualifiedName )
            // InternalOptimisationLanguage.g:112:5: lv_name_2_0= ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getOptimisationModelRuleAccess().getNameQualifiedNameParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_5);
            lv_name_2_0=ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getOptimisationModelRuleRule());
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

              			newLeafNode(otherlv_3, grammarAccess.getOptimisationModelRuleAccess().getLeftCurlyBracketKeyword_3());
              		
            }
            // InternalOptimisationLanguage.g:133:3: ( (lv_problem_4_0= ruleProblemRule ) )?
            int alt2=2;
            int LA2_0 = input.LA(1);

            if ( (LA2_0==18) ) {
                alt2=1;
            }
            switch (alt2) {
                case 1 :
                    // InternalOptimisationLanguage.g:134:4: (lv_problem_4_0= ruleProblemRule )
                    {
                    // InternalOptimisationLanguage.g:134:4: (lv_problem_4_0= ruleProblemRule )
                    // InternalOptimisationLanguage.g:135:5: lv_problem_4_0= ruleProblemRule
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getOptimisationModelRuleAccess().getProblemProblemRuleParserRuleCall_4_0());
                      				
                    }
                    pushFollow(FOLLOW_7);
                    lv_problem_4_0=ruleProblemRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getOptimisationModelRuleRule());
                      					}
                      					set(
                      						current,
                      						"problem",
                      						lv_problem_4_0,
                      						"de.evoal.languages.ol.dsl.OptimisationLanguage.ProblemRule");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }

            // InternalOptimisationLanguage.g:152:3: ( (lv_algorithm_5_0= ruleAlgorithmInstanceRule ) )?
            int alt3=2;
            int LA3_0 = input.LA(1);

            if ( (LA3_0==30) ) {
                alt3=1;
            }
            switch (alt3) {
                case 1 :
                    // InternalOptimisationLanguage.g:153:4: (lv_algorithm_5_0= ruleAlgorithmInstanceRule )
                    {
                    // InternalOptimisationLanguage.g:153:4: (lv_algorithm_5_0= ruleAlgorithmInstanceRule )
                    // InternalOptimisationLanguage.g:154:5: lv_algorithm_5_0= ruleAlgorithmInstanceRule
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getOptimisationModelRuleAccess().getAlgorithmAlgorithmInstanceRuleParserRuleCall_5_0());
                      				
                    }
                    pushFollow(FOLLOW_8);
                    lv_algorithm_5_0=ruleAlgorithmInstanceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getOptimisationModelRuleRule());
                      					}
                      					set(
                      						current,
                      						"algorithm",
                      						lv_algorithm_5_0,
                      						"de.evoal.languages.ol.dsl.OptimisationLanguage.AlgorithmInstanceRule");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }

            otherlv_6=(Token)match(input,17,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_6, grammarAccess.getOptimisationModelRuleAccess().getRightCurlyBracketKeyword_6());
              		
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
    // $ANTLR end "ruleOptimisationModelRule"


    // $ANTLR start "entryRuleProblemRule"
    // InternalOptimisationLanguage.g:179:1: entryRuleProblemRule returns [EObject current=null] : iv_ruleProblemRule= ruleProblemRule EOF ;
    public final EObject entryRuleProblemRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleProblemRule = null;


        try {
            // InternalOptimisationLanguage.g:179:52: (iv_ruleProblemRule= ruleProblemRule EOF )
            // InternalOptimisationLanguage.g:180:2: iv_ruleProblemRule= ruleProblemRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getProblemRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleProblemRule=ruleProblemRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleProblemRule; 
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
    // $ANTLR end "entryRuleProblemRule"


    // $ANTLR start "ruleProblemRule"
    // InternalOptimisationLanguage.g:186:1: ruleProblemRule returns [EObject current=null] : (otherlv_0= 'specify' ( ( ruleQualifiedName ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= '{' otherlv_4= 'search' otherlv_5= 'for' ( (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule ) ) (otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) ) )* otherlv_9= 'map' otherlv_10= 'with' ( (lv_optimisationFunction_11_0= ruleInstanceLiteralRule ) ) otherlv_12= 'and' ( (lv_optimisationSpace_13_0= ruleOptimisationGoalRule ) ) (otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) ) )* ( (lv_documentation_16_0= ruleDocumentationRule ) )? otherlv_17= '}' ) ;
    public final EObject ruleProblemRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_3=null;
        Token otherlv_4=null;
        Token otherlv_5=null;
        Token otherlv_7=null;
        Token otherlv_9=null;
        Token otherlv_10=null;
        Token otherlv_12=null;
        Token otherlv_14=null;
        Token otherlv_17=null;
        AntlrDatatypeRuleToken lv_name_2_0 = null;

        EObject lv_searchSpace_6_0 = null;

        EObject lv_searchSpace_8_0 = null;

        EObject lv_optimisationFunction_11_0 = null;

        EObject lv_optimisationSpace_13_0 = null;

        EObject lv_optimisationSpace_15_0 = null;

        EObject lv_documentation_16_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:192:2: ( (otherlv_0= 'specify' ( ( ruleQualifiedName ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= '{' otherlv_4= 'search' otherlv_5= 'for' ( (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule ) ) (otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) ) )* otherlv_9= 'map' otherlv_10= 'with' ( (lv_optimisationFunction_11_0= ruleInstanceLiteralRule ) ) otherlv_12= 'and' ( (lv_optimisationSpace_13_0= ruleOptimisationGoalRule ) ) (otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) ) )* ( (lv_documentation_16_0= ruleDocumentationRule ) )? otherlv_17= '}' ) )
            // InternalOptimisationLanguage.g:193:2: (otherlv_0= 'specify' ( ( ruleQualifiedName ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= '{' otherlv_4= 'search' otherlv_5= 'for' ( (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule ) ) (otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) ) )* otherlv_9= 'map' otherlv_10= 'with' ( (lv_optimisationFunction_11_0= ruleInstanceLiteralRule ) ) otherlv_12= 'and' ( (lv_optimisationSpace_13_0= ruleOptimisationGoalRule ) ) (otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) ) )* ( (lv_documentation_16_0= ruleDocumentationRule ) )? otherlv_17= '}' )
            {
            // InternalOptimisationLanguage.g:193:2: (otherlv_0= 'specify' ( ( ruleQualifiedName ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= '{' otherlv_4= 'search' otherlv_5= 'for' ( (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule ) ) (otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) ) )* otherlv_9= 'map' otherlv_10= 'with' ( (lv_optimisationFunction_11_0= ruleInstanceLiteralRule ) ) otherlv_12= 'and' ( (lv_optimisationSpace_13_0= ruleOptimisationGoalRule ) ) (otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) ) )* ( (lv_documentation_16_0= ruleDocumentationRule ) )? otherlv_17= '}' )
            // InternalOptimisationLanguage.g:194:3: otherlv_0= 'specify' ( ( ruleQualifiedName ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= '{' otherlv_4= 'search' otherlv_5= 'for' ( (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule ) ) (otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) ) )* otherlv_9= 'map' otherlv_10= 'with' ( (lv_optimisationFunction_11_0= ruleInstanceLiteralRule ) ) otherlv_12= 'and' ( (lv_optimisationSpace_13_0= ruleOptimisationGoalRule ) ) (otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) ) )* ( (lv_documentation_16_0= ruleDocumentationRule ) )? otherlv_17= '}'
            {
            otherlv_0=(Token)match(input,18,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getProblemRuleAccess().getSpecifyKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:198:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:199:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:199:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:200:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getProblemRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getProblemRuleAccess().getDefinitionClassDefinitionCrossReference_1_0());
              				
            }
            pushFollow(FOLLOW_4);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalOptimisationLanguage.g:217:3: ( (lv_name_2_0= ruleStringOrId ) )
            // InternalOptimisationLanguage.g:218:4: (lv_name_2_0= ruleStringOrId )
            {
            // InternalOptimisationLanguage.g:218:4: (lv_name_2_0= ruleStringOrId )
            // InternalOptimisationLanguage.g:219:5: lv_name_2_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getProblemRuleAccess().getNameStringOrIdParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_5);
            lv_name_2_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getProblemRuleRule());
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

            otherlv_3=(Token)match(input,16,FOLLOW_9); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getProblemRuleAccess().getLeftCurlyBracketKeyword_3());
              		
            }
            otherlv_4=(Token)match(input,19,FOLLOW_10); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_4, grammarAccess.getProblemRuleAccess().getSearchKeyword_4());
              		
            }
            otherlv_5=(Token)match(input,20,FOLLOW_11); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_5, grammarAccess.getProblemRuleAccess().getForKeyword_5());
              		
            }
            // InternalOptimisationLanguage.g:248:3: ( (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule ) )
            // InternalOptimisationLanguage.g:249:4: (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule )
            {
            // InternalOptimisationLanguage.g:249:4: (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule )
            // InternalOptimisationLanguage.g:250:5: lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getProblemRuleAccess().getSearchSpaceTypeDefinitionReferenceRuleParserRuleCall_6_0());
              				
            }
            pushFollow(FOLLOW_12);
            lv_searchSpace_6_0=ruleTypeDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getProblemRuleRule());
              					}
              					add(
              						current,
              						"searchSpace",
              						lv_searchSpace_6_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.TypeDefinitionReferenceRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalOptimisationLanguage.g:267:3: (otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) ) )*
            loop4:
            do {
                int alt4=2;
                int LA4_0 = input.LA(1);

                if ( (LA4_0==21) ) {
                    alt4=1;
                }


                switch (alt4) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:268:4: otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) )
            	    {
            	    otherlv_7=(Token)match(input,21,FOLLOW_11); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				newLeafNode(otherlv_7, grammarAccess.getProblemRuleAccess().getCommaKeyword_7_0());
            	      			
            	    }
            	    // InternalOptimisationLanguage.g:272:4: ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) )
            	    // InternalOptimisationLanguage.g:273:5: (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule )
            	    {
            	    // InternalOptimisationLanguage.g:273:5: (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule )
            	    // InternalOptimisationLanguage.g:274:6: lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      						newCompositeNode(grammarAccess.getProblemRuleAccess().getSearchSpaceTypeDefinitionReferenceRuleParserRuleCall_7_1_0());
            	      					
            	    }
            	    pushFollow(FOLLOW_12);
            	    lv_searchSpace_8_0=ruleTypeDefinitionReferenceRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      						if (current==null) {
            	      							current = createModelElementForParent(grammarAccess.getProblemRuleRule());
            	      						}
            	      						add(
            	      							current,
            	      							"searchSpace",
            	      							lv_searchSpace_8_0,
            	      							"de.evoal.languages.base.dsl.BaseLanguage.TypeDefinitionReferenceRule");
            	      						afterParserOrEnumRuleCall();
            	      					
            	    }

            	    }


            	    }


            	    }
            	    break;

            	default :
            	    break loop4;
                }
            } while (true);

            otherlv_9=(Token)match(input,22,FOLLOW_13); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_9, grammarAccess.getProblemRuleAccess().getMapKeyword_8());
              		
            }
            otherlv_10=(Token)match(input,23,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_10, grammarAccess.getProblemRuleAccess().getWithKeyword_9());
              		
            }
            // InternalOptimisationLanguage.g:300:3: ( (lv_optimisationFunction_11_0= ruleInstanceLiteralRule ) )
            // InternalOptimisationLanguage.g:301:4: (lv_optimisationFunction_11_0= ruleInstanceLiteralRule )
            {
            // InternalOptimisationLanguage.g:301:4: (lv_optimisationFunction_11_0= ruleInstanceLiteralRule )
            // InternalOptimisationLanguage.g:302:5: lv_optimisationFunction_11_0= ruleInstanceLiteralRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getProblemRuleAccess().getOptimisationFunctionInstanceLiteralRuleParserRuleCall_10_0());
              				
            }
            pushFollow(FOLLOW_14);
            lv_optimisationFunction_11_0=ruleInstanceLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getProblemRuleRule());
              					}
              					set(
              						current,
              						"optimisationFunction",
              						lv_optimisationFunction_11_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.InstanceLiteralRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_12=(Token)match(input,24,FOLLOW_15); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_12, grammarAccess.getProblemRuleAccess().getAndKeyword_11());
              		
            }
            // InternalOptimisationLanguage.g:323:3: ( (lv_optimisationSpace_13_0= ruleOptimisationGoalRule ) )
            // InternalOptimisationLanguage.g:324:4: (lv_optimisationSpace_13_0= ruleOptimisationGoalRule )
            {
            // InternalOptimisationLanguage.g:324:4: (lv_optimisationSpace_13_0= ruleOptimisationGoalRule )
            // InternalOptimisationLanguage.g:325:5: lv_optimisationSpace_13_0= ruleOptimisationGoalRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getProblemRuleAccess().getOptimisationSpaceOptimisationGoalRuleParserRuleCall_12_0());
              				
            }
            pushFollow(FOLLOW_16);
            lv_optimisationSpace_13_0=ruleOptimisationGoalRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getProblemRuleRule());
              					}
              					add(
              						current,
              						"optimisationSpace",
              						lv_optimisationSpace_13_0,
              						"de.evoal.languages.ol.dsl.OptimisationLanguage.OptimisationGoalRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalOptimisationLanguage.g:342:3: (otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) ) )*
            loop5:
            do {
                int alt5=2;
                int LA5_0 = input.LA(1);

                if ( (LA5_0==21) ) {
                    alt5=1;
                }


                switch (alt5) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:343:4: otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) )
            	    {
            	    otherlv_14=(Token)match(input,21,FOLLOW_15); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				newLeafNode(otherlv_14, grammarAccess.getProblemRuleAccess().getCommaKeyword_13_0());
            	      			
            	    }
            	    // InternalOptimisationLanguage.g:347:4: ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) )
            	    // InternalOptimisationLanguage.g:348:5: (lv_optimisationSpace_15_0= ruleOptimisationGoalRule )
            	    {
            	    // InternalOptimisationLanguage.g:348:5: (lv_optimisationSpace_15_0= ruleOptimisationGoalRule )
            	    // InternalOptimisationLanguage.g:349:6: lv_optimisationSpace_15_0= ruleOptimisationGoalRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      						newCompositeNode(grammarAccess.getProblemRuleAccess().getOptimisationSpaceOptimisationGoalRuleParserRuleCall_13_1_0());
            	      					
            	    }
            	    pushFollow(FOLLOW_16);
            	    lv_optimisationSpace_15_0=ruleOptimisationGoalRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      						if (current==null) {
            	      							current = createModelElementForParent(grammarAccess.getProblemRuleRule());
            	      						}
            	      						add(
            	      							current,
            	      							"optimisationSpace",
            	      							lv_optimisationSpace_15_0,
            	      							"de.evoal.languages.ol.dsl.OptimisationLanguage.OptimisationGoalRule");
            	      						afterParserOrEnumRuleCall();
            	      					
            	    }

            	    }


            	    }


            	    }
            	    break;

            	default :
            	    break loop5;
                }
            } while (true);

            // InternalOptimisationLanguage.g:367:3: ( (lv_documentation_16_0= ruleDocumentationRule ) )?
            int alt6=2;
            int LA6_0 = input.LA(1);

            if ( (LA6_0==31) ) {
                alt6=1;
            }
            switch (alt6) {
                case 1 :
                    // InternalOptimisationLanguage.g:368:4: (lv_documentation_16_0= ruleDocumentationRule )
                    {
                    // InternalOptimisationLanguage.g:368:4: (lv_documentation_16_0= ruleDocumentationRule )
                    // InternalOptimisationLanguage.g:369:5: lv_documentation_16_0= ruleDocumentationRule
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getProblemRuleAccess().getDocumentationDocumentationRuleParserRuleCall_14_0());
                      				
                    }
                    pushFollow(FOLLOW_8);
                    lv_documentation_16_0=ruleDocumentationRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getProblemRuleRule());
                      					}
                      					set(
                      						current,
                      						"documentation",
                      						lv_documentation_16_0,
                      						"de.evoal.languages.ol.dsl.OptimisationLanguage.DocumentationRule");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }

            otherlv_17=(Token)match(input,17,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_17, grammarAccess.getProblemRuleAccess().getRightCurlyBracketKeyword_15());
              		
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
    // $ANTLR end "ruleProblemRule"


    // $ANTLR start "entryRuleOptimisationGoalRule"
    // InternalOptimisationLanguage.g:394:1: entryRuleOptimisationGoalRule returns [EObject current=null] : iv_ruleOptimisationGoalRule= ruleOptimisationGoalRule EOF ;
    public final EObject entryRuleOptimisationGoalRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleOptimisationGoalRule = null;


        try {
            // InternalOptimisationLanguage.g:394:61: (iv_ruleOptimisationGoalRule= ruleOptimisationGoalRule EOF )
            // InternalOptimisationLanguage.g:395:2: iv_ruleOptimisationGoalRule= ruleOptimisationGoalRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getOptimisationGoalRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleOptimisationGoalRule=ruleOptimisationGoalRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleOptimisationGoalRule; 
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
    // $ANTLR end "entryRuleOptimisationGoalRule"


    // $ANTLR start "ruleOptimisationGoalRule"
    // InternalOptimisationLanguage.g:401:1: ruleOptimisationGoalRule returns [EObject current=null] : (this_MaximiseGoalRule_0= ruleMaximiseGoalRule | this_MinimiseGoalRule_1= ruleMinimiseGoalRule | this_TargetGoalRule_2= ruleTargetGoalRule ) ;
    public final EObject ruleOptimisationGoalRule() throws RecognitionException {
        EObject current = null;

        EObject this_MaximiseGoalRule_0 = null;

        EObject this_MinimiseGoalRule_1 = null;

        EObject this_TargetGoalRule_2 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:407:2: ( (this_MaximiseGoalRule_0= ruleMaximiseGoalRule | this_MinimiseGoalRule_1= ruleMinimiseGoalRule | this_TargetGoalRule_2= ruleTargetGoalRule ) )
            // InternalOptimisationLanguage.g:408:2: (this_MaximiseGoalRule_0= ruleMaximiseGoalRule | this_MinimiseGoalRule_1= ruleMinimiseGoalRule | this_TargetGoalRule_2= ruleTargetGoalRule )
            {
            // InternalOptimisationLanguage.g:408:2: (this_MaximiseGoalRule_0= ruleMaximiseGoalRule | this_MinimiseGoalRule_1= ruleMinimiseGoalRule | this_TargetGoalRule_2= ruleTargetGoalRule )
            int alt7=3;
            switch ( input.LA(1) ) {
            case 25:
                {
                alt7=1;
                }
                break;
            case 26:
                {
                alt7=2;
                }
                break;
            case 27:
                {
                alt7=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 7, 0, input);

                throw nvae;
            }

            switch (alt7) {
                case 1 :
                    // InternalOptimisationLanguage.g:409:3: this_MaximiseGoalRule_0= ruleMaximiseGoalRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getOptimisationGoalRuleAccess().getMaximiseGoalRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_MaximiseGoalRule_0=ruleMaximiseGoalRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_MaximiseGoalRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:421:3: this_MinimiseGoalRule_1= ruleMinimiseGoalRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getOptimisationGoalRuleAccess().getMinimiseGoalRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_MinimiseGoalRule_1=ruleMinimiseGoalRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_MinimiseGoalRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalOptimisationLanguage.g:433:3: this_TargetGoalRule_2= ruleTargetGoalRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getOptimisationGoalRuleAccess().getTargetGoalRuleParserRuleCall_2());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_TargetGoalRule_2=ruleTargetGoalRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_TargetGoalRule_2;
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
    // $ANTLR end "ruleOptimisationGoalRule"


    // $ANTLR start "entryRuleMaximiseGoalRule"
    // InternalOptimisationLanguage.g:448:1: entryRuleMaximiseGoalRule returns [EObject current=null] : iv_ruleMaximiseGoalRule= ruleMaximiseGoalRule EOF ;
    public final EObject entryRuleMaximiseGoalRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleMaximiseGoalRule = null;


        try {
            // InternalOptimisationLanguage.g:448:57: (iv_ruleMaximiseGoalRule= ruleMaximiseGoalRule EOF )
            // InternalOptimisationLanguage.g:449:2: iv_ruleMaximiseGoalRule= ruleMaximiseGoalRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getMaximiseGoalRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleMaximiseGoalRule=ruleMaximiseGoalRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleMaximiseGoalRule; 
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
    // $ANTLR end "entryRuleMaximiseGoalRule"


    // $ANTLR start "ruleMaximiseGoalRule"
    // InternalOptimisationLanguage.g:455:1: ruleMaximiseGoalRule returns [EObject current=null] : (otherlv_0= 'maximise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) ) ;
    public final EObject ruleMaximiseGoalRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        EObject lv_data_1_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:461:2: ( (otherlv_0= 'maximise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) ) )
            // InternalOptimisationLanguage.g:462:2: (otherlv_0= 'maximise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) )
            {
            // InternalOptimisationLanguage.g:462:2: (otherlv_0= 'maximise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) )
            // InternalOptimisationLanguage.g:463:3: otherlv_0= 'maximise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) )
            {
            otherlv_0=(Token)match(input,25,FOLLOW_11); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getMaximiseGoalRuleAccess().getMaximiseKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:467:3: ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) )
            // InternalOptimisationLanguage.g:468:4: (lv_data_1_0= ruleTypeDefinitionReferenceRule )
            {
            // InternalOptimisationLanguage.g:468:4: (lv_data_1_0= ruleTypeDefinitionReferenceRule )
            // InternalOptimisationLanguage.g:469:5: lv_data_1_0= ruleTypeDefinitionReferenceRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getMaximiseGoalRuleAccess().getDataTypeDefinitionReferenceRuleParserRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_2);
            lv_data_1_0=ruleTypeDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getMaximiseGoalRuleRule());
              					}
              					set(
              						current,
              						"data",
              						lv_data_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.TypeDefinitionReferenceRule");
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
    // $ANTLR end "ruleMaximiseGoalRule"


    // $ANTLR start "entryRuleMinimiseGoalRule"
    // InternalOptimisationLanguage.g:490:1: entryRuleMinimiseGoalRule returns [EObject current=null] : iv_ruleMinimiseGoalRule= ruleMinimiseGoalRule EOF ;
    public final EObject entryRuleMinimiseGoalRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleMinimiseGoalRule = null;


        try {
            // InternalOptimisationLanguage.g:490:57: (iv_ruleMinimiseGoalRule= ruleMinimiseGoalRule EOF )
            // InternalOptimisationLanguage.g:491:2: iv_ruleMinimiseGoalRule= ruleMinimiseGoalRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getMinimiseGoalRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleMinimiseGoalRule=ruleMinimiseGoalRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleMinimiseGoalRule; 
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
    // $ANTLR end "entryRuleMinimiseGoalRule"


    // $ANTLR start "ruleMinimiseGoalRule"
    // InternalOptimisationLanguage.g:497:1: ruleMinimiseGoalRule returns [EObject current=null] : (otherlv_0= 'minimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) ) ;
    public final EObject ruleMinimiseGoalRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        EObject lv_data_1_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:503:2: ( (otherlv_0= 'minimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) ) )
            // InternalOptimisationLanguage.g:504:2: (otherlv_0= 'minimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) )
            {
            // InternalOptimisationLanguage.g:504:2: (otherlv_0= 'minimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) )
            // InternalOptimisationLanguage.g:505:3: otherlv_0= 'minimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) )
            {
            otherlv_0=(Token)match(input,26,FOLLOW_11); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getMinimiseGoalRuleAccess().getMinimiseKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:509:3: ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) )
            // InternalOptimisationLanguage.g:510:4: (lv_data_1_0= ruleTypeDefinitionReferenceRule )
            {
            // InternalOptimisationLanguage.g:510:4: (lv_data_1_0= ruleTypeDefinitionReferenceRule )
            // InternalOptimisationLanguage.g:511:5: lv_data_1_0= ruleTypeDefinitionReferenceRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getMinimiseGoalRuleAccess().getDataTypeDefinitionReferenceRuleParserRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_2);
            lv_data_1_0=ruleTypeDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getMinimiseGoalRuleRule());
              					}
              					set(
              						current,
              						"data",
              						lv_data_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.TypeDefinitionReferenceRule");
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
    // $ANTLR end "ruleMinimiseGoalRule"


    // $ANTLR start "entryRuleTargetGoalRule"
    // InternalOptimisationLanguage.g:532:1: entryRuleTargetGoalRule returns [EObject current=null] : iv_ruleTargetGoalRule= ruleTargetGoalRule EOF ;
    public final EObject entryRuleTargetGoalRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleTargetGoalRule = null;


        try {
            // InternalOptimisationLanguage.g:532:55: (iv_ruleTargetGoalRule= ruleTargetGoalRule EOF )
            // InternalOptimisationLanguage.g:533:2: iv_ruleTargetGoalRule= ruleTargetGoalRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getTargetGoalRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleTargetGoalRule=ruleTargetGoalRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleTargetGoalRule; 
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
    // $ANTLR end "entryRuleTargetGoalRule"


    // $ANTLR start "ruleTargetGoalRule"
    // InternalOptimisationLanguage.g:539:1: ruleTargetGoalRule returns [EObject current=null] : (otherlv_0= 'optimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) otherlv_2= 'towards' ( ( (lv_fromEvaluation_3_0= 'target' ) ) | ( (lv_value_4_0= ruleExpressionRule ) ) ) otherlv_5= 'with' ( (lv_distance_6_0= ruleInstanceLiteralRule ) ) ) ;
    public final EObject ruleTargetGoalRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_2=null;
        Token lv_fromEvaluation_3_0=null;
        Token otherlv_5=null;
        EObject lv_data_1_0 = null;

        EObject lv_value_4_0 = null;

        EObject lv_distance_6_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:545:2: ( (otherlv_0= 'optimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) otherlv_2= 'towards' ( ( (lv_fromEvaluation_3_0= 'target' ) ) | ( (lv_value_4_0= ruleExpressionRule ) ) ) otherlv_5= 'with' ( (lv_distance_6_0= ruleInstanceLiteralRule ) ) ) )
            // InternalOptimisationLanguage.g:546:2: (otherlv_0= 'optimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) otherlv_2= 'towards' ( ( (lv_fromEvaluation_3_0= 'target' ) ) | ( (lv_value_4_0= ruleExpressionRule ) ) ) otherlv_5= 'with' ( (lv_distance_6_0= ruleInstanceLiteralRule ) ) )
            {
            // InternalOptimisationLanguage.g:546:2: (otherlv_0= 'optimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) otherlv_2= 'towards' ( ( (lv_fromEvaluation_3_0= 'target' ) ) | ( (lv_value_4_0= ruleExpressionRule ) ) ) otherlv_5= 'with' ( (lv_distance_6_0= ruleInstanceLiteralRule ) ) )
            // InternalOptimisationLanguage.g:547:3: otherlv_0= 'optimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) otherlv_2= 'towards' ( ( (lv_fromEvaluation_3_0= 'target' ) ) | ( (lv_value_4_0= ruleExpressionRule ) ) ) otherlv_5= 'with' ( (lv_distance_6_0= ruleInstanceLiteralRule ) )
            {
            otherlv_0=(Token)match(input,27,FOLLOW_11); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getTargetGoalRuleAccess().getOptimiseKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:551:3: ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) )
            // InternalOptimisationLanguage.g:552:4: (lv_data_1_0= ruleTypeDefinitionReferenceRule )
            {
            // InternalOptimisationLanguage.g:552:4: (lv_data_1_0= ruleTypeDefinitionReferenceRule )
            // InternalOptimisationLanguage.g:553:5: lv_data_1_0= ruleTypeDefinitionReferenceRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getTargetGoalRuleAccess().getDataTypeDefinitionReferenceRuleParserRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_17);
            lv_data_1_0=ruleTypeDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getTargetGoalRuleRule());
              					}
              					set(
              						current,
              						"data",
              						lv_data_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.TypeDefinitionReferenceRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_2=(Token)match(input,28,FOLLOW_18); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getTargetGoalRuleAccess().getTowardsKeyword_2());
              		
            }
            // InternalOptimisationLanguage.g:574:3: ( ( (lv_fromEvaluation_3_0= 'target' ) ) | ( (lv_value_4_0= ruleExpressionRule ) ) )
            int alt8=2;
            int LA8_0 = input.LA(1);

            if ( (LA8_0==29) ) {
                alt8=1;
            }
            else if ( ((LA8_0>=RULE_STRING && LA8_0<=RULE_QUOTED_ID)||LA8_0==37||LA8_0==39||LA8_0==41||(LA8_0>=43 && LA8_0<=44)||(LA8_0>=46 && LA8_0<=47)||(LA8_0>=50 && LA8_0<=51)||(LA8_0>=60 && LA8_0<=61)) ) {
                alt8=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 8, 0, input);

                throw nvae;
            }
            switch (alt8) {
                case 1 :
                    // InternalOptimisationLanguage.g:575:4: ( (lv_fromEvaluation_3_0= 'target' ) )
                    {
                    // InternalOptimisationLanguage.g:575:4: ( (lv_fromEvaluation_3_0= 'target' ) )
                    // InternalOptimisationLanguage.g:576:5: (lv_fromEvaluation_3_0= 'target' )
                    {
                    // InternalOptimisationLanguage.g:576:5: (lv_fromEvaluation_3_0= 'target' )
                    // InternalOptimisationLanguage.g:577:6: lv_fromEvaluation_3_0= 'target'
                    {
                    lv_fromEvaluation_3_0=(Token)match(input,29,FOLLOW_13); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						newLeafNode(lv_fromEvaluation_3_0, grammarAccess.getTargetGoalRuleAccess().getFromEvaluationTargetKeyword_3_0_0());
                      					
                    }
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElement(grammarAccess.getTargetGoalRuleRule());
                      						}
                      						setWithLastConsumed(current, "fromEvaluation", lv_fromEvaluation_3_0 != null, "target");
                      					
                    }

                    }


                    }


                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:590:4: ( (lv_value_4_0= ruleExpressionRule ) )
                    {
                    // InternalOptimisationLanguage.g:590:4: ( (lv_value_4_0= ruleExpressionRule ) )
                    // InternalOptimisationLanguage.g:591:5: (lv_value_4_0= ruleExpressionRule )
                    {
                    // InternalOptimisationLanguage.g:591:5: (lv_value_4_0= ruleExpressionRule )
                    // InternalOptimisationLanguage.g:592:6: lv_value_4_0= ruleExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getTargetGoalRuleAccess().getValueExpressionRuleParserRuleCall_3_1_0());
                      					
                    }
                    pushFollow(FOLLOW_13);
                    lv_value_4_0=ruleExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getTargetGoalRuleRule());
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


                    }
                    break;

            }

            otherlv_5=(Token)match(input,23,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_5, grammarAccess.getTargetGoalRuleAccess().getWithKeyword_4());
              		
            }
            // InternalOptimisationLanguage.g:614:3: ( (lv_distance_6_0= ruleInstanceLiteralRule ) )
            // InternalOptimisationLanguage.g:615:4: (lv_distance_6_0= ruleInstanceLiteralRule )
            {
            // InternalOptimisationLanguage.g:615:4: (lv_distance_6_0= ruleInstanceLiteralRule )
            // InternalOptimisationLanguage.g:616:5: lv_distance_6_0= ruleInstanceLiteralRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getTargetGoalRuleAccess().getDistanceInstanceLiteralRuleParserRuleCall_5_0());
              				
            }
            pushFollow(FOLLOW_2);
            lv_distance_6_0=ruleInstanceLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getTargetGoalRuleRule());
              					}
              					set(
              						current,
              						"distance",
              						lv_distance_6_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.InstanceLiteralRule");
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
    // $ANTLR end "ruleTargetGoalRule"


    // $ANTLR start "entryRuleAlgorithmInstanceRule"
    // InternalOptimisationLanguage.g:637:1: entryRuleAlgorithmInstanceRule returns [EObject current=null] : iv_ruleAlgorithmInstanceRule= ruleAlgorithmInstanceRule EOF ;
    public final EObject entryRuleAlgorithmInstanceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAlgorithmInstanceRule = null;


        try {
            // InternalOptimisationLanguage.g:637:62: (iv_ruleAlgorithmInstanceRule= ruleAlgorithmInstanceRule EOF )
            // InternalOptimisationLanguage.g:638:2: iv_ruleAlgorithmInstanceRule= ruleAlgorithmInstanceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getAlgorithmInstanceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleAlgorithmInstanceRule=ruleAlgorithmInstanceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleAlgorithmInstanceRule; 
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
    // $ANTLR end "entryRuleAlgorithmInstanceRule"


    // $ANTLR start "ruleAlgorithmInstanceRule"
    // InternalOptimisationLanguage.g:644:1: ruleAlgorithmInstanceRule returns [EObject current=null] : (otherlv_0= 'configure' ( ( ruleQualifiedName ) ) otherlv_2= 'for' ( ( ruleQualifiedName ) ) otherlv_4= '{' ( (lv_attributes_5_0= ruleAttributeRule ) )* ( (lv_documentation_6_0= ruleDocumentationRule ) )? otherlv_7= '}' ) ;
    public final EObject ruleAlgorithmInstanceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_2=null;
        Token otherlv_4=null;
        Token otherlv_7=null;
        EObject lv_attributes_5_0 = null;

        EObject lv_documentation_6_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:650:2: ( (otherlv_0= 'configure' ( ( ruleQualifiedName ) ) otherlv_2= 'for' ( ( ruleQualifiedName ) ) otherlv_4= '{' ( (lv_attributes_5_0= ruleAttributeRule ) )* ( (lv_documentation_6_0= ruleDocumentationRule ) )? otherlv_7= '}' ) )
            // InternalOptimisationLanguage.g:651:2: (otherlv_0= 'configure' ( ( ruleQualifiedName ) ) otherlv_2= 'for' ( ( ruleQualifiedName ) ) otherlv_4= '{' ( (lv_attributes_5_0= ruleAttributeRule ) )* ( (lv_documentation_6_0= ruleDocumentationRule ) )? otherlv_7= '}' )
            {
            // InternalOptimisationLanguage.g:651:2: (otherlv_0= 'configure' ( ( ruleQualifiedName ) ) otherlv_2= 'for' ( ( ruleQualifiedName ) ) otherlv_4= '{' ( (lv_attributes_5_0= ruleAttributeRule ) )* ( (lv_documentation_6_0= ruleDocumentationRule ) )? otherlv_7= '}' )
            // InternalOptimisationLanguage.g:652:3: otherlv_0= 'configure' ( ( ruleQualifiedName ) ) otherlv_2= 'for' ( ( ruleQualifiedName ) ) otherlv_4= '{' ( (lv_attributes_5_0= ruleAttributeRule ) )* ( (lv_documentation_6_0= ruleDocumentationRule ) )? otherlv_7= '}'
            {
            otherlv_0=(Token)match(input,30,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getAlgorithmInstanceRuleAccess().getConfigureKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:656:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:657:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:657:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:658:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getAlgorithmInstanceRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAlgorithmInstanceRuleAccess().getDefinitionClassDefinitionCrossReference_1_0());
              				
            }
            pushFollow(FOLLOW_10);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_2=(Token)match(input,20,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getAlgorithmInstanceRuleAccess().getForKeyword_2());
              		
            }
            // InternalOptimisationLanguage.g:679:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:680:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:680:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:681:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getAlgorithmInstanceRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAlgorithmInstanceRuleAccess().getProblemProblemInstanceCrossReference_3_0());
              				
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

            otherlv_4=(Token)match(input,16,FOLLOW_19); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_4, grammarAccess.getAlgorithmInstanceRuleAccess().getLeftCurlyBracketKeyword_4());
              		
            }
            // InternalOptimisationLanguage.g:702:3: ( (lv_attributes_5_0= ruleAttributeRule ) )*
            loop9:
            do {
                int alt9=2;
                int LA9_0 = input.LA(1);

                if ( ((LA9_0>=RULE_ID && LA9_0<=RULE_QUOTED_ID)) ) {
                    alt9=1;
                }


                switch (alt9) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:703:4: (lv_attributes_5_0= ruleAttributeRule )
            	    {
            	    // InternalOptimisationLanguage.g:703:4: (lv_attributes_5_0= ruleAttributeRule )
            	    // InternalOptimisationLanguage.g:704:5: lv_attributes_5_0= ruleAttributeRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getAlgorithmInstanceRuleAccess().getAttributesAttributeRuleParserRuleCall_5_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_19);
            	    lv_attributes_5_0=ruleAttributeRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getAlgorithmInstanceRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"attributes",
            	      						lv_attributes_5_0,
            	      						"de.evoal.languages.base.dsl.BaseLanguage.AttributeRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop9;
                }
            } while (true);

            // InternalOptimisationLanguage.g:721:3: ( (lv_documentation_6_0= ruleDocumentationRule ) )?
            int alt10=2;
            int LA10_0 = input.LA(1);

            if ( (LA10_0==31) ) {
                alt10=1;
            }
            switch (alt10) {
                case 1 :
                    // InternalOptimisationLanguage.g:722:4: (lv_documentation_6_0= ruleDocumentationRule )
                    {
                    // InternalOptimisationLanguage.g:722:4: (lv_documentation_6_0= ruleDocumentationRule )
                    // InternalOptimisationLanguage.g:723:5: lv_documentation_6_0= ruleDocumentationRule
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getAlgorithmInstanceRuleAccess().getDocumentationDocumentationRuleParserRuleCall_6_0());
                      				
                    }
                    pushFollow(FOLLOW_8);
                    lv_documentation_6_0=ruleDocumentationRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getAlgorithmInstanceRuleRule());
                      					}
                      					set(
                      						current,
                      						"documentation",
                      						lv_documentation_6_0,
                      						"de.evoal.languages.ol.dsl.OptimisationLanguage.DocumentationRule");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }

            otherlv_7=(Token)match(input,17,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_7, grammarAccess.getAlgorithmInstanceRuleAccess().getRightCurlyBracketKeyword_7());
              		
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
    // $ANTLR end "ruleAlgorithmInstanceRule"


    // $ANTLR start "entryRuleDocumentationRule"
    // InternalOptimisationLanguage.g:748:1: entryRuleDocumentationRule returns [EObject current=null] : iv_ruleDocumentationRule= ruleDocumentationRule EOF ;
    public final EObject entryRuleDocumentationRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleDocumentationRule = null;


        try {
            // InternalOptimisationLanguage.g:748:58: (iv_ruleDocumentationRule= ruleDocumentationRule EOF )
            // InternalOptimisationLanguage.g:749:2: iv_ruleDocumentationRule= ruleDocumentationRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getDocumentationRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleDocumentationRule=ruleDocumentationRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleDocumentationRule; 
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
    // $ANTLR end "entryRuleDocumentationRule"


    // $ANTLR start "ruleDocumentationRule"
    // InternalOptimisationLanguage.g:755:1: ruleDocumentationRule returns [EObject current=null] : (otherlv_0= 'document' otherlv_1= ':=' this_ArrayRule_2= ruleArrayRule otherlv_3= ';' ) ;
    public final EObject ruleDocumentationRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_1=null;
        Token otherlv_3=null;
        EObject this_ArrayRule_2 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:761:2: ( (otherlv_0= 'document' otherlv_1= ':=' this_ArrayRule_2= ruleArrayRule otherlv_3= ';' ) )
            // InternalOptimisationLanguage.g:762:2: (otherlv_0= 'document' otherlv_1= ':=' this_ArrayRule_2= ruleArrayRule otherlv_3= ';' )
            {
            // InternalOptimisationLanguage.g:762:2: (otherlv_0= 'document' otherlv_1= ':=' this_ArrayRule_2= ruleArrayRule otherlv_3= ';' )
            // InternalOptimisationLanguage.g:763:3: otherlv_0= 'document' otherlv_1= ':=' this_ArrayRule_2= ruleArrayRule otherlv_3= ';'
            {
            otherlv_0=(Token)match(input,31,FOLLOW_20); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getDocumentationRuleAccess().getDocumentKeyword_0());
              		
            }
            otherlv_1=(Token)match(input,32,FOLLOW_21); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getDocumentationRuleAccess().getColonEqualsSignKeyword_1());
              		
            }
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getDocumentationRuleAccess().getArrayRuleParserRuleCall_2());
              		
            }
            pushFollow(FOLLOW_22);
            this_ArrayRule_2=ruleArrayRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_ArrayRule_2;
              			afterParserOrEnumRuleCall();
              		
            }
            otherlv_3=(Token)match(input,33,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getDocumentationRuleAccess().getSemicolonKeyword_3());
              		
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
    // $ANTLR end "ruleDocumentationRule"


    // $ANTLR start "entryRuleExpressionRule"
    // InternalOptimisationLanguage.g:790:1: entryRuleExpressionRule returns [EObject current=null] : iv_ruleExpressionRule= ruleExpressionRule EOF ;
    public final EObject entryRuleExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:790:55: (iv_ruleExpressionRule= ruleExpressionRule EOF )
            // InternalOptimisationLanguage.g:791:2: iv_ruleExpressionRule= ruleExpressionRule EOF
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
    // InternalOptimisationLanguage.g:797:1: ruleExpressionRule returns [EObject current=null] : this_OrExpressionRule_0= ruleOrExpressionRule ;
    public final EObject ruleExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_OrExpressionRule_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:803:2: (this_OrExpressionRule_0= ruleOrExpressionRule )
            // InternalOptimisationLanguage.g:804:2: this_OrExpressionRule_0= ruleOrExpressionRule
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
    // InternalOptimisationLanguage.g:818:1: entryRuleOrExpressionRule returns [EObject current=null] : iv_ruleOrExpressionRule= ruleOrExpressionRule EOF ;
    public final EObject entryRuleOrExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleOrExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:818:57: (iv_ruleOrExpressionRule= ruleOrExpressionRule EOF )
            // InternalOptimisationLanguage.g:819:2: iv_ruleOrExpressionRule= ruleOrExpressionRule EOF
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
    // InternalOptimisationLanguage.g:825:1: ruleOrExpressionRule returns [EObject current=null] : (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? ) ;
    public final EObject ruleOrExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_XorExpressionRule_0 = null;

        EObject lv_subExpressions_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:831:2: ( (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? ) )
            // InternalOptimisationLanguage.g:832:2: (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? )
            {
            // InternalOptimisationLanguage.g:832:2: (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? )
            // InternalOptimisationLanguage.g:833:3: this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )?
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
            // InternalOptimisationLanguage.g:844:3: ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )?
            int alt12=2;
            int LA12_0 = input.LA(1);

            if ( (LA12_0==34) ) {
                alt12=1;
            }
            switch (alt12) {
                case 1 :
                    // InternalOptimisationLanguage.g:845:4: () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+
                    {
                    // InternalOptimisationLanguage.g:845:4: ()
                    // InternalOptimisationLanguage.g:846:5: 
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

                    // InternalOptimisationLanguage.g:855:4: (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+
                    int cnt11=0;
                    loop11:
                    do {
                        int alt11=2;
                        int LA11_0 = input.LA(1);

                        if ( (LA11_0==34) ) {
                            alt11=1;
                        }


                        switch (alt11) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:856:5: otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) )
                    	    {
                    	    otherlv_2=(Token)match(input,34,FOLLOW_18); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_2, grammarAccess.getOrExpressionRuleAccess().getORKeyword_1_1_0());
                    	      				
                    	    }
                    	    // InternalOptimisationLanguage.g:860:5: ( (lv_subExpressions_3_0= ruleXorExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:861:6: (lv_subExpressions_3_0= ruleXorExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:861:6: (lv_subExpressions_3_0= ruleXorExpressionRule )
                    	    // InternalOptimisationLanguage.g:862:7: lv_subExpressions_3_0= ruleXorExpressionRule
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
                    	    if ( cnt11 >= 1 ) break loop11;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(11, input);
                                throw eee;
                        }
                        cnt11++;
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
    // InternalOptimisationLanguage.g:885:1: entryRuleXorExpressionRule returns [EObject current=null] : iv_ruleXorExpressionRule= ruleXorExpressionRule EOF ;
    public final EObject entryRuleXorExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleXorExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:885:58: (iv_ruleXorExpressionRule= ruleXorExpressionRule EOF )
            // InternalOptimisationLanguage.g:886:2: iv_ruleXorExpressionRule= ruleXorExpressionRule EOF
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
    // InternalOptimisationLanguage.g:892:1: ruleXorExpressionRule returns [EObject current=null] : (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? ) ;
    public final EObject ruleXorExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_AndExpressionRule_0 = null;

        EObject lv_subExpressions_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:898:2: ( (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? ) )
            // InternalOptimisationLanguage.g:899:2: (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? )
            {
            // InternalOptimisationLanguage.g:899:2: (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? )
            // InternalOptimisationLanguage.g:900:3: this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )?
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
            // InternalOptimisationLanguage.g:911:3: ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )?
            int alt14=2;
            int LA14_0 = input.LA(1);

            if ( (LA14_0==35) ) {
                alt14=1;
            }
            switch (alt14) {
                case 1 :
                    // InternalOptimisationLanguage.g:912:4: () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+
                    {
                    // InternalOptimisationLanguage.g:912:4: ()
                    // InternalOptimisationLanguage.g:913:5: 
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

                    // InternalOptimisationLanguage.g:922:4: (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+
                    int cnt13=0;
                    loop13:
                    do {
                        int alt13=2;
                        int LA13_0 = input.LA(1);

                        if ( (LA13_0==35) ) {
                            alt13=1;
                        }


                        switch (alt13) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:923:5: otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) )
                    	    {
                    	    otherlv_2=(Token)match(input,35,FOLLOW_18); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_2, grammarAccess.getXorExpressionRuleAccess().getXORKeyword_1_1_0());
                    	      				
                    	    }
                    	    // InternalOptimisationLanguage.g:927:5: ( (lv_subExpressions_3_0= ruleAndExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:928:6: (lv_subExpressions_3_0= ruleAndExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:928:6: (lv_subExpressions_3_0= ruleAndExpressionRule )
                    	    // InternalOptimisationLanguage.g:929:7: lv_subExpressions_3_0= ruleAndExpressionRule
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
                    	    if ( cnt13 >= 1 ) break loop13;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(13, input);
                                throw eee;
                        }
                        cnt13++;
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
    // InternalOptimisationLanguage.g:952:1: entryRuleAndExpressionRule returns [EObject current=null] : iv_ruleAndExpressionRule= ruleAndExpressionRule EOF ;
    public final EObject entryRuleAndExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAndExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:952:58: (iv_ruleAndExpressionRule= ruleAndExpressionRule EOF )
            // InternalOptimisationLanguage.g:953:2: iv_ruleAndExpressionRule= ruleAndExpressionRule EOF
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
    // InternalOptimisationLanguage.g:959:1: ruleAndExpressionRule returns [EObject current=null] : (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? ) ;
    public final EObject ruleAndExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_NotExpressionRule_0 = null;

        EObject lv_subExpressions_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:965:2: ( (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? ) )
            // InternalOptimisationLanguage.g:966:2: (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? )
            {
            // InternalOptimisationLanguage.g:966:2: (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? )
            // InternalOptimisationLanguage.g:967:3: this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )?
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
            // InternalOptimisationLanguage.g:978:3: ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )?
            int alt16=2;
            int LA16_0 = input.LA(1);

            if ( (LA16_0==36) ) {
                alt16=1;
            }
            switch (alt16) {
                case 1 :
                    // InternalOptimisationLanguage.g:979:4: () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+
                    {
                    // InternalOptimisationLanguage.g:979:4: ()
                    // InternalOptimisationLanguage.g:980:5: 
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

                    // InternalOptimisationLanguage.g:989:4: (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+
                    int cnt15=0;
                    loop15:
                    do {
                        int alt15=2;
                        int LA15_0 = input.LA(1);

                        if ( (LA15_0==36) ) {
                            alt15=1;
                        }


                        switch (alt15) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:990:5: otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) )
                    	    {
                    	    otherlv_2=(Token)match(input,36,FOLLOW_18); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_2, grammarAccess.getAndExpressionRuleAccess().getANDKeyword_1_1_0());
                    	      				
                    	    }
                    	    // InternalOptimisationLanguage.g:994:5: ( (lv_subExpressions_3_0= ruleNotExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:995:6: (lv_subExpressions_3_0= ruleNotExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:995:6: (lv_subExpressions_3_0= ruleNotExpressionRule )
                    	    // InternalOptimisationLanguage.g:996:7: lv_subExpressions_3_0= ruleNotExpressionRule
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
                    	    if ( cnt15 >= 1 ) break loop15;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(15, input);
                                throw eee;
                        }
                        cnt15++;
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
    // InternalOptimisationLanguage.g:1019:1: entryRuleNotExpressionRule returns [EObject current=null] : iv_ruleNotExpressionRule= ruleNotExpressionRule EOF ;
    public final EObject entryRuleNotExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleNotExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1019:58: (iv_ruleNotExpressionRule= ruleNotExpressionRule EOF )
            // InternalOptimisationLanguage.g:1020:2: iv_ruleNotExpressionRule= ruleNotExpressionRule EOF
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
    // InternalOptimisationLanguage.g:1026:1: ruleNotExpressionRule returns [EObject current=null] : (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) ) ;
    public final EObject ruleNotExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_ComparisonExpressionRule_0 = null;

        EObject lv_operand_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1032:2: ( (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) ) )
            // InternalOptimisationLanguage.g:1033:2: (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) )
            {
            // InternalOptimisationLanguage.g:1033:2: (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) )
            int alt17=2;
            int LA17_0 = input.LA(1);

            if ( ((LA17_0>=RULE_STRING && LA17_0<=RULE_QUOTED_ID)||LA17_0==39||LA17_0==41||(LA17_0>=43 && LA17_0<=44)||(LA17_0>=46 && LA17_0<=47)||(LA17_0>=50 && LA17_0<=51)||(LA17_0>=60 && LA17_0<=61)) ) {
                alt17=1;
            }
            else if ( (LA17_0==37) ) {
                alt17=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 17, 0, input);

                throw nvae;
            }
            switch (alt17) {
                case 1 :
                    // InternalOptimisationLanguage.g:1034:3: this_ComparisonExpressionRule_0= ruleComparisonExpressionRule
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
                    // InternalOptimisationLanguage.g:1046:3: ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) )
                    {
                    // InternalOptimisationLanguage.g:1046:3: ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) )
                    // InternalOptimisationLanguage.g:1047:4: () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) )
                    {
                    // InternalOptimisationLanguage.g:1047:4: ()
                    // InternalOptimisationLanguage.g:1048:5: 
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

                    otherlv_2=(Token)match(input,37,FOLLOW_26); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_2, grammarAccess.getNotExpressionRuleAccess().getExclamationMarkKeyword_1_1());
                      			
                    }
                    // InternalOptimisationLanguage.g:1061:4: ( (lv_operand_3_0= ruleComparisonExpressionRule ) )
                    // InternalOptimisationLanguage.g:1062:5: (lv_operand_3_0= ruleComparisonExpressionRule )
                    {
                    // InternalOptimisationLanguage.g:1062:5: (lv_operand_3_0= ruleComparisonExpressionRule )
                    // InternalOptimisationLanguage.g:1063:6: lv_operand_3_0= ruleComparisonExpressionRule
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
    // InternalOptimisationLanguage.g:1085:1: entryRuleComparisonExpressionRule returns [EObject current=null] : iv_ruleComparisonExpressionRule= ruleComparisonExpressionRule EOF ;
    public final EObject entryRuleComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleComparisonExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1085:65: (iv_ruleComparisonExpressionRule= ruleComparisonExpressionRule EOF )
            // InternalOptimisationLanguage.g:1086:2: iv_ruleComparisonExpressionRule= ruleComparisonExpressionRule EOF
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
    // InternalOptimisationLanguage.g:1092:1: ruleComparisonExpressionRule returns [EObject current=null] : (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? ) ;
    public final EObject ruleComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_AddOrSubtractExpressionRule_0 = null;

        EObject lv_comparison_2_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1098:2: ( (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? ) )
            // InternalOptimisationLanguage.g:1099:2: (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? )
            {
            // InternalOptimisationLanguage.g:1099:2: (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? )
            // InternalOptimisationLanguage.g:1100:3: this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )?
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
            // InternalOptimisationLanguage.g:1111:3: ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )?
            int alt19=2;
            int LA19_0 = input.LA(1);

            if ( ((LA19_0>=54 && LA19_0<=59)) ) {
                alt19=1;
            }
            switch (alt19) {
                case 1 :
                    // InternalOptimisationLanguage.g:1112:4: () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+
                    {
                    // InternalOptimisationLanguage.g:1112:4: ()
                    // InternalOptimisationLanguage.g:1113:5: 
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

                    // InternalOptimisationLanguage.g:1122:4: ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+
                    int cnt18=0;
                    loop18:
                    do {
                        int alt18=2;
                        int LA18_0 = input.LA(1);

                        if ( ((LA18_0>=54 && LA18_0<=59)) ) {
                            alt18=1;
                        }


                        switch (alt18) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1123:5: (lv_comparison_2_0= rulePartialComparisonExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1123:5: (lv_comparison_2_0= rulePartialComparisonExpressionRule )
                    	    // InternalOptimisationLanguage.g:1124:6: lv_comparison_2_0= rulePartialComparisonExpressionRule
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
    // $ANTLR end "ruleComparisonExpressionRule"


    // $ANTLR start "entryRulePartialComparisonExpressionRule"
    // InternalOptimisationLanguage.g:1146:1: entryRulePartialComparisonExpressionRule returns [EObject current=null] : iv_rulePartialComparisonExpressionRule= rulePartialComparisonExpressionRule EOF ;
    public final EObject entryRulePartialComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePartialComparisonExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1146:72: (iv_rulePartialComparisonExpressionRule= rulePartialComparisonExpressionRule EOF )
            // InternalOptimisationLanguage.g:1147:2: iv_rulePartialComparisonExpressionRule= rulePartialComparisonExpressionRule EOF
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
    // InternalOptimisationLanguage.g:1153:1: rulePartialComparisonExpressionRule returns [EObject current=null] : ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) ) ;
    public final EObject rulePartialComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        Enumerator lv_operator_0_0 = null;

        EObject lv_subExpression_1_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1159:2: ( ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) ) )
            // InternalOptimisationLanguage.g:1160:2: ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) )
            {
            // InternalOptimisationLanguage.g:1160:2: ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) )
            // InternalOptimisationLanguage.g:1161:3: ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) )
            {
            // InternalOptimisationLanguage.g:1161:3: ( (lv_operator_0_0= ruleComparisonOperatorRule ) )
            // InternalOptimisationLanguage.g:1162:4: (lv_operator_0_0= ruleComparisonOperatorRule )
            {
            // InternalOptimisationLanguage.g:1162:4: (lv_operator_0_0= ruleComparisonOperatorRule )
            // InternalOptimisationLanguage.g:1163:5: lv_operator_0_0= ruleComparisonOperatorRule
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

            // InternalOptimisationLanguage.g:1180:3: ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) )
            // InternalOptimisationLanguage.g:1181:4: (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule )
            {
            // InternalOptimisationLanguage.g:1181:4: (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule )
            // InternalOptimisationLanguage.g:1182:5: lv_subExpression_1_0= ruleAddOrSubtractExpressionRule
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
    // InternalOptimisationLanguage.g:1203:1: entryRuleAddOrSubtractExpressionRule returns [EObject current=null] : iv_ruleAddOrSubtractExpressionRule= ruleAddOrSubtractExpressionRule EOF ;
    public final EObject entryRuleAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAddOrSubtractExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1203:68: (iv_ruleAddOrSubtractExpressionRule= ruleAddOrSubtractExpressionRule EOF )
            // InternalOptimisationLanguage.g:1204:2: iv_ruleAddOrSubtractExpressionRule= ruleAddOrSubtractExpressionRule EOF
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
    // InternalOptimisationLanguage.g:1210:1: ruleAddOrSubtractExpressionRule returns [EObject current=null] : (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? ) ;
    public final EObject ruleAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_MultiplyDivideModuloExpressionRule_0 = null;

        Enumerator lv_operators_2_0 = null;

        EObject lv_operands_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1216:2: ( (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? ) )
            // InternalOptimisationLanguage.g:1217:2: (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? )
            {
            // InternalOptimisationLanguage.g:1217:2: (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? )
            // InternalOptimisationLanguage.g:1218:3: this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )?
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
            // InternalOptimisationLanguage.g:1229:3: ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )?
            int alt21=2;
            int LA21_0 = input.LA(1);

            if ( ((LA21_0>=60 && LA21_0<=61)) ) {
                alt21=1;
            }
            switch (alt21) {
                case 1 :
                    // InternalOptimisationLanguage.g:1230:4: () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+
                    {
                    // InternalOptimisationLanguage.g:1230:4: ()
                    // InternalOptimisationLanguage.g:1231:5: 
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

                    // InternalOptimisationLanguage.g:1240:4: ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+
                    int cnt20=0;
                    loop20:
                    do {
                        int alt20=2;
                        int LA20_0 = input.LA(1);

                        if ( ((LA20_0>=60 && LA20_0<=61)) ) {
                            alt20=1;
                        }


                        switch (alt20) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1241:5: ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) )
                    	    {
                    	    // InternalOptimisationLanguage.g:1241:5: ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )
                    	    // InternalOptimisationLanguage.g:1242:6: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1242:6: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    // InternalOptimisationLanguage.g:1243:7: lv_operators_2_0= ruleAddOrSubtractOperatorRule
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

                    	    // InternalOptimisationLanguage.g:1260:5: ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:1261:6: (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1261:6: (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule )
                    	    // InternalOptimisationLanguage.g:1262:7: lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule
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
    // $ANTLR end "ruleAddOrSubtractExpressionRule"


    // $ANTLR start "entryRuleMultiplyDivideModuloExpressionRule"
    // InternalOptimisationLanguage.g:1285:1: entryRuleMultiplyDivideModuloExpressionRule returns [EObject current=null] : iv_ruleMultiplyDivideModuloExpressionRule= ruleMultiplyDivideModuloExpressionRule EOF ;
    public final EObject entryRuleMultiplyDivideModuloExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleMultiplyDivideModuloExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1285:75: (iv_ruleMultiplyDivideModuloExpressionRule= ruleMultiplyDivideModuloExpressionRule EOF )
            // InternalOptimisationLanguage.g:1286:2: iv_ruleMultiplyDivideModuloExpressionRule= ruleMultiplyDivideModuloExpressionRule EOF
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
    // InternalOptimisationLanguage.g:1292:1: ruleMultiplyDivideModuloExpressionRule returns [EObject current=null] : (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? ) ;
    public final EObject ruleMultiplyDivideModuloExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_PowerOfExpressionRule_0 = null;

        Enumerator lv_operators_2_0 = null;

        EObject lv_operands_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1298:2: ( (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? ) )
            // InternalOptimisationLanguage.g:1299:2: (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? )
            {
            // InternalOptimisationLanguage.g:1299:2: (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? )
            // InternalOptimisationLanguage.g:1300:3: this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )?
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
            // InternalOptimisationLanguage.g:1311:3: ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )?
            int alt23=2;
            int LA23_0 = input.LA(1);

            if ( ((LA23_0>=62 && LA23_0<=64)) ) {
                alt23=1;
            }
            switch (alt23) {
                case 1 :
                    // InternalOptimisationLanguage.g:1312:4: () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+
                    {
                    // InternalOptimisationLanguage.g:1312:4: ()
                    // InternalOptimisationLanguage.g:1313:5: 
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

                    // InternalOptimisationLanguage.g:1322:4: ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+
                    int cnt22=0;
                    loop22:
                    do {
                        int alt22=2;
                        int LA22_0 = input.LA(1);

                        if ( ((LA22_0>=62 && LA22_0<=64)) ) {
                            alt22=1;
                        }


                        switch (alt22) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1323:5: ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) )
                    	    {
                    	    // InternalOptimisationLanguage.g:1323:5: ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) )
                    	    // InternalOptimisationLanguage.g:1324:6: (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1324:6: (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule )
                    	    // InternalOptimisationLanguage.g:1325:7: lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule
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

                    	    // InternalOptimisationLanguage.g:1342:5: ( (lv_operands_3_0= rulePowerOfExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:1343:6: (lv_operands_3_0= rulePowerOfExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1343:6: (lv_operands_3_0= rulePowerOfExpressionRule )
                    	    // InternalOptimisationLanguage.g:1344:7: lv_operands_3_0= rulePowerOfExpressionRule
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
                    	    if ( cnt22 >= 1 ) break loop22;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(22, input);
                                throw eee;
                        }
                        cnt22++;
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
    // InternalOptimisationLanguage.g:1367:1: entryRulePowerOfExpressionRule returns [EObject current=null] : iv_rulePowerOfExpressionRule= rulePowerOfExpressionRule EOF ;
    public final EObject entryRulePowerOfExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePowerOfExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1367:62: (iv_rulePowerOfExpressionRule= rulePowerOfExpressionRule EOF )
            // InternalOptimisationLanguage.g:1368:2: iv_rulePowerOfExpressionRule= rulePowerOfExpressionRule EOF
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
    // InternalOptimisationLanguage.g:1374:1: rulePowerOfExpressionRule returns [EObject current=null] : (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? ) ;
    public final EObject rulePowerOfExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_UnaryAddOrSubtractExpressionRule_0 = null;

        EObject lv_rightOperand_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1380:2: ( (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? ) )
            // InternalOptimisationLanguage.g:1381:2: (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? )
            {
            // InternalOptimisationLanguage.g:1381:2: (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? )
            // InternalOptimisationLanguage.g:1382:3: this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )?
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
            // InternalOptimisationLanguage.g:1393:3: ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )?
            int alt24=2;
            int LA24_0 = input.LA(1);

            if ( (LA24_0==38) ) {
                alt24=1;
            }
            switch (alt24) {
                case 1 :
                    // InternalOptimisationLanguage.g:1394:4: () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) )
                    {
                    // InternalOptimisationLanguage.g:1394:4: ()
                    // InternalOptimisationLanguage.g:1395:5: 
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

                    otherlv_2=(Token)match(input,38,FOLLOW_26); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_2, grammarAccess.getPowerOfExpressionRuleAccess().getCircumflexAccentKeyword_1_1());
                      			
                    }
                    // InternalOptimisationLanguage.g:1408:4: ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) )
                    // InternalOptimisationLanguage.g:1409:5: (lv_rightOperand_3_0= rulePowerOfExpressionRule )
                    {
                    // InternalOptimisationLanguage.g:1409:5: (lv_rightOperand_3_0= rulePowerOfExpressionRule )
                    // InternalOptimisationLanguage.g:1410:6: lv_rightOperand_3_0= rulePowerOfExpressionRule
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
    // InternalOptimisationLanguage.g:1432:1: entryRuleUnaryAddOrSubtractExpressionRule returns [EObject current=null] : iv_ruleUnaryAddOrSubtractExpressionRule= ruleUnaryAddOrSubtractExpressionRule EOF ;
    public final EObject entryRuleUnaryAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleUnaryAddOrSubtractExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1432:73: (iv_ruleUnaryAddOrSubtractExpressionRule= ruleUnaryAddOrSubtractExpressionRule EOF )
            // InternalOptimisationLanguage.g:1433:2: iv_ruleUnaryAddOrSubtractExpressionRule= ruleUnaryAddOrSubtractExpressionRule EOF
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
    // InternalOptimisationLanguage.g:1439:1: ruleUnaryAddOrSubtractExpressionRule returns [EObject current=null] : (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) ) ;
    public final EObject ruleUnaryAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_PrimaryExpressionRule_0 = null;

        Enumerator lv_operators_2_0 = null;

        EObject lv_subExpression_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1445:2: ( (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) ) )
            // InternalOptimisationLanguage.g:1446:2: (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) )
            {
            // InternalOptimisationLanguage.g:1446:2: (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) )
            int alt26=2;
            int LA26_0 = input.LA(1);

            if ( ((LA26_0>=RULE_STRING && LA26_0<=RULE_QUOTED_ID)||LA26_0==39||LA26_0==41||(LA26_0>=43 && LA26_0<=44)||(LA26_0>=46 && LA26_0<=47)||(LA26_0>=50 && LA26_0<=51)) ) {
                alt26=1;
            }
            else if ( ((LA26_0>=60 && LA26_0<=61)) ) {
                alt26=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 26, 0, input);

                throw nvae;
            }
            switch (alt26) {
                case 1 :
                    // InternalOptimisationLanguage.g:1447:3: this_PrimaryExpressionRule_0= rulePrimaryExpressionRule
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
                    // InternalOptimisationLanguage.g:1459:3: ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) )
                    {
                    // InternalOptimisationLanguage.g:1459:3: ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) )
                    // InternalOptimisationLanguage.g:1460:4: () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) )
                    {
                    // InternalOptimisationLanguage.g:1460:4: ()
                    // InternalOptimisationLanguage.g:1461:5: 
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

                    // InternalOptimisationLanguage.g:1470:4: ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+
                    int cnt25=0;
                    loop25:
                    do {
                        int alt25=2;
                        int LA25_0 = input.LA(1);

                        if ( ((LA25_0>=60 && LA25_0<=61)) ) {
                            alt25=1;
                        }


                        switch (alt25) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1471:5: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1471:5: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    // InternalOptimisationLanguage.g:1472:6: lv_operators_2_0= ruleAddOrSubtractOperatorRule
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
                    	    if ( cnt25 >= 1 ) break loop25;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(25, input);
                                throw eee;
                        }
                        cnt25++;
                    } while (true);

                    // InternalOptimisationLanguage.g:1489:4: ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) )
                    // InternalOptimisationLanguage.g:1490:5: (lv_subExpression_3_0= rulePrimaryExpressionRule )
                    {
                    // InternalOptimisationLanguage.g:1490:5: (lv_subExpression_3_0= rulePrimaryExpressionRule )
                    // InternalOptimisationLanguage.g:1491:6: lv_subExpression_3_0= rulePrimaryExpressionRule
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
    // InternalOptimisationLanguage.g:1513:1: entryRulePrimaryExpressionRule returns [EObject current=null] : iv_rulePrimaryExpressionRule= rulePrimaryExpressionRule EOF ;
    public final EObject entryRulePrimaryExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePrimaryExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1513:62: (iv_rulePrimaryExpressionRule= rulePrimaryExpressionRule EOF )
            // InternalOptimisationLanguage.g:1514:2: iv_rulePrimaryExpressionRule= rulePrimaryExpressionRule EOF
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
    // InternalOptimisationLanguage.g:1520:1: rulePrimaryExpressionRule returns [EObject current=null] : (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule ) ;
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
            // InternalOptimisationLanguage.g:1526:2: ( (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule ) )
            // InternalOptimisationLanguage.g:1527:2: (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule )
            {
            // InternalOptimisationLanguage.g:1527:2: (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule )
            int alt27=6;
            alt27 = dfa27.predict(input);
            switch (alt27) {
                case 1 :
                    // InternalOptimisationLanguage.g:1528:3: this_ArrayRule_0= ruleArrayRule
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
                    // InternalOptimisationLanguage.g:1540:3: this_CallRule_1= ruleCallRule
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
                    // InternalOptimisationLanguage.g:1552:3: this_LiteralRule_2= ruleLiteralRule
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
                    // InternalOptimisationLanguage.g:1564:3: (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' )
                    {
                    // InternalOptimisationLanguage.g:1564:3: (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' )
                    // InternalOptimisationLanguage.g:1565:4: otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')'
                    {
                    otherlv_3=(Token)match(input,39,FOLLOW_18); if (state.failed) return current;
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
                    // InternalOptimisationLanguage.g:1586:3: this_PathExpressionRule_6= rulePathExpressionRule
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
                    // InternalOptimisationLanguage.g:1598:3: this_ReferenceRule_7= ruleReferenceRule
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
    // InternalOptimisationLanguage.g:1613:1: entryRuleArrayRule returns [EObject current=null] : iv_ruleArrayRule= ruleArrayRule EOF ;
    public final EObject entryRuleArrayRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleArrayRule = null;


        try {
            // InternalOptimisationLanguage.g:1613:50: (iv_ruleArrayRule= ruleArrayRule EOF )
            // InternalOptimisationLanguage.g:1614:2: iv_ruleArrayRule= ruleArrayRule EOF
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
    // InternalOptimisationLanguage.g:1620:1: ruleArrayRule returns [EObject current=null] : ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' ) ;
    public final EObject ruleArrayRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_5=null;
        EObject lv_values_2_0 = null;

        EObject lv_values_4_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1626:2: ( ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' ) )
            // InternalOptimisationLanguage.g:1627:2: ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' )
            {
            // InternalOptimisationLanguage.g:1627:2: ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' )
            // InternalOptimisationLanguage.g:1628:3: () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']'
            {
            // InternalOptimisationLanguage.g:1628:3: ()
            // InternalOptimisationLanguage.g:1629:4: 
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

            otherlv_1=(Token)match(input,41,FOLLOW_32); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getArrayRuleAccess().getLeftSquareBracketKeyword_1());
              		
            }
            // InternalOptimisationLanguage.g:1642:3: ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )?
            int alt29=2;
            int LA29_0 = input.LA(1);

            if ( ((LA29_0>=RULE_STRING && LA29_0<=RULE_QUOTED_ID)||LA29_0==37||LA29_0==39||LA29_0==41||(LA29_0>=43 && LA29_0<=44)||(LA29_0>=46 && LA29_0<=47)||(LA29_0>=50 && LA29_0<=51)||(LA29_0>=60 && LA29_0<=61)) ) {
                alt29=1;
            }
            switch (alt29) {
                case 1 :
                    // InternalOptimisationLanguage.g:1643:4: ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )*
                    {
                    // InternalOptimisationLanguage.g:1643:4: ( (lv_values_2_0= ruleExpressionRule ) )
                    // InternalOptimisationLanguage.g:1644:5: (lv_values_2_0= ruleExpressionRule )
                    {
                    // InternalOptimisationLanguage.g:1644:5: (lv_values_2_0= ruleExpressionRule )
                    // InternalOptimisationLanguage.g:1645:6: lv_values_2_0= ruleExpressionRule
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

                    // InternalOptimisationLanguage.g:1662:4: (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )*
                    loop28:
                    do {
                        int alt28=2;
                        int LA28_0 = input.LA(1);

                        if ( (LA28_0==21) ) {
                            alt28=1;
                        }


                        switch (alt28) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1663:5: otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) )
                    	    {
                    	    otherlv_3=(Token)match(input,21,FOLLOW_18); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_3, grammarAccess.getArrayRuleAccess().getCommaKeyword_2_1_0());
                    	      				
                    	    }
                    	    // InternalOptimisationLanguage.g:1667:5: ( (lv_values_4_0= ruleExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:1668:6: (lv_values_4_0= ruleExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1668:6: (lv_values_4_0= ruleExpressionRule )
                    	    // InternalOptimisationLanguage.g:1669:7: lv_values_4_0= ruleExpressionRule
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
                    	    break loop28;
                        }
                    } while (true);


                    }
                    break;

            }

            otherlv_5=(Token)match(input,42,FOLLOW_2); if (state.failed) return current;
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
    // InternalOptimisationLanguage.g:1696:1: entryRulePathExpressionRule returns [EObject current=null] : iv_rulePathExpressionRule= rulePathExpressionRule EOF ;
    public final EObject entryRulePathExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePathExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1696:59: (iv_rulePathExpressionRule= rulePathExpressionRule EOF )
            // InternalOptimisationLanguage.g:1697:2: iv_rulePathExpressionRule= rulePathExpressionRule EOF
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
    // InternalOptimisationLanguage.g:1703:1: rulePathExpressionRule returns [EObject current=null] : (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) ) ;
    public final EObject rulePathExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token lv_path_1_0=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1709:2: ( (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) ) )
            // InternalOptimisationLanguage.g:1710:2: (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) )
            {
            // InternalOptimisationLanguage.g:1710:2: (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) )
            // InternalOptimisationLanguage.g:1711:3: otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) )
            {
            otherlv_0=(Token)match(input,43,FOLLOW_34); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getPathExpressionRuleAccess().getPathKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:1715:3: ( (lv_path_1_0= RULE_STRING ) )
            // InternalOptimisationLanguage.g:1716:4: (lv_path_1_0= RULE_STRING )
            {
            // InternalOptimisationLanguage.g:1716:4: (lv_path_1_0= RULE_STRING )
            // InternalOptimisationLanguage.g:1717:5: lv_path_1_0= RULE_STRING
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
    // InternalOptimisationLanguage.g:1737:1: entryRuleCallRule returns [EObject current=null] : iv_ruleCallRule= ruleCallRule EOF ;
    public final EObject entryRuleCallRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleCallRule = null;


        try {
            // InternalOptimisationLanguage.g:1737:49: (iv_ruleCallRule= ruleCallRule EOF )
            // InternalOptimisationLanguage.g:1738:2: iv_ruleCallRule= ruleCallRule EOF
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
    // InternalOptimisationLanguage.g:1744:1: ruleCallRule returns [EObject current=null] : ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' ) ;
    public final EObject ruleCallRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_5=null;
        EObject lv_parameters_2_0 = null;

        EObject lv_parameters_4_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1750:2: ( ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' ) )
            // InternalOptimisationLanguage.g:1751:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' )
            {
            // InternalOptimisationLanguage.g:1751:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' )
            // InternalOptimisationLanguage.g:1752:3: ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')'
            {
            // InternalOptimisationLanguage.g:1752:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:1753:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:1753:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:1754:5: ruleQualifiedName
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
            pushFollow(FOLLOW_35);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_1=(Token)match(input,39,FOLLOW_36); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getCallRuleAccess().getLeftParenthesisKeyword_1());
              		
            }
            // InternalOptimisationLanguage.g:1775:3: ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )?
            int alt31=2;
            int LA31_0 = input.LA(1);

            if ( ((LA31_0>=RULE_STRING && LA31_0<=RULE_QUOTED_ID)||LA31_0==37||LA31_0==39||LA31_0==41||(LA31_0>=43 && LA31_0<=44)||(LA31_0>=46 && LA31_0<=47)||(LA31_0>=50 && LA31_0<=51)||(LA31_0>=60 && LA31_0<=61)) ) {
                alt31=1;
            }
            switch (alt31) {
                case 1 :
                    // InternalOptimisationLanguage.g:1776:4: ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )*
                    {
                    // InternalOptimisationLanguage.g:1776:4: ( (lv_parameters_2_0= ruleExpressionRule ) )
                    // InternalOptimisationLanguage.g:1777:5: (lv_parameters_2_0= ruleExpressionRule )
                    {
                    // InternalOptimisationLanguage.g:1777:5: (lv_parameters_2_0= ruleExpressionRule )
                    // InternalOptimisationLanguage.g:1778:6: lv_parameters_2_0= ruleExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getCallRuleAccess().getParametersExpressionRuleParserRuleCall_2_0_0());
                      					
                    }
                    pushFollow(FOLLOW_37);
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

                    // InternalOptimisationLanguage.g:1795:4: (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )*
                    loop30:
                    do {
                        int alt30=2;
                        int LA30_0 = input.LA(1);

                        if ( (LA30_0==21) ) {
                            alt30=1;
                        }


                        switch (alt30) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1796:5: otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) )
                    	    {
                    	    otherlv_3=(Token)match(input,21,FOLLOW_18); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_3, grammarAccess.getCallRuleAccess().getCommaKeyword_2_1_0());
                    	      				
                    	    }
                    	    // InternalOptimisationLanguage.g:1800:5: ( (lv_parameters_4_0= ruleExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:1801:6: (lv_parameters_4_0= ruleExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1801:6: (lv_parameters_4_0= ruleExpressionRule )
                    	    // InternalOptimisationLanguage.g:1802:7: lv_parameters_4_0= ruleExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getCallRuleAccess().getParametersExpressionRuleParserRuleCall_2_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_37);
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
                    	    break loop30;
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
    // InternalOptimisationLanguage.g:1829:1: entryRuleReferenceRule returns [EObject current=null] : iv_ruleReferenceRule= ruleReferenceRule EOF ;
    public final EObject entryRuleReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleReferenceRule = null;


        try {
            // InternalOptimisationLanguage.g:1829:54: (iv_ruleReferenceRule= ruleReferenceRule EOF )
            // InternalOptimisationLanguage.g:1830:2: iv_ruleReferenceRule= ruleReferenceRule EOF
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
    // InternalOptimisationLanguage.g:1836:1: ruleReferenceRule returns [EObject current=null] : (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule ) ;
    public final EObject ruleReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject this_ValueDefinitionReferenceRule_0 = null;

        EObject this_TypeDefinitionReferenceRule_1 = null;

        EObject this_AttributeReferenceRule_2 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1842:2: ( (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule ) )
            // InternalOptimisationLanguage.g:1843:2: (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule )
            {
            // InternalOptimisationLanguage.g:1843:2: (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule )
            int alt32=3;
            switch ( input.LA(1) ) {
            case RULE_ID:
            case RULE_QUOTED_ID:
                {
                alt32=1;
                }
                break;
            case 46:
            case 47:
                {
                alt32=2;
                }
                break;
            case 44:
                {
                alt32=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 32, 0, input);

                throw nvae;
            }

            switch (alt32) {
                case 1 :
                    // InternalOptimisationLanguage.g:1844:3: this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule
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
                    // InternalOptimisationLanguage.g:1856:3: this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule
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
                    // InternalOptimisationLanguage.g:1868:3: this_AttributeReferenceRule_2= ruleAttributeReferenceRule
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
    // InternalOptimisationLanguage.g:1883:1: entryRuleAttributeReferenceRule returns [EObject current=null] : iv_ruleAttributeReferenceRule= ruleAttributeReferenceRule EOF ;
    public final EObject entryRuleAttributeReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAttributeReferenceRule = null;


        try {
            // InternalOptimisationLanguage.g:1883:63: (iv_ruleAttributeReferenceRule= ruleAttributeReferenceRule EOF )
            // InternalOptimisationLanguage.g:1884:2: iv_ruleAttributeReferenceRule= ruleAttributeReferenceRule EOF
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
    // InternalOptimisationLanguage.g:1890:1: ruleAttributeReferenceRule returns [EObject current=null] : (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* ) ;
    public final EObject ruleAttributeReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_1=null;
        Token otherlv_4=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1896:2: ( (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* ) )
            // InternalOptimisationLanguage.g:1897:2: (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* )
            {
            // InternalOptimisationLanguage.g:1897:2: (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* )
            // InternalOptimisationLanguage.g:1898:3: otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )*
            {
            otherlv_0=(Token)match(input,44,FOLLOW_38); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getAttributeReferenceRuleAccess().getSelfKeyword_0());
              		
            }
            otherlv_1=(Token)match(input,45,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getAttributeReferenceRuleAccess().getFullStopKeyword_1());
              		
            }
            // InternalOptimisationLanguage.g:1906:3: ( ( ruleStringOrId ) )
            // InternalOptimisationLanguage.g:1907:4: ( ruleStringOrId )
            {
            // InternalOptimisationLanguage.g:1907:4: ( ruleStringOrId )
            // InternalOptimisationLanguage.g:1908:5: ruleStringOrId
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
            pushFollow(FOLLOW_39);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalOptimisationLanguage.g:1925:3: ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )*
            loop33:
            do {
                int alt33=2;
                int LA33_0 = input.LA(1);

                if ( (LA33_0==45) ) {
                    alt33=1;
                }


                switch (alt33) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:1926:4: () otherlv_4= '.' ( ( ruleStringOrId ) )
            	    {
            	    // InternalOptimisationLanguage.g:1926:4: ()
            	    // InternalOptimisationLanguage.g:1927:5: 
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

            	    otherlv_4=(Token)match(input,45,FOLLOW_4); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				newLeafNode(otherlv_4, grammarAccess.getAttributeReferenceRuleAccess().getFullStopKeyword_3_1());
            	      			
            	    }
            	    // InternalOptimisationLanguage.g:1940:4: ( ( ruleStringOrId ) )
            	    // InternalOptimisationLanguage.g:1941:5: ( ruleStringOrId )
            	    {
            	    // InternalOptimisationLanguage.g:1941:5: ( ruleStringOrId )
            	    // InternalOptimisationLanguage.g:1942:6: ruleStringOrId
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
            	    pushFollow(FOLLOW_39);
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
            	    break loop33;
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
    // InternalOptimisationLanguage.g:1964:1: entryRuleValueDefinitionReferenceRule returns [EObject current=null] : iv_ruleValueDefinitionReferenceRule= ruleValueDefinitionReferenceRule EOF ;
    public final EObject entryRuleValueDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleValueDefinitionReferenceRule = null;


        try {
            // InternalOptimisationLanguage.g:1964:69: (iv_ruleValueDefinitionReferenceRule= ruleValueDefinitionReferenceRule EOF )
            // InternalOptimisationLanguage.g:1965:2: iv_ruleValueDefinitionReferenceRule= ruleValueDefinitionReferenceRule EOF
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
    // InternalOptimisationLanguage.g:1971:1: ruleValueDefinitionReferenceRule returns [EObject current=null] : ( ( ruleQualifiedName ) ) ;
    public final EObject ruleValueDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1977:2: ( ( ( ruleQualifiedName ) ) )
            // InternalOptimisationLanguage.g:1978:2: ( ( ruleQualifiedName ) )
            {
            // InternalOptimisationLanguage.g:1978:2: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:1979:3: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:1979:3: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:1980:4: ruleQualifiedName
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
    // InternalOptimisationLanguage.g:2000:1: entryRuleTypeDefinitionReferenceRule returns [EObject current=null] : iv_ruleTypeDefinitionReferenceRule= ruleTypeDefinitionReferenceRule EOF ;
    public final EObject entryRuleTypeDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleTypeDefinitionReferenceRule = null;


        try {
            // InternalOptimisationLanguage.g:2000:68: (iv_ruleTypeDefinitionReferenceRule= ruleTypeDefinitionReferenceRule EOF )
            // InternalOptimisationLanguage.g:2001:2: iv_ruleTypeDefinitionReferenceRule= ruleTypeDefinitionReferenceRule EOF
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
    // InternalOptimisationLanguage.g:2007:1: ruleTypeDefinitionReferenceRule returns [EObject current=null] : (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule ) ;
    public final EObject ruleTypeDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject this_BaseDataReferenceRule_0 = null;

        EObject this_StructuredDataDescriptionReferenceRule_1 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2013:2: ( (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule ) )
            // InternalOptimisationLanguage.g:2014:2: (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule )
            {
            // InternalOptimisationLanguage.g:2014:2: (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule )
            int alt34=2;
            int LA34_0 = input.LA(1);

            if ( (LA34_0==46) ) {
                alt34=1;
            }
            else if ( (LA34_0==47) ) {
                alt34=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 34, 0, input);

                throw nvae;
            }
            switch (alt34) {
                case 1 :
                    // InternalOptimisationLanguage.g:2015:3: this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule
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
                    // InternalOptimisationLanguage.g:2027:3: this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule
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
    // InternalOptimisationLanguage.g:2042:1: entryRuleBaseDataReferenceRule returns [EObject current=null] : iv_ruleBaseDataReferenceRule= ruleBaseDataReferenceRule EOF ;
    public final EObject entryRuleBaseDataReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleBaseDataReferenceRule = null;


        try {
            // InternalOptimisationLanguage.g:2042:62: (iv_ruleBaseDataReferenceRule= ruleBaseDataReferenceRule EOF )
            // InternalOptimisationLanguage.g:2043:2: iv_ruleBaseDataReferenceRule= ruleBaseDataReferenceRule EOF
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
    // InternalOptimisationLanguage.g:2049:1: ruleBaseDataReferenceRule returns [EObject current=null] : (otherlv_0= 'data' ( ( ruleQualifiedName ) ) ) ;
    public final EObject ruleBaseDataReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2055:2: ( (otherlv_0= 'data' ( ( ruleQualifiedName ) ) ) )
            // InternalOptimisationLanguage.g:2056:2: (otherlv_0= 'data' ( ( ruleQualifiedName ) ) )
            {
            // InternalOptimisationLanguage.g:2056:2: (otherlv_0= 'data' ( ( ruleQualifiedName ) ) )
            // InternalOptimisationLanguage.g:2057:3: otherlv_0= 'data' ( ( ruleQualifiedName ) )
            {
            otherlv_0=(Token)match(input,46,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getBaseDataReferenceRuleAccess().getDataKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:2061:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:2062:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:2062:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:2063:5: ruleQualifiedName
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
    // InternalOptimisationLanguage.g:2084:1: entryRuleStructuredDataDescriptionReferenceRule returns [EObject current=null] : iv_ruleStructuredDataDescriptionReferenceRule= ruleStructuredDataDescriptionReferenceRule EOF ;
    public final EObject entryRuleStructuredDataDescriptionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleStructuredDataDescriptionReferenceRule = null;


        try {
            // InternalOptimisationLanguage.g:2084:79: (iv_ruleStructuredDataDescriptionReferenceRule= ruleStructuredDataDescriptionReferenceRule EOF )
            // InternalOptimisationLanguage.g:2085:2: iv_ruleStructuredDataDescriptionReferenceRule= ruleStructuredDataDescriptionReferenceRule EOF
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
    // InternalOptimisationLanguage.g:2091:1: ruleStructuredDataDescriptionReferenceRule returns [EObject current=null] : (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) ) ;
    public final EObject ruleStructuredDataDescriptionReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2097:2: ( (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) ) )
            // InternalOptimisationLanguage.g:2098:2: (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) )
            {
            // InternalOptimisationLanguage.g:2098:2: (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) )
            // InternalOptimisationLanguage.g:2099:3: otherlv_0= 'instance' ( ( ruleQualifiedName ) )
            {
            otherlv_0=(Token)match(input,47,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getInstanceKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:2103:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:2104:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:2104:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:2105:5: ruleQualifiedName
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
    // InternalOptimisationLanguage.g:2126:1: entryRuleLiteralRule returns [EObject current=null] : iv_ruleLiteralRule= ruleLiteralRule EOF ;
    public final EObject entryRuleLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2126:52: (iv_ruleLiteralRule= ruleLiteralRule EOF )
            // InternalOptimisationLanguage.g:2127:2: iv_ruleLiteralRule= ruleLiteralRule EOF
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
    // InternalOptimisationLanguage.g:2133:1: ruleLiteralRule returns [EObject current=null] : (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule ) ;
    public final EObject ruleLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject this_NumberLiteralRule_0 = null;

        EObject this_StringLiteralRule_1 = null;

        EObject this_BooleanLiteralRule_2 = null;

        EObject this_InstanceLiteralRule_3 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2139:2: ( (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule ) )
            // InternalOptimisationLanguage.g:2140:2: (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule )
            {
            // InternalOptimisationLanguage.g:2140:2: (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule )
            int alt35=4;
            switch ( input.LA(1) ) {
            case RULE_DOUBLE:
            case RULE_INT:
                {
                alt35=1;
                }
                break;
            case RULE_STRING:
                {
                alt35=2;
                }
                break;
            case 50:
            case 51:
                {
                alt35=3;
                }
                break;
            case RULE_ID:
            case RULE_QUOTED_ID:
                {
                alt35=4;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 35, 0, input);

                throw nvae;
            }

            switch (alt35) {
                case 1 :
                    // InternalOptimisationLanguage.g:2141:3: this_NumberLiteralRule_0= ruleNumberLiteralRule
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
                    // InternalOptimisationLanguage.g:2153:3: this_StringLiteralRule_1= ruleStringLiteralRule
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
                    // InternalOptimisationLanguage.g:2165:3: this_BooleanLiteralRule_2= ruleBooleanLiteralRule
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
                    // InternalOptimisationLanguage.g:2177:3: this_InstanceLiteralRule_3= ruleInstanceLiteralRule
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
    // InternalOptimisationLanguage.g:2192:1: entryRuleInstanceLiteralRule returns [EObject current=null] : iv_ruleInstanceLiteralRule= ruleInstanceLiteralRule EOF ;
    public final EObject entryRuleInstanceLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleInstanceLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2192:60: (iv_ruleInstanceLiteralRule= ruleInstanceLiteralRule EOF )
            // InternalOptimisationLanguage.g:2193:2: iv_ruleInstanceLiteralRule= ruleInstanceLiteralRule EOF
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
    // InternalOptimisationLanguage.g:2199:1: ruleInstanceLiteralRule returns [EObject current=null] : ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' ) ;
    public final EObject ruleInstanceLiteralRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        EObject lv_attributes_2_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2205:2: ( ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' ) )
            // InternalOptimisationLanguage.g:2206:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' )
            {
            // InternalOptimisationLanguage.g:2206:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' )
            // InternalOptimisationLanguage.g:2207:3: ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}'
            {
            // InternalOptimisationLanguage.g:2207:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:2208:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:2208:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:2209:5: ruleQualifiedName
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

            otherlv_1=(Token)match(input,16,FOLLOW_40); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getInstanceLiteralRuleAccess().getLeftCurlyBracketKeyword_1());
              		
            }
            // InternalOptimisationLanguage.g:2230:3: ( (lv_attributes_2_0= ruleAttributeRule ) )*
            loop36:
            do {
                int alt36=2;
                int LA36_0 = input.LA(1);

                if ( ((LA36_0>=RULE_ID && LA36_0<=RULE_QUOTED_ID)) ) {
                    alt36=1;
                }


                switch (alt36) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:2231:4: (lv_attributes_2_0= ruleAttributeRule )
            	    {
            	    // InternalOptimisationLanguage.g:2231:4: (lv_attributes_2_0= ruleAttributeRule )
            	    // InternalOptimisationLanguage.g:2232:5: lv_attributes_2_0= ruleAttributeRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getInstanceLiteralRuleAccess().getAttributesAttributeRuleParserRuleCall_2_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_40);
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
            	    break loop36;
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
    // InternalOptimisationLanguage.g:2257:1: entryRuleAttributeRule returns [EObject current=null] : iv_ruleAttributeRule= ruleAttributeRule EOF ;
    public final EObject entryRuleAttributeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAttributeRule = null;


        try {
            // InternalOptimisationLanguage.g:2257:54: (iv_ruleAttributeRule= ruleAttributeRule EOF )
            // InternalOptimisationLanguage.g:2258:2: iv_ruleAttributeRule= ruleAttributeRule EOF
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
    // InternalOptimisationLanguage.g:2264:1: ruleAttributeRule returns [EObject current=null] : ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' ) ;
    public final EObject ruleAttributeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        EObject lv_value_2_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2270:2: ( ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' ) )
            // InternalOptimisationLanguage.g:2271:2: ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' )
            {
            // InternalOptimisationLanguage.g:2271:2: ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' )
            // InternalOptimisationLanguage.g:2272:3: ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';'
            {
            // InternalOptimisationLanguage.g:2272:3: ( ( ruleStringOrId ) )
            // InternalOptimisationLanguage.g:2273:4: ( ruleStringOrId )
            {
            // InternalOptimisationLanguage.g:2273:4: ( ruleStringOrId )
            // InternalOptimisationLanguage.g:2274:5: ruleStringOrId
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
            pushFollow(FOLLOW_20);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_1=(Token)match(input,32,FOLLOW_18); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getAttributeRuleAccess().getColonEqualsSignKeyword_1());
              		
            }
            // InternalOptimisationLanguage.g:2295:3: ( (lv_value_2_0= ruleExpressionRule ) )
            // InternalOptimisationLanguage.g:2296:4: (lv_value_2_0= ruleExpressionRule )
            {
            // InternalOptimisationLanguage.g:2296:4: (lv_value_2_0= ruleExpressionRule )
            // InternalOptimisationLanguage.g:2297:5: lv_value_2_0= ruleExpressionRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAttributeRuleAccess().getValueExpressionRuleParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_22);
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

            otherlv_3=(Token)match(input,33,FOLLOW_2); if (state.failed) return current;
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
    // InternalOptimisationLanguage.g:2322:1: entryRuleNumberLiteralRule returns [EObject current=null] : iv_ruleNumberLiteralRule= ruleNumberLiteralRule EOF ;
    public final EObject entryRuleNumberLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleNumberLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2322:58: (iv_ruleNumberLiteralRule= ruleNumberLiteralRule EOF )
            // InternalOptimisationLanguage.g:2323:2: iv_ruleNumberLiteralRule= ruleNumberLiteralRule EOF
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
    // InternalOptimisationLanguage.g:2329:1: ruleNumberLiteralRule returns [EObject current=null] : (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule ) ;
    public final EObject ruleNumberLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject this_RealLiteralRule_0 = null;

        EObject this_IntegerLiteralRule_1 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2335:2: ( (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule ) )
            // InternalOptimisationLanguage.g:2336:2: (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule )
            {
            // InternalOptimisationLanguage.g:2336:2: (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule )
            int alt37=2;
            int LA37_0 = input.LA(1);

            if ( (LA37_0==RULE_DOUBLE) ) {
                alt37=1;
            }
            else if ( (LA37_0==RULE_INT) ) {
                alt37=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 37, 0, input);

                throw nvae;
            }
            switch (alt37) {
                case 1 :
                    // InternalOptimisationLanguage.g:2337:3: this_RealLiteralRule_0= ruleRealLiteralRule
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
                    // InternalOptimisationLanguage.g:2349:3: this_IntegerLiteralRule_1= ruleIntegerLiteralRule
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
    // InternalOptimisationLanguage.g:2364:1: entryRuleRealLiteralRule returns [EObject current=null] : iv_ruleRealLiteralRule= ruleRealLiteralRule EOF ;
    public final EObject entryRuleRealLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleRealLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2364:56: (iv_ruleRealLiteralRule= ruleRealLiteralRule EOF )
            // InternalOptimisationLanguage.g:2365:2: iv_ruleRealLiteralRule= ruleRealLiteralRule EOF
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
    // InternalOptimisationLanguage.g:2371:1: ruleRealLiteralRule returns [EObject current=null] : ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) ;
    public final EObject ruleRealLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_0_0=null;
        AntlrDatatypeRuleToken lv_prefix_1_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2377:2: ( ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) )
            // InternalOptimisationLanguage.g:2378:2: ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            {
            // InternalOptimisationLanguage.g:2378:2: ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            // InternalOptimisationLanguage.g:2379:3: ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            {
            // InternalOptimisationLanguage.g:2379:3: ( (lv_literal_0_0= RULE_DOUBLE ) )
            // InternalOptimisationLanguage.g:2380:4: (lv_literal_0_0= RULE_DOUBLE )
            {
            // InternalOptimisationLanguage.g:2380:4: (lv_literal_0_0= RULE_DOUBLE )
            // InternalOptimisationLanguage.g:2381:5: lv_literal_0_0= RULE_DOUBLE
            {
            lv_literal_0_0=(Token)match(input,RULE_DOUBLE,FOLLOW_41); if (state.failed) return current;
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

            // InternalOptimisationLanguage.g:2397:3: ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            int alt38=2;
            int LA38_0 = input.LA(1);

            if ( (LA38_0==RULE_ID||(LA38_0>=48 && LA38_0<=49)) ) {
                alt38=1;
            }
            switch (alt38) {
                case 1 :
                    // InternalOptimisationLanguage.g:2398:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    {
                    // InternalOptimisationLanguage.g:2398:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    // InternalOptimisationLanguage.g:2399:5: lv_prefix_1_0= ruleSiPrefixRule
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
    // InternalOptimisationLanguage.g:2420:1: entryRuleIntegerLiteralRule returns [EObject current=null] : iv_ruleIntegerLiteralRule= ruleIntegerLiteralRule EOF ;
    public final EObject entryRuleIntegerLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleIntegerLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2420:59: (iv_ruleIntegerLiteralRule= ruleIntegerLiteralRule EOF )
            // InternalOptimisationLanguage.g:2421:2: iv_ruleIntegerLiteralRule= ruleIntegerLiteralRule EOF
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
    // InternalOptimisationLanguage.g:2427:1: ruleIntegerLiteralRule returns [EObject current=null] : ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) ;
    public final EObject ruleIntegerLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_0_0=null;
        AntlrDatatypeRuleToken lv_prefix_1_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2433:2: ( ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) )
            // InternalOptimisationLanguage.g:2434:2: ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            {
            // InternalOptimisationLanguage.g:2434:2: ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            // InternalOptimisationLanguage.g:2435:3: ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            {
            // InternalOptimisationLanguage.g:2435:3: ( (lv_literal_0_0= RULE_INT ) )
            // InternalOptimisationLanguage.g:2436:4: (lv_literal_0_0= RULE_INT )
            {
            // InternalOptimisationLanguage.g:2436:4: (lv_literal_0_0= RULE_INT )
            // InternalOptimisationLanguage.g:2437:5: lv_literal_0_0= RULE_INT
            {
            lv_literal_0_0=(Token)match(input,RULE_INT,FOLLOW_41); if (state.failed) return current;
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

            // InternalOptimisationLanguage.g:2453:3: ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            int alt39=2;
            int LA39_0 = input.LA(1);

            if ( (LA39_0==RULE_ID||(LA39_0>=48 && LA39_0<=49)) ) {
                alt39=1;
            }
            switch (alt39) {
                case 1 :
                    // InternalOptimisationLanguage.g:2454:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    {
                    // InternalOptimisationLanguage.g:2454:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    // InternalOptimisationLanguage.g:2455:5: lv_prefix_1_0= ruleSiPrefixRule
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
    // InternalOptimisationLanguage.g:2476:1: entryRuleStringLiteralRule returns [EObject current=null] : iv_ruleStringLiteralRule= ruleStringLiteralRule EOF ;
    public final EObject entryRuleStringLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleStringLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2476:58: (iv_ruleStringLiteralRule= ruleStringLiteralRule EOF )
            // InternalOptimisationLanguage.g:2477:2: iv_ruleStringLiteralRule= ruleStringLiteralRule EOF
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
    // InternalOptimisationLanguage.g:2483:1: ruleStringLiteralRule returns [EObject current=null] : ( (lv_literal_0_0= RULE_STRING ) ) ;
    public final EObject ruleStringLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_0_0=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2489:2: ( ( (lv_literal_0_0= RULE_STRING ) ) )
            // InternalOptimisationLanguage.g:2490:2: ( (lv_literal_0_0= RULE_STRING ) )
            {
            // InternalOptimisationLanguage.g:2490:2: ( (lv_literal_0_0= RULE_STRING ) )
            // InternalOptimisationLanguage.g:2491:3: (lv_literal_0_0= RULE_STRING )
            {
            // InternalOptimisationLanguage.g:2491:3: (lv_literal_0_0= RULE_STRING )
            // InternalOptimisationLanguage.g:2492:4: lv_literal_0_0= RULE_STRING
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
    // InternalOptimisationLanguage.g:2511:1: entryRuleSiPrefixRule returns [String current=null] : iv_ruleSiPrefixRule= ruleSiPrefixRule EOF ;
    public final String entryRuleSiPrefixRule() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleSiPrefixRule = null;


        try {
            // InternalOptimisationLanguage.g:2511:52: (iv_ruleSiPrefixRule= ruleSiPrefixRule EOF )
            // InternalOptimisationLanguage.g:2512:2: iv_ruleSiPrefixRule= ruleSiPrefixRule EOF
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
    // InternalOptimisationLanguage.g:2518:1: ruleSiPrefixRule returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' ) ;
    public final AntlrDatatypeRuleToken ruleSiPrefixRule() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token this_ID_0=null;
        Token kw=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2524:2: ( (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' ) )
            // InternalOptimisationLanguage.g:2525:2: (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' )
            {
            // InternalOptimisationLanguage.g:2525:2: (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' )
            int alt40=3;
            switch ( input.LA(1) ) {
            case RULE_ID:
                {
                alt40=1;
                }
                break;
            case 48:
                {
                alt40=2;
                }
                break;
            case 49:
                {
                alt40=3;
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
                    // InternalOptimisationLanguage.g:2526:3: this_ID_0= RULE_ID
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
                    // InternalOptimisationLanguage.g:2534:3: kw= '\\u00B5'
                    {
                    kw=(Token)match(input,48,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current.merge(kw);
                      			newLeafNode(kw, grammarAccess.getSiPrefixRuleAccess().getMicroSignKeyword_1());
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalOptimisationLanguage.g:2540:3: kw= '\\u03BC'
                    {
                    kw=(Token)match(input,49,FOLLOW_2); if (state.failed) return current;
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
    // InternalOptimisationLanguage.g:2549:1: entryRuleBooleanLiteralRule returns [EObject current=null] : iv_ruleBooleanLiteralRule= ruleBooleanLiteralRule EOF ;
    public final EObject entryRuleBooleanLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleBooleanLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2549:59: (iv_ruleBooleanLiteralRule= ruleBooleanLiteralRule EOF )
            // InternalOptimisationLanguage.g:2550:2: iv_ruleBooleanLiteralRule= ruleBooleanLiteralRule EOF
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
    // InternalOptimisationLanguage.g:2556:1: ruleBooleanLiteralRule returns [EObject current=null] : ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) ) ;
    public final EObject ruleBooleanLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_1_0=null;
        Token otherlv_2=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2562:2: ( ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) ) )
            // InternalOptimisationLanguage.g:2563:2: ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) )
            {
            // InternalOptimisationLanguage.g:2563:2: ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) )
            // InternalOptimisationLanguage.g:2564:3: () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' )
            {
            // InternalOptimisationLanguage.g:2564:3: ()
            // InternalOptimisationLanguage.g:2565:4: 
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

            // InternalOptimisationLanguage.g:2574:3: ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' )
            int alt41=2;
            int LA41_0 = input.LA(1);

            if ( (LA41_0==50) ) {
                alt41=1;
            }
            else if ( (LA41_0==51) ) {
                alt41=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 41, 0, input);

                throw nvae;
            }
            switch (alt41) {
                case 1 :
                    // InternalOptimisationLanguage.g:2575:4: ( (lv_literal_1_0= 'true' ) )
                    {
                    // InternalOptimisationLanguage.g:2575:4: ( (lv_literal_1_0= 'true' ) )
                    // InternalOptimisationLanguage.g:2576:5: (lv_literal_1_0= 'true' )
                    {
                    // InternalOptimisationLanguage.g:2576:5: (lv_literal_1_0= 'true' )
                    // InternalOptimisationLanguage.g:2577:6: lv_literal_1_0= 'true'
                    {
                    lv_literal_1_0=(Token)match(input,50,FOLLOW_2); if (state.failed) return current;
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
                    // InternalOptimisationLanguage.g:2590:4: otherlv_2= 'false'
                    {
                    otherlv_2=(Token)match(input,51,FOLLOW_2); if (state.failed) return current;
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


    // $ANTLR start "entryRuleImportRule"
    // InternalOptimisationLanguage.g:2599:1: entryRuleImportRule returns [EObject current=null] : iv_ruleImportRule= ruleImportRule EOF ;
    public final EObject entryRuleImportRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleImportRule = null;


        try {
            // InternalOptimisationLanguage.g:2599:51: (iv_ruleImportRule= ruleImportRule EOF )
            // InternalOptimisationLanguage.g:2600:2: iv_ruleImportRule= ruleImportRule EOF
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
    // InternalOptimisationLanguage.g:2606:1: ruleImportRule returns [EObject current=null] : (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';' ) ;
    public final EObject ruleImportRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token lv_language_1_0=null;
        Token otherlv_2=null;
        Token otherlv_4=null;
        AntlrDatatypeRuleToken lv_importedNamespace_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2612:2: ( (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';' ) )
            // InternalOptimisationLanguage.g:2613:2: (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';' )
            {
            // InternalOptimisationLanguage.g:2613:2: (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';' )
            // InternalOptimisationLanguage.g:2614:3: otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';'
            {
            otherlv_0=(Token)match(input,52,FOLLOW_34); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getImportRuleAccess().getImportKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:2618:3: ( (lv_language_1_0= RULE_STRING ) )
            // InternalOptimisationLanguage.g:2619:4: (lv_language_1_0= RULE_STRING )
            {
            // InternalOptimisationLanguage.g:2619:4: (lv_language_1_0= RULE_STRING )
            // InternalOptimisationLanguage.g:2620:5: lv_language_1_0= RULE_STRING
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

            otherlv_2=(Token)match(input,53,FOLLOW_43); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getImportRuleAccess().getFromKeyword_2());
              		
            }
            // InternalOptimisationLanguage.g:2640:3: ( (lv_importedNamespace_3_0= ruleImportTarget ) )
            // InternalOptimisationLanguage.g:2641:4: (lv_importedNamespace_3_0= ruleImportTarget )
            {
            // InternalOptimisationLanguage.g:2641:4: (lv_importedNamespace_3_0= ruleImportTarget )
            // InternalOptimisationLanguage.g:2642:5: lv_importedNamespace_3_0= ruleImportTarget
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getImportRuleAccess().getImportedNamespaceImportTargetParserRuleCall_3_0());
              				
            }
            pushFollow(FOLLOW_22);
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

            otherlv_4=(Token)match(input,33,FOLLOW_2); if (state.failed) return current;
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
    // InternalOptimisationLanguage.g:2667:1: entryRuleImportTarget returns [String current=null] : iv_ruleImportTarget= ruleImportTarget EOF ;
    public final String entryRuleImportTarget() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleImportTarget = null;


        try {
            // InternalOptimisationLanguage.g:2667:52: (iv_ruleImportTarget= ruleImportTarget EOF )
            // InternalOptimisationLanguage.g:2668:2: iv_ruleImportTarget= ruleImportTarget EOF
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
    // InternalOptimisationLanguage.g:2674:1: ruleImportTarget returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : this_QUOTED_ID_0= RULE_QUOTED_ID ;
    public final AntlrDatatypeRuleToken ruleImportTarget() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token this_QUOTED_ID_0=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2680:2: (this_QUOTED_ID_0= RULE_QUOTED_ID )
            // InternalOptimisationLanguage.g:2681:2: this_QUOTED_ID_0= RULE_QUOTED_ID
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
    // InternalOptimisationLanguage.g:2691:1: entryRuleQualifiedName returns [String current=null] : iv_ruleQualifiedName= ruleQualifiedName EOF ;
    public final String entryRuleQualifiedName() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleQualifiedName = null;


        try {
            // InternalOptimisationLanguage.g:2691:53: (iv_ruleQualifiedName= ruleQualifiedName EOF )
            // InternalOptimisationLanguage.g:2692:2: iv_ruleQualifiedName= ruleQualifiedName EOF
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
    // InternalOptimisationLanguage.g:2698:1: ruleQualifiedName returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* ) ;
    public final AntlrDatatypeRuleToken ruleQualifiedName() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token kw=null;
        AntlrDatatypeRuleToken this_StringOrId_0 = null;

        AntlrDatatypeRuleToken this_StringOrId_2 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2704:2: ( (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* ) )
            // InternalOptimisationLanguage.g:2705:2: (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* )
            {
            // InternalOptimisationLanguage.g:2705:2: (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* )
            // InternalOptimisationLanguage.g:2706:3: this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )*
            {
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getQualifiedNameAccess().getStringOrIdParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_39);
            this_StringOrId_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current.merge(this_StringOrId_0);
              		
            }
            if ( state.backtracking==0 ) {

              			afterParserOrEnumRuleCall();
              		
            }
            // InternalOptimisationLanguage.g:2716:3: (kw= '.' this_StringOrId_2= ruleStringOrId )*
            loop42:
            do {
                int alt42=2;
                int LA42_0 = input.LA(1);

                if ( (LA42_0==45) ) {
                    alt42=1;
                }


                switch (alt42) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:2717:4: kw= '.' this_StringOrId_2= ruleStringOrId
            	    {
            	    kw=(Token)match(input,45,FOLLOW_4); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				current.merge(kw);
            	      				newLeafNode(kw, grammarAccess.getQualifiedNameAccess().getFullStopKeyword_1_0());
            	      			
            	    }
            	    if ( state.backtracking==0 ) {

            	      				newCompositeNode(grammarAccess.getQualifiedNameAccess().getStringOrIdParserRuleCall_1_1());
            	      			
            	    }
            	    pushFollow(FOLLOW_39);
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
            	    break loop42;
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
    // InternalOptimisationLanguage.g:2737:1: entryRuleStringOrId returns [String current=null] : iv_ruleStringOrId= ruleStringOrId EOF ;
    public final String entryRuleStringOrId() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleStringOrId = null;


        try {
            // InternalOptimisationLanguage.g:2737:50: (iv_ruleStringOrId= ruleStringOrId EOF )
            // InternalOptimisationLanguage.g:2738:2: iv_ruleStringOrId= ruleStringOrId EOF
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
    // InternalOptimisationLanguage.g:2744:1: ruleStringOrId returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID ) ;
    public final AntlrDatatypeRuleToken ruleStringOrId() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token this_QUOTED_ID_0=null;
        Token this_ID_1=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2750:2: ( (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID ) )
            // InternalOptimisationLanguage.g:2751:2: (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID )
            {
            // InternalOptimisationLanguage.g:2751:2: (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID )
            int alt43=2;
            int LA43_0 = input.LA(1);

            if ( (LA43_0==RULE_QUOTED_ID) ) {
                alt43=1;
            }
            else if ( (LA43_0==RULE_ID) ) {
                alt43=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 43, 0, input);

                throw nvae;
            }
            switch (alt43) {
                case 1 :
                    // InternalOptimisationLanguage.g:2752:3: this_QUOTED_ID_0= RULE_QUOTED_ID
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
                    // InternalOptimisationLanguage.g:2760:3: this_ID_1= RULE_ID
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
    // InternalOptimisationLanguage.g:2771:1: ruleComparisonOperatorRule returns [Enumerator current=null] : ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) ) ;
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
            // InternalOptimisationLanguage.g:2777:2: ( ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) ) )
            // InternalOptimisationLanguage.g:2778:2: ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) )
            {
            // InternalOptimisationLanguage.g:2778:2: ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) )
            int alt44=6;
            switch ( input.LA(1) ) {
            case 54:
                {
                alt44=1;
                }
                break;
            case 55:
                {
                alt44=2;
                }
                break;
            case 56:
                {
                alt44=3;
                }
                break;
            case 57:
                {
                alt44=4;
                }
                break;
            case 58:
                {
                alt44=5;
                }
                break;
            case 59:
                {
                alt44=6;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 44, 0, input);

                throw nvae;
            }

            switch (alt44) {
                case 1 :
                    // InternalOptimisationLanguage.g:2779:3: (enumLiteral_0= '>' )
                    {
                    // InternalOptimisationLanguage.g:2779:3: (enumLiteral_0= '>' )
                    // InternalOptimisationLanguage.g:2780:4: enumLiteral_0= '>'
                    {
                    enumLiteral_0=(Token)match(input,54,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getGreaterThanEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getComparisonOperatorRuleAccess().getGreaterThanEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:2787:3: (enumLiteral_1= '>=' )
                    {
                    // InternalOptimisationLanguage.g:2787:3: (enumLiteral_1= '>=' )
                    // InternalOptimisationLanguage.g:2788:4: enumLiteral_1= '>='
                    {
                    enumLiteral_1=(Token)match(input,55,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getGreaterEqualEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getComparisonOperatorRuleAccess().getGreaterEqualEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalOptimisationLanguage.g:2795:3: (enumLiteral_2= '=' )
                    {
                    // InternalOptimisationLanguage.g:2795:3: (enumLiteral_2= '=' )
                    // InternalOptimisationLanguage.g:2796:4: enumLiteral_2= '='
                    {
                    enumLiteral_2=(Token)match(input,56,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getEqualEnumLiteralDeclaration_2().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_2, grammarAccess.getComparisonOperatorRuleAccess().getEqualEnumLiteralDeclaration_2());
                      			
                    }

                    }


                    }
                    break;
                case 4 :
                    // InternalOptimisationLanguage.g:2803:3: (enumLiteral_3= '!=' )
                    {
                    // InternalOptimisationLanguage.g:2803:3: (enumLiteral_3= '!=' )
                    // InternalOptimisationLanguage.g:2804:4: enumLiteral_3= '!='
                    {
                    enumLiteral_3=(Token)match(input,57,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getUnequalEnumLiteralDeclaration_3().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_3, grammarAccess.getComparisonOperatorRuleAccess().getUnequalEnumLiteralDeclaration_3());
                      			
                    }

                    }


                    }
                    break;
                case 5 :
                    // InternalOptimisationLanguage.g:2811:3: (enumLiteral_4= '<=' )
                    {
                    // InternalOptimisationLanguage.g:2811:3: (enumLiteral_4= '<=' )
                    // InternalOptimisationLanguage.g:2812:4: enumLiteral_4= '<='
                    {
                    enumLiteral_4=(Token)match(input,58,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getLessEqualEnumLiteralDeclaration_4().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_4, grammarAccess.getComparisonOperatorRuleAccess().getLessEqualEnumLiteralDeclaration_4());
                      			
                    }

                    }


                    }
                    break;
                case 6 :
                    // InternalOptimisationLanguage.g:2819:3: (enumLiteral_5= '<' )
                    {
                    // InternalOptimisationLanguage.g:2819:3: (enumLiteral_5= '<' )
                    // InternalOptimisationLanguage.g:2820:4: enumLiteral_5= '<'
                    {
                    enumLiteral_5=(Token)match(input,59,FOLLOW_2); if (state.failed) return current;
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
    // InternalOptimisationLanguage.g:2830:1: ruleAddOrSubtractOperatorRule returns [Enumerator current=null] : ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) ) ;
    public final Enumerator ruleAddOrSubtractOperatorRule() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2836:2: ( ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) ) )
            // InternalOptimisationLanguage.g:2837:2: ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) )
            {
            // InternalOptimisationLanguage.g:2837:2: ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) )
            int alt45=2;
            int LA45_0 = input.LA(1);

            if ( (LA45_0==60) ) {
                alt45=1;
            }
            else if ( (LA45_0==61) ) {
                alt45=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 45, 0, input);

                throw nvae;
            }
            switch (alt45) {
                case 1 :
                    // InternalOptimisationLanguage.g:2838:3: (enumLiteral_0= '+' )
                    {
                    // InternalOptimisationLanguage.g:2838:3: (enumLiteral_0= '+' )
                    // InternalOptimisationLanguage.g:2839:4: enumLiteral_0= '+'
                    {
                    enumLiteral_0=(Token)match(input,60,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getAddOrSubtractOperatorRuleAccess().getAddEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getAddOrSubtractOperatorRuleAccess().getAddEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:2846:3: (enumLiteral_1= '-' )
                    {
                    // InternalOptimisationLanguage.g:2846:3: (enumLiteral_1= '-' )
                    // InternalOptimisationLanguage.g:2847:4: enumLiteral_1= '-'
                    {
                    enumLiteral_1=(Token)match(input,61,FOLLOW_2); if (state.failed) return current;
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
    // InternalOptimisationLanguage.g:2857:1: ruleMultiplyDivideModuloOperatorRule returns [Enumerator current=null] : ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) ) ;
    public final Enumerator ruleMultiplyDivideModuloOperatorRule() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;
        Token enumLiteral_2=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2863:2: ( ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) ) )
            // InternalOptimisationLanguage.g:2864:2: ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) )
            {
            // InternalOptimisationLanguage.g:2864:2: ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) )
            int alt46=3;
            switch ( input.LA(1) ) {
            case 62:
                {
                alt46=1;
                }
                break;
            case 63:
                {
                alt46=2;
                }
                break;
            case 64:
                {
                alt46=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 46, 0, input);

                throw nvae;
            }

            switch (alt46) {
                case 1 :
                    // InternalOptimisationLanguage.g:2865:3: (enumLiteral_0= '*' )
                    {
                    // InternalOptimisationLanguage.g:2865:3: (enumLiteral_0= '*' )
                    // InternalOptimisationLanguage.g:2866:4: enumLiteral_0= '*'
                    {
                    enumLiteral_0=(Token)match(input,62,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getMultiplyEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getMultiplyEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:2873:3: (enumLiteral_1= '/' )
                    {
                    // InternalOptimisationLanguage.g:2873:3: (enumLiteral_1= '/' )
                    // InternalOptimisationLanguage.g:2874:4: enumLiteral_1= '/'
                    {
                    enumLiteral_1=(Token)match(input,63,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getDivideEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getDivideEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalOptimisationLanguage.g:2881:3: (enumLiteral_2= '%' )
                    {
                    // InternalOptimisationLanguage.g:2881:3: (enumLiteral_2= '%' )
                    // InternalOptimisationLanguage.g:2882:4: enumLiteral_2= '%'
                    {
                    enumLiteral_2=(Token)match(input,64,FOLLOW_2); if (state.failed) return current;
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

    // Delegated rules


    protected DFA27 dfa27 = new DFA27(this);
    static final String dfa_1s = "\14\uffff";
    static final String dfa_2s = "\2\uffff\2\7\6\uffff\2\7";
    static final String dfa_3s = "\1\4\1\uffff\2\20\4\uffff\1\7\1\uffff\2\20";
    static final String dfa_4s = "\1\63\1\uffff\2\100\4\uffff\1\10\1\uffff\2\100";
    static final String dfa_5s = "\1\uffff\1\1\2\uffff\1\3\1\4\1\5\1\6\1\uffff\1\2\2\uffff";
    static final String dfa_6s = "\14\uffff}>";
    static final String[] dfa_7s = {
            "\3\4\1\3\1\2\36\uffff\1\5\1\uffff\1\1\1\uffff\1\6\1\7\1\uffff\2\7\2\uffff\2\4",
            "",
            "\1\4\4\uffff\1\7\1\uffff\1\7\11\uffff\4\7\1\uffff\1\7\1\11\1\7\1\uffff\1\7\2\uffff\1\10\10\uffff\13\7",
            "\1\4\4\uffff\1\7\1\uffff\1\7\11\uffff\4\7\1\uffff\1\7\1\11\1\7\1\uffff\1\7\2\uffff\1\10\10\uffff\13\7",
            "",
            "",
            "",
            "",
            "\1\13\1\12",
            "",
            "\1\4\4\uffff\1\7\1\uffff\1\7\11\uffff\4\7\1\uffff\1\7\1\11\1\7\1\uffff\1\7\2\uffff\1\10\10\uffff\13\7",
            "\1\4\4\uffff\1\7\1\uffff\1\7\11\uffff\4\7\1\uffff\1\7\1\11\1\7\1\uffff\1\7\2\uffff\1\10\10\uffff\13\7"
    };

    static final short[] dfa_1 = DFA.unpackEncodedString(dfa_1s);
    static final short[] dfa_2 = DFA.unpackEncodedString(dfa_2s);
    static final char[] dfa_3 = DFA.unpackEncodedStringToUnsignedChars(dfa_3s);
    static final char[] dfa_4 = DFA.unpackEncodedStringToUnsignedChars(dfa_4s);
    static final short[] dfa_5 = DFA.unpackEncodedString(dfa_5s);
    static final short[] dfa_6 = DFA.unpackEncodedString(dfa_6s);
    static final short[][] dfa_7 = unpackEncodedStringArray(dfa_7s);

    class DFA27 extends DFA {

        public DFA27(BaseRecognizer recognizer) {
            this.recognizer = recognizer;
            this.decisionNumber = 27;
            this.eot = dfa_1;
            this.eof = dfa_2;
            this.min = dfa_3;
            this.max = dfa_4;
            this.accept = dfa_5;
            this.special = dfa_6;
            this.transition = dfa_7;
        }
        public String getDescription() {
            return "1527:2: (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule )";
        }
    }
 

    public static final BitSet FOLLOW_1 = new BitSet(new long[]{0x0000000000000000L});
    public static final BitSet FOLLOW_2 = new BitSet(new long[]{0x0000000000000002L});
    public static final BitSet FOLLOW_3 = new BitSet(new long[]{0x0010000000008000L});
    public static final BitSet FOLLOW_4 = new BitSet(new long[]{0x0000000000000180L});
    public static final BitSet FOLLOW_5 = new BitSet(new long[]{0x0000000000010000L});
    public static final BitSet FOLLOW_6 = new BitSet(new long[]{0x0000000040060000L});
    public static final BitSet FOLLOW_7 = new BitSet(new long[]{0x0000000040020000L});
    public static final BitSet FOLLOW_8 = new BitSet(new long[]{0x0000000000020000L});
    public static final BitSet FOLLOW_9 = new BitSet(new long[]{0x0000000000080000L});
    public static final BitSet FOLLOW_10 = new BitSet(new long[]{0x0000000000100000L});
    public static final BitSet FOLLOW_11 = new BitSet(new long[]{0x0000C00000000000L});
    public static final BitSet FOLLOW_12 = new BitSet(new long[]{0x0000000000600000L});
    public static final BitSet FOLLOW_13 = new BitSet(new long[]{0x0000000000800000L});
    public static final BitSet FOLLOW_14 = new BitSet(new long[]{0x0000000001000000L});
    public static final BitSet FOLLOW_15 = new BitSet(new long[]{0x000000000E000000L});
    public static final BitSet FOLLOW_16 = new BitSet(new long[]{0x0000000080220000L});
    public static final BitSet FOLLOW_17 = new BitSet(new long[]{0x0000000010000000L});
    public static final BitSet FOLLOW_18 = new BitSet(new long[]{0x300CDAA0200001F0L});
    public static final BitSet FOLLOW_19 = new BitSet(new long[]{0x0000000080020180L});
    public static final BitSet FOLLOW_20 = new BitSet(new long[]{0x0000000100000000L});
    public static final BitSet FOLLOW_21 = new BitSet(new long[]{0x0000020000000000L});
    public static final BitSet FOLLOW_22 = new BitSet(new long[]{0x0000000200000000L});
    public static final BitSet FOLLOW_23 = new BitSet(new long[]{0x0000000400000002L});
    public static final BitSet FOLLOW_24 = new BitSet(new long[]{0x0000000800000002L});
    public static final BitSet FOLLOW_25 = new BitSet(new long[]{0x0000001000000002L});
    public static final BitSet FOLLOW_26 = new BitSet(new long[]{0x300CDA80000001F0L});
    public static final BitSet FOLLOW_27 = new BitSet(new long[]{0x0FC0000000000002L});
    public static final BitSet FOLLOW_28 = new BitSet(new long[]{0x300CDA80000001F2L});
    public static final BitSet FOLLOW_29 = new BitSet(new long[]{0xC000000000000002L,0x0000000000000001L});
    public static final BitSet FOLLOW_30 = new BitSet(new long[]{0x0000004000000002L});
    public static final BitSet FOLLOW_31 = new BitSet(new long[]{0x0000010000000000L});
    public static final BitSet FOLLOW_32 = new BitSet(new long[]{0x300CDEA0200001F0L});
    public static final BitSet FOLLOW_33 = new BitSet(new long[]{0x0000040000200000L});
    public static final BitSet FOLLOW_34 = new BitSet(new long[]{0x0000000000000010L});
    public static final BitSet FOLLOW_35 = new BitSet(new long[]{0x0000008000000000L});
    public static final BitSet FOLLOW_36 = new BitSet(new long[]{0x300CDBA0200001F0L});
    public static final BitSet FOLLOW_37 = new BitSet(new long[]{0x0000010000200000L});
    public static final BitSet FOLLOW_38 = new BitSet(new long[]{0x0000200000000000L});
    public static final BitSet FOLLOW_39 = new BitSet(new long[]{0x0000200000000002L});
    public static final BitSet FOLLOW_40 = new BitSet(new long[]{0x0000000000020180L});
    public static final BitSet FOLLOW_41 = new BitSet(new long[]{0x0003000000000082L});
    public static final BitSet FOLLOW_42 = new BitSet(new long[]{0x0020000000000000L});
    public static final BitSet FOLLOW_43 = new BitSet(new long[]{0x0000000000000100L});

}