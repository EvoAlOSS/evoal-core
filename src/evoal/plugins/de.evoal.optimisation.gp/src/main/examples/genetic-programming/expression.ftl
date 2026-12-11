<#--
  Prints an expression of the GP example infix with parentheses, e.g. ((x0 * 5.0) - 42.0): the
  operators of de.evoal.optimisation.gp.genetic-programming by their usual symbols, the
  protected division as %, as GP often writes it (Poli, Langdon and McPhee 2008, sec. 3.2.1),
  the protected square root and power, which have no symbol, as the functions psqrt and ppow,
  a constant by its value and a variable by the input it names (x0).
  The memory model writes the text as "texts" of every individual ('text-template' in
  gp-example.ol).
-->
<#function short node><#return node.type?replace("^.*[./#]", "", "r")></#function>
<#macro expression node>
  <#local kind = short(node)>
  <#local values = node.values>
  <#if kind == "plus">(<@expression values.left/> + <@expression values.right/>)<#t>
  <#elseif kind == "minus">(<@expression values.left/> - <@expression values.right/>)<#t>
  <#elseif kind == "multiply">(<@expression values.left/> * <@expression values.right/>)<#t>
  <#elseif kind == "protected-division">(<@expression values.left/> % <@expression values.right/>)<#t>
  <#elseif kind == "protected-square-root">psqrt(<@expression values.operand/>)<#t>
  <#elseif kind == "protected-power">ppow(<@expression values.left/>, <@expression values.right/>)<#t>
  <#elseif kind == "variable">${values.input}<#t>
  <#elseif values.value??>${values.value}<#t>
  <#else>${kind}<#t>
  </#if>
</#macro>
<@expression model/><#t>
