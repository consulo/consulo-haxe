/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.util;

import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.lang.psi.*;
import consulo.annotation.access.RequiredReadAction;
import consulo.application.util.query.Query;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.psi.*;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.module.content.DirectoryIndex;
import consulo.project.Project;
import consulo.util.collection.ArrayUtil;
import consulo.util.collection.SmartList;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;

import java.util.*;
import java.util.function.Predicate;

/**
 * @author Fedor.Korotkov
 */
public class UsefulPsiTreeUtil
{
	@Nullable
	@RequiredReadAction
	public static PsiElement getFirstChildSkipWhiteSpacesAndComments(@Nullable PsiElement root)
	{
		if(root == null)
		{
			return null;
		}
		for(PsiElement child : root.getChildren())
		{
			if(!isWhitespaceOrComment(child))
			{
				return child;
			}
		}
		return null;
	}

	@Nullable
	@RequiredReadAction
	public static PsiElement getPrevSiblingSkipWhiteSpacesAndComments(@Nullable PsiElement sibling, boolean strictly)
	{
		return getPrevSiblingSkipingCondition(sibling, UsefulPsiTreeUtil::isWhitespaceOrComment, strictly);
	}

	@Nullable
	@RequiredReadAction
	public static PsiElement getPrevSiblingSkipWhiteSpaces(@Nullable PsiElement sibling, boolean strictly)
	{
		return getPrevSiblingSkipingCondition(sibling, element -> element instanceof PsiWhiteSpace, strictly);
	}

	@Nullable
	@RequiredReadAction
	public static PsiElement getPrevSiblingSkipingCondition(@Nullable PsiElement sibling, Predicate<PsiElement> condition, boolean strictly)
	{
		if(sibling == null)
		{
			return null;
		}
		PsiElement result = strictly ? sibling.getPrevSibling() : sibling;
		while(result != null && condition.test(result))
		{
			result = result.getPrevSibling();
		}
		return result;
	}

	@Nullable
	public static ASTNode getPrevSiblingSkipWhiteSpacesAndComments(@Nullable ASTNode sibling)
	{
		if(sibling == null)
		{
			return null;
		}
		ASTNode result = sibling.getTreePrev();
		while(result != null && isWhitespaceOrComment(result.getPsi()))
		{
			result = result.getTreePrev();
		}
		return result;
	}

	public static boolean isWhitespaceOrComment(PsiElement element)
	{
		return element instanceof PsiWhiteSpace || element instanceof PsiComment;
	}

	@Nullable
	@RequiredReadAction
	public static HaxeImportStatementRegular findImportByClassName(@Nonnull PsiElement psiElement, String className)
	{
		final List<HaxeImportStatementRegular> haxeImportStatementList = getAllImportStatements(psiElement);
		for(HaxeImportStatementRegular importStatement : haxeImportStatementList)
		{
			if(importStatementForClassName(importStatement, className))
			{
				return importStatement;
			}
		}
		return null;
	}

	@Nullable
	@RequiredReadAction
	public static HaxeImportStatementWithInSupport findImportWithInByClassName(@Nonnull PsiElement psiElement, String className)
	{
		final List<HaxeImportStatementWithInSupport> haxeImportStatementList = getAllInImportStatements(psiElement);
		for(HaxeImportStatementWithInSupport importStatement : haxeImportStatementList)
		{
			if(importInStatementForClassName(importStatement, className))
			{
				return importStatement;
			}
		}
		return null;
	}

	@Nonnull
	@RequiredReadAction
	public static boolean importStatementForClassName(HaxeImportStatementRegular importStatement, String className)
	{
		final HaxeImportStatementRegular regularImport = importStatement;
		if(regularImport != null)
		{
			final HaxeExpression expression = regularImport.getReferenceExpression();
			final String qName = expression.getText();
			return qName.endsWith("." + className);
		}
		// TODO: other import types (inject util logic to ImportStatement?)
		return false;
	}

	@Nonnull
	@RequiredReadAction
	public static boolean importInStatementForClassName(HaxeImportStatementWithInSupport importStatementWithInSupport, String classname)
	{
		HaxeIdentifier identifier = importStatementWithInSupport.getIdentifier();
		if(identifier != null)
		{
			String qName = identifier.getText();
			return qName.contentEquals(classname);
		}
		return false;
	}

	@Nonnull
	@RequiredReadAction
	public static String getQNameForImportStatementWithWildcardType(HaxeImportStatementWithWildcard importStatement)
	{
		final HaxeExpression expression = importStatement.getReferenceExpression();
		String qName = expression.getText();
		qName = qName.substring(0, qName.length() - 2);
		return qName;
	}

	@Nonnull
	@RequiredReadAction
	public static boolean importStatementWithWildcardTypeForClassName(HaxeImportStatementWithWildcard importStatement, String className)
	{
		if(importStatement != null)
		{
			return getQNameForImportStatementWithWildcardType(importStatement).endsWith(className);
		}
		// TODO: other import types (inject util logic to ImportStatement?)
		return false;
	}


	@Nonnull
	@RequiredReadAction
	public static String getPackageStatementForImportStatementWithWildcard(HaxeImportStatementWithWildcard importStatementWithWildcard)
	{
		String text = importStatementWithWildcard.getReferenceExpression().getText();
		String packageStatement = text.substring(0, text.length() - 2);
		return packageStatement;
	}

	@Nonnull
	@RequiredReadAction
	public static List<HaxeClass> getClassesForImportStatementWithWildcard(HaxeImportStatementWithWildcard importStatementWithWildcard)
	{
		List<HaxeClass> classList = new ArrayList<HaxeClass>();

		String packageStatement = getPackageStatementForImportStatementWithWildcard(importStatementWithWildcard);
		Project project = importStatementWithWildcard.getProject();
		VirtualFile[] virtualDirectoriesForPackage = getVirtualDirectoriesForPackage(packageStatement, project);
		for(VirtualFile file : virtualDirectoriesForPackage)
		{
			VirtualFile[] files = file.getChildren();
			for(VirtualFile virtualFile : files)
			{
				if(virtualFile.getFileType().equals(HaxeFileType.HAXE_FILE_TYPE))
				{
					PsiFile psiFile = PsiManager.getInstance(project).findFile(virtualFile);

					String nameWithoutExtension = virtualFile.getNameWithoutExtension();

					List<HaxeClass> haxeClassList = HaxeResolveUtil.findComponentDeclarations(psiFile);
					for(HaxeClass haxeClass : haxeClassList)
					{
						if(haxeClass.getName().equals(nameWithoutExtension))
						{
							classList.add(haxeClass);
						}
					}
				}
			}
		}
		return classList;
	}

	@Nonnull
	@RequiredReadAction
	public static boolean importStatementWithWildcardForClassName(HaxeImportStatementWithWildcard importStatementWithWildcard, String classname)
	{
		if(!Character.isUpperCase(classname.charAt(0)))
		{
			return false;
		}

		String packageStatement = getPackageStatementForImportStatementWithWildcard(importStatementWithWildcard);
		Project project = importStatementWithWildcard.getProject();
		VirtualFile[] virtualDirectoriesForPackage = getVirtualDirectoriesForPackage(packageStatement, project);
		for(VirtualFile file : virtualDirectoriesForPackage)
		{
			VirtualFile[] files = file.getChildren();
			for(VirtualFile virtualFile : files)
			{
				if(virtualFile.getFileType().equals(HaxeFileType.HAXE_FILE_TYPE))
				{
					PsiFile psiFile = PsiManager.getInstance(project).findFile(virtualFile);

					String nameWithoutExtension = virtualFile.getNameWithoutExtension();

					if(!nameWithoutExtension.equals(classname))
					{
						continue;
					}

					List<HaxeClass> haxeClassList = HaxeResolveUtil.findComponentDeclarations(psiFile);
					for(HaxeClass haxeClass : haxeClassList)
					{
						if(haxeClass.getName().equals(classname))
						{
							return true;
						}
					}
				}
			}
		}

		return false;
	}

	@Nullable
	@RequiredReadAction
	public static String findHelperOwnerQName(PsiElement context, String className)
	{
		for(HaxeImportStatementRegular importStatement : getAllImportStatements(context))
		{
			final HaxeImportStatementRegular regularImport = importStatement;
			if(regularImport != null)
			{
				final HaxeExpression expression = regularImport.getReferenceExpression();
				final String qName = expression.getText();
				final PsiElement resolve = HaxeResolveUtil.findClassByQName(qName, context);
				if(resolve != null && HaxeResolveUtil.findComponentDeclaration(resolve.getContainingFile(), className) != null)
				{
					return qName;
				}
			}
			// TODO: other import types (inject util logic to ImportStatement?)
		}
		return null;
	}

	@Nonnull
	@RequiredReadAction
	public static List<HaxeImportStatementRegular> getAllImportStatements(PsiElement element)
	{
		final HaxeImportStatementRegular[] haxeImportStatements =
			PsiTreeUtil.getChildrenOfType(element.getContainingFile(), HaxeImportStatementRegular.class);
		if(haxeImportStatements != null)
		{
			return Arrays.asList(haxeImportStatements);
		}
		return Collections.emptyList();
	}

	@Nonnull
	@RequiredReadAction
	public static List<HaxeImportStatementWithInSupport> getAllInImportStatements(PsiElement element)
	{
		final HaxeImportStatementWithInSupport[] haxeImportStatements =
			PsiTreeUtil.getChildrenOfType(element.getContainingFile(), HaxeImportStatementWithInSupport.class);
		if(haxeImportStatements != null)
		{
			return Arrays.asList(haxeImportStatements);
		}
		return Collections.emptyList();
	}

	@Nonnull
	@RequiredReadAction
	public static List<HaxeImportStatementWithWildcard> getAllImportStatementsWithWildcard(PsiElement element)
	{
		final HaxeImportStatementWithWildcard[] haxeImportStatements =
			PsiTreeUtil.getChildrenOfType(element.getContainingFile(), HaxeImportStatementWithWildcard.class);
		if(haxeImportStatements != null)
		{
			return Arrays.asList(haxeImportStatements);
		}
		return Collections.emptyList();
	}

	@Nonnull
	public static boolean isImportStatementWildcardForType(String qName)
	{
		return Character.isUpperCase(qName.charAt(qName.lastIndexOf(".") + 1));
	}

	@Nonnull
	@RequiredReadAction
	public static List<HaxeNamedComponent> getImportStatementWithWildcardTypeNamedSubComponents(HaxeImportStatementWithWildcard
			importStatementWithWildcard,
			PsiFile psiFile)
	{
		String qName = getQNameForImportStatementWithWildcardType(importStatementWithWildcard);
		boolean typeImport = isImportStatementWildcardForType(qName);

		if(typeImport)
		{
			HaxeClass haxeClass = HaxeResolveUtil.findClassByQName(qName, psiFile);

			if(haxeClass != null)
			{
				List<HaxeNamedComponent> namedComponents = new ArrayList<>();

				for(HaxeNamedComponent namedComponent : HaxeResolveUtil.findNamedSubComponents(haxeClass))
				{
					if(namedComponent.isStatic() && namedComponent.getComponentName() != null)
					{
						namedComponents.add(namedComponent);
					}
				}

				return namedComponents;
			}
		}

		return Collections.emptyList();
	}

	@Nonnull
	public static VirtualFile[] getVirtualDirectoriesForPackage(String packageStatement, Project project)
	{
		Query<VirtualFile> directoriesByPackageName = DirectoryIndex.getInstance(project).getDirectoriesByPackageName(packageStatement, true);
		return directoriesByPackageName.toArray(VirtualFile.EMPTY_ARRAY);
	}

	@Nonnull
	@RequiredReadAction
	public static <T extends PsiElement> List<T> getSubnodesOfType(@Nullable PsiElement element, @Nonnull Class<T> aClass)
	{
		final List<T> result = new ArrayList<>();
		final Queue<PsiElement> queue = new LinkedList<>();
		queue.add(element);
		while(!queue.isEmpty())
		{
			final PsiElement currentElement = queue.poll();
			result.addAll(PsiTreeUtil.getChildrenOfTypeAsList(currentElement, aClass));
			Collections.addAll(queue, currentElement.getChildren());
		}
		return result;
	}

	@Nullable
	public static List<PsiElement> getPathToParentOfType(@Nullable PsiElement element, @Nonnull Class<? extends PsiElement> aClass)
	{
		if(element == null)
		{
			return null;
		}
		final List<PsiElement> result = new ArrayList<>();
		while(element != null)
		{
			result.add(element);
			if(aClass.isInstance(element))
			{
				return result;
			}
			if(element instanceof PsiFile)
			{
				return null;
			}
			element = element.getParent();
		}

		return null;
	}

	@Nullable
	@RequiredReadAction
	public static HaxePsiCompositeElement getChildOfType(@Nullable HaxePsiCompositeElement element, @Nullable IElementType elementType)
	{
		if(element == null)
		{
			return null;
		}
		for(HaxePsiCompositeElement child : PsiTreeUtil.getChildrenOfTypeAsList(element, HaxePsiCompositeElement.class))
		{
			if(child.getTokenType() == elementType)
			{
				return child;
			}
		}
		return null;
	}

	@Nullable
	@RequiredReadAction
	public static <T extends PsiElement> T[] getChildrenOfType(@Nullable PsiElement element,
																					@Nonnull Class<T> aClass,
																					@Nullable PsiElement lastParent)
	{
		if(element == null)
		{
			return null;
		}

		List<T> result = null;
		for(PsiElement child = element.getFirstChild(); child != null; child = child.getNextSibling())
		{
			if(lastParent == child)
			{
				break;
			}
			if(aClass.isInstance(child))
			{
				if(result == null)
				{
					result = new SmartList<>();
				}
				//noinspection unchecked
				result.add((T) child);
			}
		}
		return result == null ? null : ArrayUtil.toObjectArray(result, aClass);
	}

	@RequiredReadAction
	public static boolean importStatementForClass(@Nonnull HaxeImportStatementRegular importStatement, @Nonnull HaxeClass haxeClass)
	{
		final HaxeImportStatementRegular regularImport = importStatement;
		if(regularImport != null)
		{
			HaxeReferenceExpression importReferenceExpression = regularImport.getReferenceExpression();
			PsiElement importTarget = importReferenceExpression.resolve();
			if(importTarget == null)
			{
				return false;
			}
			// in case of helpers just check containing files
			return importTarget.getContainingFile() == haxeClass.getContainingFile();
		}
		// TODO: other import types (inject util logic to ImportStatement?)
		return false;
	}
}
